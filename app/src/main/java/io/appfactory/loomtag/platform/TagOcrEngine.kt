package io.appfactory.loomtag.platform

import android.graphics.Bitmap

data class TagOcrResult(val text: String, val engineName: String)

interface TagOcrEngine {
    suspend fun recognizeText(bitmap: Bitmap): TagOcrResult

    fun close()
}
