package io.github.kalikylee.gaminghub.data.covers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Guarda as capas dentro do armazenamento privado do app.
 *
 * A imagem escolhida na galeria é copiada e reduzida, então a capa continua
 * existindo mesmo que a foto original seja apagada, e o app não precisa de
 * nenhuma permissão de acesso a fotos.
 */
@Singleton
class CoverStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val directory = File(context.filesDir, DIR)

    fun fileOf(relativePath: String): File? = CoverPaths.resolve(context.filesDir, relativePath)

    /** Copia a imagem para o app e devolve o caminho relativo. Lança [IOException] se falhar. */
    suspend fun import(source: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = decodeScaled(source)
        try {
            directory.mkdirs()
            val usePng = bitmap.hasAlpha()
            val relative = "$DIR/${UUID.randomUUID()}.${if (usePng) "png" else "jpg"}"
            val target = File(context.filesDir, relative)
            try {
                target.outputStream().use { out ->
                    val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                    if (!bitmap.compress(format, JPEG_QUALITY, out)) throw IOException("Falha ao salvar a capa")
                }
            } catch (e: IOException) {
                target.delete()
                throw e
            }
            relative
        } finally {
            bitmap.recycle()
        }
    }

    /** Apaga a capa, se existir. Nunca falha. */
    fun delete(relativePath: String?) {
        if (relativePath == null) return
        runCatching { fileOf(relativePath)?.delete() }
    }

    private fun decodeScaled(uri: Uri): Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeWithImageDecoder(uri) else decodeLegacy(uri)

    // Já aplica a rotação da foto (EXIF) sozinho.
    private fun decodeWithImageDecoder(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }

    // Android 8.0 e 8.1.
    @Suppress("DEPRECATION")
    private fun decodeLegacy(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IOException("Não foi possível abrir a imagem")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Imagem inválida")

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Imagem inválida")

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return decoded
        }
        val rotated = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(degrees) }, true,
        )
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private companion object {
        const val DIR = CoverPaths.DIR
        const val MAX_SIDE = 1024
        const val JPEG_QUALITY = 88
    }
}
