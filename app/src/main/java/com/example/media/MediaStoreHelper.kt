package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.domain.FinanceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedDocInfo(
    val relativePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

class MediaStoreHelper(private val context: Context) {

    fun imagesDir(): File = File(context.filesDir, "media/images").apply { mkdirs() }
    fun audioDir(): File = File(context.filesDir, "media/audio").apply { mkdirs() }
    fun docsDir(): File = File(context.filesDir, "media/docs").apply { mkdirs() }
    fun thumbsDir(): File = File(context.filesDir, "media/thumbs").apply { mkdirs() }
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
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null

            val hashPrefix = FinanceUtils.sha256Hex(bytes).take(16)
            val existing = imagesDir().listFiles()?.firstOrNull { it.isFile && it.name.startsWith("img_${hashPrefix}_") }
            if (existing != null) {
                return@withContext "media/images/${existing.name}"
            }

            val fileName = "img_${hashPrefix}_${System.currentTimeMillis()}.jpg"
            val dest = File(imagesDir(), fileName)
            FileOutputStream(dest).use { it.write(bytes) }
            val relPath = "media/images/$fileName"
            generateThumbnailIfNeeded(relPath, dest)
            relPath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun importDocumentFromUri(uri: Uri): ImportedDocInfo? = withContext(Dispatchers.IO) {
        try {
            var displayName = "document"
            var mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                }
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null

            val safeExt = displayName.substringAfterLast('.', "")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .take(8)
                .ifBlank { if (mimeType.contains("pdf")) "pdf" else "bin" }
            val hashPrefix = FinanceUtils.sha256Hex(bytes).take(16)
            val existing = docsDir().listFiles()?.firstOrNull { it.isFile && it.name.startsWith("doc_${hashPrefix}_") }
            val dest = if (existing != null) {
                existing
            } else {
                val fileName = "doc_${hashPrefix}_${System.currentTimeMillis()}.$safeExt"
                File(docsDir(), fileName).also { f -> FileOutputStream(f).use { it.write(bytes) } }
            }
            ImportedDocInfo(
                relativePath = "media/docs/${dest.name}",
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = dest.length()
            )
        } catch (_: Exception) {
            null
        }
    }

    fun generateThumbnailIfNeeded(relativeImagePath: String, sourceFile: File? = null): File? {
        return try {
            val src = sourceFile ?: resolveFile(relativeImagePath)
            if (!src.exists()) return null
            val thumbFile = File(thumbsDir(), "${src.nameWithoutExtension}_thumb.jpg")
            if (thumbFile.exists() && thumbFile.length() > 0L) return thumbFile

            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(src.absolutePath, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return src
            var sample = 1
            while (opts.outWidth / sample > 480 || opts.outHeight / sample > 480) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(src.absolutePath, decodeOpts) ?: return src
            FileOutputStream(thumbFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            bmp.recycle()
            thumbFile
        } catch (_: Exception) {
            null
        }
    }

    fun resolveThumbnailOrOriginal(relativeImagePath: String): File {
        val original = resolveFile(relativeImagePath)
        val thumb = File(thumbsDir(), "${original.nameWithoutExtension}_thumb.jpg")
        return if (thumb.exists() && thumb.length() > 0L) thumb else original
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
            val relPath = "media/images/$fileName"
            generateThumbnailIfNeeded(relPath, dest)
            relPath
        } catch (_: Exception) {
            null
        }
    }

    fun createNewAudioFile(): Pair<String, File> {
        val fileName = "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
        val file = File(audioDir(), fileName)
        return "media/audio/$fileName" to file
    }

    fun buildOpenDocumentIntent(relativePath: String, mimeType: String): Intent? {
        return try {
            val file = resolveFile(relativePath)
            if (!file.exists()) return null
            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun deleteMediaFile(relativePath: String) {
        try {
            val f = resolveFile(relativePath)
            if (f.exists()) f.delete()
            val thumb = File(thumbsDir(), "${f.nameWithoutExtension}_thumb.jpg")
            if (thumb.exists()) thumb.delete()
        } catch (_: Exception) {
        }
    }

    fun cleanupUnreferencedMedia(referencedPaths: Set<String>): Int {
        val normalizedRefs = referencedPaths.map { it.trimStart('/') }.toSet()
        var deleted = 0
        listOf(imagesDir() to "media/images", audioDir() to "media/audio", docsDir() to "media/docs")
            .forEach { (dir, prefix) ->
                dir.listFiles()?.forEach { file ->
                    val rel = "$prefix/${file.name}"
                    if (file.isFile && rel !in normalizedRefs) {
                        if (file.delete()) deleted++
                        val thumb = File(thumbsDir(), "${file.nameWithoutExtension}_thumb.jpg")
                        if (thumb.exists()) thumb.delete()
                    }
                }
            }
        return deleted
    }

    fun deleteAllMedia() {
        File(context.filesDir, "media").deleteRecursively()
    }
}
