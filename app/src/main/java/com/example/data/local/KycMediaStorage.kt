package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.domain.CryptoTimestampEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

data class StoredKycPhoto(
    val filePath: String,
    val sha256Hex: String,
    val byteSize: Long
)

object KycMediaStorage {

    private const val KYC_DIR = "kyc_ids"
    private const val MAX_STORED_DIM = 1440

    suspend fun savePickedPhoto(
        context: Context,
        sourceUri: Uri,
        sidePrefix: String
    ): Result<StoredKycPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            val rawBytes = resolver.openInputStream(sourceUri)?.use(InputStream::readBytes)
                ?: throw IllegalStateException("Unable to read selected National ID image")
            if (rawBytes.isEmpty()) {
                throw IllegalStateException("Selected National ID image is empty")
            }

            val processedBytes = downsampleIfNeeded(rawBytes)
            val dir = File(context.applicationContext.filesDir, KYC_DIR).apply { mkdirs() }
            val safePrefix = sidePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "id" }
            val file = File(dir, "${safePrefix}_${System.currentTimeMillis()}.jpg")
            file.writeBytes(processedBytes)

            val hash = CryptoTimestampEngine.sha256Hex(processedBytes)
            StoredKycPhoto(
                filePath = file.absolutePath,
                sha256Hex = hash,
                byteSize = processedBytes.size.toLong()
            )
        }
    }

    private fun downsampleIfNeeded(rawBytes: ByteArray): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) {
            return rawBytes
        }
        if (width <= MAX_STORED_DIM && height <= MAX_STORED_DIM && rawBytes.size <= 1_800_000) {
            return rawBytes
        }
        var sample = 1
        while (width / sample > MAX_STORED_DIM || height / sample > MAX_STORED_DIM) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return rawBytes
        return try {
            ByteArrayOutputStream().use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.toByteArray()
            }
        } finally {
            decoded.recycle()
        }
    }

    fun computeFileSha256(filePath: String): String? {
        if (filePath.isBlank()) return null
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            CryptoTimestampEngine.sha256Hex(file.readBytes())
        }.getOrNull()
    }

    fun computeCombinedMediaSha256(frontSha256: String, backSha256: String): String {
        val f = frontSha256.trim().lowercase()
        val b = backSha256.trim().lowercase()
        return CryptoTimestampEngine.sha256Hex("ID_MEDIA|$f|$b")
    }

    suspend fun loadPreviewBitmap(filePath: String, maxDim: Int = 960): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (filePath.isBlank()) return@withContext null
            val file = File(filePath)
            if (!file.exists() || !file.isFile) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val w = bounds.outWidth
                val h = bounds.outHeight
                if (w <= 0 || h <= 0) return@runCatching null
                var sample = 1
                while (w / sample > maxDim || h / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }

    fun deleteStoredFiles(vararg filePaths: String) {
        filePaths.forEach { path ->
            if (path.isNotBlank()) {
                runCatching { File(path).delete() }
            }
        }
    }
}
