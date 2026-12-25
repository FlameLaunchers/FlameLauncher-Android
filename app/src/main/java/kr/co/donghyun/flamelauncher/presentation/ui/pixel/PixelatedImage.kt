package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

/** 매끈한 그림(로고)을 도트로 줄였다가 보간 없이 키운다 — 픽셀 화면에서 혼자 매끈해 보이지 않게. */
@Composable
fun PixelatedImage(@DrawableRes image: Int, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val small = remember(image) { smallImages.getOrPut(image) { shrink(context, image).asImageBitmap() } }
    Image(
        painter = remember(small) { BitmapPainter(small, filterQuality = FilterQuality.None) },
        contentDescription = null,
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

private const val DOTS = 18
private val smallImages = HashMap<Int, ImageBitmap>()

private fun shrink(context: Context, image: Int): Bitmap {
    var bitmap = trimmed(BitmapFactory.decodeResource(context.resources, image))
    // 한 번에 줄이면 원본 픽셀 몇 개만 골라 써서 모양이 깨진다. 절반씩 줄이며 섞는다.
    while (maxOf(bitmap.width, bitmap.height) >= DOTS * 2) {
        bitmap = Bitmap.createScaledBitmap(bitmap, maxOf(1, bitmap.width / 2), maxOf(1, bitmap.height / 2), true)
    }
    val ratio = DOTS.toFloat() / maxOf(bitmap.width, bitmap.height)
    return Bitmap.createScaledBitmap(
        bitmap, maxOf(1, Math.round(bitmap.width * ratio)), maxOf(1, Math.round(bitmap.height * ratio)), true,
    )
}

/** 투명한 가장자리를 잘라낸다. */
private fun trimmed(source: Bitmap): Bitmap {
    val pixels = IntArray(source.width * source.height)
    source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    val solid = pixels.indices.filter { pixels[it] ushr 24 > 16 }
    if (solid.isEmpty()) return source
    val left = solid.minOf { it % source.width }
    val right = solid.maxOf { it % source.width }
    val top = solid.first() / source.width
    val bottom = solid.last() / source.width
    return Bitmap.createBitmap(source, left, top, right - left + 1, bottom - top + 1)
}
