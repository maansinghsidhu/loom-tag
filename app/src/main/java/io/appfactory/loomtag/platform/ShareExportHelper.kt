package io.appfactory.loomtag.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object ShareExportHelper {
    private const val TAG = "ShareExportHelper"
    private const val EXPORT_DIR = "exports"

    suspend fun writeCacheFile(context: Context, fileName: String, content: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
                val safeName =
                    fileName
                        .replace("..", "_")
                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                        .trimStart('.')
                        .ifBlank { "loomtag_export.txt" }
                val file = File(dir, safeName)
                require(file.canonicalFile.parentFile == dir.canonicalFile) { "Invalid export path" }
                file.writeText(content, Charsets.UTF_8)
                Result.success(file)
            } catch (e: IOException) {
                Log.w(TAG, "Unable to write export file $fileName", e)
                Result.failure(e)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Rejected unsafe export filename $fileName", e)
                Result.failure(e)
            }
        }

    fun launchFileShare(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean = try {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(sendIntent, chooserTitle).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        context.startActivity(chooser)
        true
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Unable to create FileProvider URI for ${file.name}", e)
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "SecurityException launching share chooser", e)
        false
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No activity found to share exported file", e)
        false
    }
}
