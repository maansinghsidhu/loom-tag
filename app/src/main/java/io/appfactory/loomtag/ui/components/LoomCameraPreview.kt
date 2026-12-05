package io.appfactory.loomtag.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.loomtag.platform.ImageBitmapUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private data class CameraAnalyzerConfig(
    val isDisposed: AtomicBoolean,
    val isFrozenProvider: () -> Boolean,
    val onFrameBitmap: suspend (Bitmap) -> Unit,
    val scope: CoroutineScope,
    val isProcessing: AtomicBoolean,
    val lastProcessedMs: AtomicLong,
)

@Composable
fun LoomCameraPreview(
    torchEnabled: Boolean,
    isFrozen: Boolean,
    onFrameBitmap: suspend (Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFrozen by rememberUpdatedState(isFrozen)
    val latestOnFrame by rememberUpdatedState(onFrameBitmap)
    val latestOnUnavailable by rememberUpdatedState(onCameraUnavailable)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val isProcessing = remember { AtomicBoolean(false) }
    val lastProcessedMs = remember { AtomicLong(0L) }

    val previewView =
        remember {
            PreviewView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

    LaunchedEffect(boundCamera, torchEnabled) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner) {
        val isDisposed = AtomicBoolean(false)
        val executor = Executors.newSingleThreadExecutor()
        val analysisScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val config =
            CameraAnalyzerConfig(
                isDisposed = isDisposed,
                isFrozenProvider = { latestFrozen },
                onFrameBitmap = latestOnFrame,
                scope = analysisScope,
                isProcessing = isProcessing,
                lastProcessedMs = lastProcessedMs,
            )
        var providerRef: ProcessCameraProvider? = null
        bindLoomCamera(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            executor = executor,
            config = config,
            onProviderReady = { providerRef = it },
            onCameraBound = { camera ->
                if (!isDisposed.get()) {
                    boundCamera = camera
                    triggerMacroCenterFocus(camera)
                }
            },
            onCameraUnavailable = {
                if (!isDisposed.get()) latestOnUnavailable()
            },
        )
        onDispose {
            isDisposed.set(true)
            analysisScope.cancel()
            runCatching { providerRef?.unbindAll() }
            boundCamera = null
            executor.shutdownNow()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun triggerMacroCenterFocus(camera: Camera) {
    runCatching {
        val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
        val centerPoint = factory.createPoint(0.5f, 0.5f)
        val action =
            FocusMeteringAction
                .Builder(centerPoint, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build()
        camera.cameraControl.startFocusAndMetering(action)
    }
}

@Suppress("LongParameterList")
private fun bindLoomCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    executor: ExecutorService,
    config: CameraAnalyzerConfig,
    onProviderReady: (ProcessCameraProvider) -> Unit,
    onCameraBound: (Camera) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    val providerFuture = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
    if (providerFuture == null) {
        onCameraUnavailable()
        return
    }
    providerFuture.addListener(
        {
            if (config.isDisposed.get()) return@addListener
            try {
                val provider = providerFuture.get()
                if (config.isDisposed.get()) return@addListener
                onProviderReady(provider)
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis =
                    ImageAnalysis
                        .Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .apply {
                            setAnalyzer(executor) { proxy -> processCameraFrame(proxy, config) }
                        }
                provider.unbindAll()
                val camera =
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                onCameraBound(camera)
            } catch (_: ExecutionException) {
                onCameraUnavailable()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                onCameraUnavailable()
            } catch (_: IllegalStateException) {
                onCameraUnavailable()
            } catch (_: IllegalArgumentException) {
                onCameraUnavailable()
            } catch (_: RuntimeException) {
                onCameraUnavailable()
            }
        },
        ContextCompat.getMainExecutor(context),
    )
}

private fun shouldSkipCameraFrame(config: CameraAnalyzerConfig, now: Long): Boolean =
    config.isDisposed.get() ||
        config.isFrozenProvider() ||
        config.isProcessing.get() ||
        now - config.lastProcessedMs.get() < FRAME_THROTTLE_MS

private fun decodeCameraFrameBitmap(imageProxy: ImageProxy): Bitmap? = try {
    ImageBitmapUtils.imageProxyToBitmap(imageProxy)
} catch (_: IllegalStateException) {
    null
} catch (_: IllegalArgumentException) {
    null
} catch (_: OutOfMemoryError) {
    null
} finally {
    imageProxy.close()
}

private fun processCameraFrame(imageProxy: ImageProxy, config: CameraAnalyzerConfig) {
    val now = System.currentTimeMillis()
    if (shouldSkipCameraFrame(config, now)) {
        imageProxy.close()
        return
    }
    val bitmap = decodeCameraFrameBitmap(imageProxy) ?: return

    if (!config.isDisposed.get() && config.isProcessing.compareAndSet(false, true)) {
        config.lastProcessedMs.set(now)
        config.scope.launch {
            try {
                if (!config.isDisposed.get()) {
                    withContext(NonCancellable) {
                        config.onFrameBitmap(bitmap)
                    }
                }
            } catch (_: CancellationException) {
                // Frame cancelled during teardown
            } catch (_: IllegalStateException) {
                // Skip frame rather than stopping analyzer
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
                config.isProcessing.set(false)
            }
        }
    } else if (!bitmap.isRecycled) {
        bitmap.recycle()
    }
}

private const val FRAME_THROTTLE_MS = 750L
