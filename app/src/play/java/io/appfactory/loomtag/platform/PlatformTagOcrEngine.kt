package io.appfactory.loomtag.platform

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class PlatformTagOcrEngine : TagOcrEngine {
    private val mutex = Mutex()
    private var recognizer: TextRecognizer? = null

    override suspend fun recognizeText(bitmap: Bitmap): TagOcrResult = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width < MIN_OCR_DIM || bitmap.height < MIN_OCR_DIM) {
            return@withContext TagOcrResult(text = "", engineName = ENGINE_NAME)
        }
        mutex.withLock {
            val text =
                try {
                    val client = getOrCreateRecognizer()
                    val image = InputImage.fromBitmap(bitmap, 0)
                    client.process(image).await().text.trim()
                } catch (e: MlKitException) {
                    Log.w(TAG, "ML Kit text recognition failed", e)
                    ""
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "Invalid bitmap for ML Kit", e)
                    ""
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "ML Kit recognizer unavailable", e)
                    ""
                } catch (e: UnsatisfiedLinkError) {
                    Log.w(TAG, "ML Kit native library unavailable", e)
                    ""
                } catch (e: RuntimeException) {
                    Log.w(TAG, "ML Kit runtime failure", e)
                    ""
                }
            TagOcrResult(text = text, engineName = ENGINE_NAME)
        }
    }

    override fun close() {
        try {
            recognizer?.close()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Failed to close ML Kit recognizer", e)
        } finally {
            recognizer = null
        }
    }

    private fun getOrCreateRecognizer(): TextRecognizer {
        val existing = recognizer
        if (existing != null) return existing
        return TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also {
            recognizer = it
        }
    }

    private companion object {
        const val TAG = "PlayTagOcrEngine"
        const val ENGINE_NAME = "ML Kit Text v2 (On-Device)"
        const val MIN_OCR_DIM = 32
    }
}
