package io.appfactory.loomtag

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BadParcelableException
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import io.appfactory.loomtag.platform.AppLocaleManager
import io.appfactory.loomtag.platform.LaunchExtras
import io.appfactory.loomtag.ui.AppRoot
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val launchModeFlow = MutableStateFlow<String?>(null)
    private val stainTypeFlow = MutableStateFlow<String?>(null)
    private val sharedImageUriFlow = MutableStateFlow<Uri?>(null)
    private val sharedTextFlow = MutableStateFlow<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            consumeIntent(intent)
        }
        setContent {
            val windowSize = calculateWindowSizeClass(this)
            AppRoot(
                widthSizeClass = windowSize.widthSizeClass,
                launchModeSignal = launchModeFlow,
                stainTypeSignal = stainTypeFlow,
                sharedImageUriSignal = sharedImageUriFlow,
                sharedTextSignal = sharedTextFlow,
                onConsumeLaunchIntent = {
                    launchModeFlow.value = null
                    stainTypeFlow.value = null
                    sharedImageUriFlow.value = null
                    sharedTextFlow.value = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val action = runCatching { intent.action }.getOrNull()
        if (action == Intent.ACTION_SEND) {
            val streamUri = readStreamUriSafe(intent)
            val text = readStringExtraSafe(intent, Intent.EXTRA_TEXT)
            if (streamUri != null) {
                sharedImageUriFlow.value = streamUri
                intent.removeExtra(Intent.EXTRA_STREAM)
            } else if (!text.isNullOrBlank()) {
                sharedTextFlow.value = text.take(MAX_SHARED_TEXT_CHARS)
                intent.removeExtra(Intent.EXTRA_TEXT)
            }
            return
        }
        launchModeFlow.value = readStringExtraSafe(intent, LaunchExtras.EXTRA_LAUNCH_MODE)
        stainTypeFlow.value = readStringExtraSafe(intent, LaunchExtras.EXTRA_STAIN_TYPE)
        intent.removeExtra(LaunchExtras.EXTRA_LAUNCH_MODE)
        intent.removeExtra(LaunchExtras.EXTRA_STAIN_TYPE)
    }

    private fun readStreamUriSafe(intent: Intent): Uri? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    } catch (_: BadParcelableException) {
        null
    } catch (_: ClassCastException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    private fun readStringExtraSafe(intent: Intent, key: String): String? = try {
        intent.getStringExtra(key)
    } catch (_: BadParcelableException) {
        null
    } catch (_: ClassCastException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    private companion object {
        const val MAX_SHARED_TEXT_CHARS = 8_000
    }
}
