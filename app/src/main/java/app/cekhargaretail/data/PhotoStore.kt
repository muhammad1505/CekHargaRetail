package app.cekhargaretail.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * All photos stay in app-private storage. Nothing is uploaded automatically.
 */
class PhotoStore(private val context: Context) {
    private val photosDir: File
        get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val ocrCacheDir: File
        get() = File(context.cacheDir, "ocr").apply { mkdirs() }

    fun createOcrCaptureFile(): File {
        val file = File(
            ocrCacheDir,
            "ocr_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg",
        )
        file.createNewFile()
        return file
    }

    fun uriFor(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    suspend fun copyToCache(uri: Uri, prefix: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(ocrCacheDir, "${prefix}_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            target.takeIf { it.length() > 0L }
        }.getOrNull()
    }

    suspend fun copyToPhotos(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(photosDir, "${prefix}_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            if (target.length() <= 0L) {
                target.delete()
                null
            } else {
                target.absolutePath
            }
        }.getOrNull()
    }

    suspend fun persistFile(source: File, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (!source.exists() || source.length() <= 0L) return@runCatching null
            val target = File(photosDir, "${prefix}_${UUID.randomUUID()}.jpg")
            source.copyTo(target, overwrite = true)
            target.absolutePath
        }.getOrNull()
    }

    suspend fun loadBitmapForOcr(file: File): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() <= 0L) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 2400) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inJustDecodeBounds = false
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
                ?: return@runCatching null
            val rotation = runCatching {
                ExifInterface(file.absolutePath).rotationDegrees
            }.getOrDefault(0)
            if (rotation == 0) {
                bitmap
            } else {
                val rotated = Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    Matrix().apply { postRotate(rotation.toFloat()) },
                    true,
                )
                if (rotated != bitmap) bitmap.recycle()
                rotated
            }
        }.getOrNull()
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    fun delete(file: File?) {
        runCatching { file?.takeIf { it.exists() }?.delete() }
    }

    fun clearAll() {
        runCatching { photosDir.listFiles()?.forEach(File::delete) }
        runCatching { ocrCacheDir.listFiles()?.forEach(File::delete) }
    }
}
