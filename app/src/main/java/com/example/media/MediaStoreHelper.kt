package com.example.media

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MediaStoreHelper(private val context: Context) {

    fun imagesDir(): File = File(context.filesDir, "media/images").apply { mkdirs() }
    fun audioDir(): File = File(context.filesDir, "media/audio").apply { mkdirs() }
    fun cameraCacheDir(): File = File(context.cacheDir, "camera").apply { mkdirs() }

    fun resolveFile(relativePath: String): File {
        val clean = relativePath.trimStart('/')
        val candidate = File(context.filesDir, clean).canonicalFile
        val root = context.filesDir.canonicalFile
        require(candidate.path.startsWith(root.path)) { "Invalid media path" }
        return candidate
    }

    suspend fun importImageFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val dest = File(imagesDir(), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            if (dest.length() == 0L) {
                dest.delete()
                return@withContext null
            }
            "media/images/$fileName"
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraCaptureUri(): Pair<Uri, File> {
        val fileName = "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
        val file = File(cameraCacheDir(), fileName)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun commitCameraPhoto(tempFile: File): String? = withContext(Dispatchers.IO) {
        try {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val dest = File(imagesDir(), fileName)
            tempFile.copyTo(dest, overwrite = true)
            tempFile.delete()
            "media/images/$fileName"
        } catch (_: Exception) {
            null
        }
    }

    fun createNewAudioFile(): Pair<String, File> {
        val fileName = "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
        val file = File(audioDir(), fileName)
        return "media/audio/$fileName" to file
    }

    fun deleteMediaFile(relativePath: String) {
        try {
            val f = resolveFile(relativePath)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
        }
    }

    fun deleteAllMedia() {
        File(context.filesDir, "media").deleteRecursively()
    }
}
