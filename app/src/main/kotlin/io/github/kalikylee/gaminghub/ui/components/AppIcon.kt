package io.github.kalikylee.gaminghub.ui.components

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ícone de um app instalado, lido do próprio Android. Mostra [fallback] se não houver. */
@Composable
fun AppIconImage(
    packageName: String,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    val icon by produceState<ImageBitmap?>(AppIcons.peek(packageName), packageName) {
        value = AppIcons.load(context, packageName)
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier)
    } else {
        fallback()
    }
}

/** Nome (rótulo) do app instalado, ou o próprio pacote se não for possível ler. */
@Composable
fun rememberAppLabel(packageName: String): String {
    val context = LocalContext.current
    return remember(packageName) {
        try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }
}

private object AppIcons {
    private val cache = LruCache<String, ImageBitmap>(96)

    fun peek(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                context.packageManager.getApplicationIcon(packageName).toImageBitmap()
                    .also { cache.put(packageName, it) }
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }

    private fun Drawable.toImageBitmap(): ImageBitmap {
        val width = intrinsicWidth.takeIf { it > 0 }?.coerceIn(48, 256) ?: 192
        val height = intrinsicHeight.takeIf { it > 0 }?.coerceIn(48, 256) ?: 192
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        setBounds(0, 0, width, height)
        draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }
}
