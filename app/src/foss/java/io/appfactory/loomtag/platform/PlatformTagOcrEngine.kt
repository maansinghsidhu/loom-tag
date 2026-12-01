package io.appfactory.loomtag.platform

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

class PlatformTagOcrEngine(private val context: Context) : TagOcrEngine {
    private val mutex = Mutex()
    private val isClosed = AtomicBoolean(false)
    private var tessApi: TessBaseAPI? = null
    private var initialized = false

    override suspend fun recognizeText(bitmap: Bitmap): TagOcrResult = withContext(Dispatchers.Default) {
        if (isClosed.get() || bitmap.isRecycled || bitmap.width < MIN_OCR_DIM || bitmap.height < MIN_OCR_DIM) {
            return@withContext TagOcrResult(text = "", engineName = ENGINE_NAME)
        }
        mutex.withLock {
            if (isClosed.get()) {
                releaseNativeResources()
                return@withLock TagOcrResult(text = "", engineName = ENGINE_NAME)
            }
            val recognized = runOcrSafe(bitmap)
            if (isClosed.get()) releaseNativeResources()
            TagOcrResult(text = recognized, engineName = ENGINE_NAME)
        }
    }

    private suspend fun runOcrSafe(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        try {
            val api = ensureInitialized()
            if (api == null || bitmap.isRecycled) {
                ""
            } else {
                api.setImage(bitmap)
                api.utF8Text.orEmpty().trim()
            }
        } catch (e: UnsatisfiedLinkError) {
            Log.w(TAG, "Tesseract native library unavailable", e)
            ""
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Tesseract engine state error", e)
            ""
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Invalid bitmap for Tesseract", e)
            ""
        } catch (e: IOException) {
            Log.w(TAG, "Failed to prepare Tesseract traineddata", e)
            ""
        } catch (e: RuntimeException) {
            Log.w(TAG, "Tesseract runtime failure", e)
            ""
        }
    }

    override fun close() {
        isClosed.set(true)
        if (mutex.tryLock()) {
            try {
                releaseNativeResources()
            } finally {
                mutex.unlock()
            }
        }
    }

    private fun releaseNativeResources() {
        try {
            tessApi?.recycle()
        } catch (e: UnsatisfiedLinkError) {
            Log.w(TAG, "Tesseract native library unavailable on close", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Tesseract engine state error on close", e)
        } finally {
            tessApi = null
            initialized = false
        }
    }

    private fun ensureInitialized(): TessBaseAPI? {
        if (initialized) return tessApi
        initialized = true
        val dataDir = ensureTrainedDataDir()
        val api = TessBaseAPI()
        val ok = api.init(dataDir.absolutePath, LANG_ENG)
        return if (ok) {
            tessApi = api
            api
        } else {
            api.recycle()
            null
        }
    }

    private fun ensureTrainedDataDir(): File {
        val baseDir = File(context.filesDir, TESS_ROOT_DIR)
        val tessdataDir = File(baseDir, TESSDATA_DIR).apply { mkdirs() }
        val target = File(tessdataDir, TRAINEDDATA_FILE)
        if (!target.exists() || target.length() < MIN_TRAINEDDATA_BYTES) {
            val temp = File(tessdataDir, "$TRAINEDDATA_FILE.tmp")
            context.assets.open("$TESSDATA_DIR/$TRAINEDDATA_FILE").use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }
        return baseDir
    }

    private companion object {
        const val TAG = "FossTagOcrEngine"
        const val ENGINE_NAME = "Tesseract 4 (FOSS Offline)"
        const val TESS_ROOT_DIR = "tesseract"
        const val TESSDATA_DIR = "tessdata"
        const val TRAINEDDATA_FILE = "eng.traineddata"
        const val LANG_ENG = "eng"
        const val MIN_OCR_DIM = 32
        const val MIN_TRAINEDDATA_BYTES = 1_000_000L
    }
}
