package id.siagasatwa.core.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File

/** Foto dikompres ≤ 500 KB (PRD F3 / kebutuhan data seluler). */
object ImageCompressor {
    private const val MAX_BYTES = 500 * 1024
    private const val MAX_SIDE = 1600

    fun compressInPlace(file: File): File {
        val bytes = compress(file) ?: return file
        file.writeBytes(bytes)
        return file
    }

    /**
     * Menulis bitmap (sudah diputar sesuai sensor kamera) sebagai JPEG ≤ 500 KB.
     * Karena ditulis ulang, metadata EXIF termasuk lokasi ikut terhapus (PRD Bagian 13).
     */
    fun writeCompressed(source: Bitmap, file: File) {
        val longest = maxOf(source.width, source.height)
        val bitmap = if (longest > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / longest
            Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true)
        } else source
        file.parentFile?.mkdirs()
        file.writeBytes(encode(bitmap))
        if (bitmap !== source) bitmap.recycle()
    }

    private fun encode(bitmap: Bitmap): ByteArray {
        var quality = 85
        var out: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            out = stream.toByteArray()
            quality -= 10
        } while (out.size > MAX_BYTES && quality >= 35)
        return out
    }

    /** Foto sudah dikompres ≤ 500 KB saat diambil; null bila tidak bisa dibaca. */
    fun readBytes(file: File): ByteArray? = runCatching { file.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }

    fun toBase64(file: File): String? = runCatching {
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }.getOrNull()

    private fun compress(file: File): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val out = encode(bitmap)
        bitmap.recycle()
        return out
    }
}
