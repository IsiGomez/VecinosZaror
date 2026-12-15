package com.example.vecinoszaror.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ArchivoComprobante(
    val nombre: String,
    val mime: String,
    val bytes: ByteArray
)

/** Convierte la dirección de la foto en un archivo. */
interface LectorComprobante {
    suspend fun leer(uri: Uri): ArchivoComprobante?
}

class LectorComprobanteAndroid(private val context: Context) : LectorComprobante {

    override suspend fun leer(uri: Uri): ArchivoComprobante? = withContext(Dispatchers.IO) {
        try {
            val original = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val mime = detectarMime(original)
            if (mime != null && original.size <= LIMITE_BYTES) {
                ArchivoComprobante("comprobante.${extension(mime)}", mime, original)
            } else {
                comprimirAJpeg(original)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun comprimirAJpeg(original: ByteArray): ArchivoComprobante? {
        var muestreo = 1
        repeat(4) {
            val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo }
            val bitmap = BitmapFactory.decodeByteArray(original, 0, original.size, opciones) ?: return null
            var calidad = 85
            var salida = ByteArray(0)
            do {
                val flujo = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, calidad, flujo)
                salida = flujo.toByteArray()
                calidad -= 10
            } while (salida.size > LIMITE_BYTES && calidad >= 45)
            bitmap.recycle()
            if (salida.size <= LIMITE_BYTES) return ArchivoComprobante("comprobante.jpg", "image/jpeg", salida)
            muestreo *= 2
        }
        return null
    }

    companion object {
        const val LIMITE_BYTES = 4_500_000

        fun detectarMime(b: ByteArray): String? = when {
            b.size >= 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte() -> "image/jpeg"
            b.size >= 4 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() &&
                    b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte() -> "image/png"
            b.size >= 12 && String(b, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                    String(b, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
            else -> null
        }

        private fun extension(mime: String) = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
    }
}
