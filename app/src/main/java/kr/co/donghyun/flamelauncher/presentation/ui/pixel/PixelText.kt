package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import androidx.annotation.FontRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R

/** 화면 픽셀에 딱 맞춘 글꼴. [grid] 는 글자 하나의 세로 칸 수, [dots] 는 한 칸의 화면 픽셀 수. */
internal data class PixelFace(@param:FontRes val font: Int, val grid: Int, val dots: Int) {
    val px: Int get() = grid * dots
}

/**
 * 픽셀 글꼴은 **아무 크기로나 그리면 뭉개진다.** 글꼴 한 칸이 화면 픽셀의 정수배가 되는 크기로만
 * 맞춘다(Galmuri9 = 10칸, Galmuri11 = 12칸). 규칙은 iOS 의 PixelFont 와 같다.
 */
internal object PixelFont {
    /** @param size 원하는 크기(sp), @param scale 1sp 의 화면 픽셀 수 */
    fun face(size: Float, bold: Boolean, scale: Float): PixelFace {
        // 10sp 이하는 작은 글꼴(굵은 게 없다). 나머지는 12칸 글꼴을 정수배로.
        val small = size <= 10.5f
        val grid = if (small) 10 else 12
        // 14·15 는 12 로 내린다 — 16 으로 올리면 한 줄에 들어가던 이름이 잘린다. 구분은 굵기가 한다.
        val wanted = if (small) 10f else if (size <= 15f) 12f else size
        val dots = maxOf(1, Math.round(wanted * scale / grid))
        return PixelFace(if (small) R.font.galmuri9 else big(bold), grid, dots)
    }

    /** 한 단계 작은 글꼴. 좁은 버튼에 긴 문구가 들어갈 때 쓴다. 더 줄일 수 없으면 null. */
    fun smaller(face: PixelFace, bold: Boolean): PixelFace? = when {
        face.grid == 12 -> PixelFace(R.font.galmuri9, 10, face.dots)
        // 10칸 글꼴보다 작아지는 가장 큰 12칸 글꼴. 칸 수만 하나 빼면 큰 글자는 도로 커진다.
        else -> ((face.px - 1) / 12).takeIf { it > 0 }?.let { PixelFace(big(bold), 12, it) }
    }

    private fun big(bold: Boolean) = if (bold) R.font.galmuri11_bold else R.font.galmuri11

    private val families = HashMap<Int, FontFamily>()
    fun family(face: PixelFace): FontFamily = families.getOrPut(face.font) { FontFamily(Font(face.font)) }
}

/** 이 안의 [Text] 와 아이콘에 딱딱한 그림자를 붙일지(버튼 위 글자). */
internal val LocalPixelShadow = compositionLocalOf { false }

internal val PixelShadowColor = Color.Black.copy(alpha = 0.75f)

/**
 * 픽셀 글꼴 글자. 머티리얼 `Text` 자리에 그대로 쓴다(크기·굵기는 [PixelFont] 가 맞춘다).
 *
 * @param shadow 오른쪽 아래 그림자 한 칸
 * @param fit    한 줄에 안 들어가면 말줄임 대신 글자를 줄인다
 */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    shadow: Boolean = LocalPixelShadow.current,
    fit: Boolean = false,
) {
    val density = LocalDensity.current
    val bold = (fontWeight ?: FontWeight.Normal) >= FontWeight.SemiBold
    var shrink by remember(text, fontSize) { mutableIntStateOf(0) }
    var face = PixelFont.face(fontSize.value, bold, with(density) { fontSize.toPx() } / fontSize.value)
    repeat(shrink) { face = PixelFont.smaller(face, bold) ?: face }

    // 줄 간격이 글자보다 좁으면 위아래 줄이 겹친다. 맞춘 크기가 요청보다 클 수 있다.
    val spacing = Math.round(face.px * 1.3f).toFloat()
    val asked = if (lineHeight.isSpecified) with(density) { lineHeight.toPx() } else 0f

    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color.takeOrElse { LocalContentColor.current },
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        onTextLayout = { result ->
            if (fit && result.hasVisualOverflow && PixelFont.smaller(face, bold) != null) shrink++
        },
        style = with(density) {
            TextStyle(
                fontFamily = PixelFont.family(face),
                fontSize = face.px.toFloat().toSp(),
                lineHeight = maxOf(spacing, asked).toSp(),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                shadow = if (shadow) Shadow(PixelShadowColor, Offset(shadowPx(), shadowPx()), 0f) else null,
            )
        },
    )
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    shadow: Boolean = LocalPixelShadow.current,
    fit: Boolean = false,
) = Text(
    AnnotatedString(text), modifier, color, fontSize, fontWeight, textAlign, lineHeight,
    overflow, softWrap, maxLines, shadow, fit,
)

internal fun androidx.compose.ui.unit.Density.shadowPx(): Float = maxOf(1, Math.round(density)).toFloat()

/** 픽셀 아이콘. [size] 근처에서 뭉개지지 않는 크기로 그린다. [turns] 는 시계 방향 90도 회전 수. */
@Composable
fun PixelIconImage(
    icon: PixelIcon,
    size: Dp,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    contentDescription: String? = null,
    shadow: Boolean = LocalPixelShadow.current,
    turns: Int = 0,
) {
    val density = LocalDensity.current
    val side = PixelIcon.crispPx(with(density) { size.toPx() })
    val image = remember(icon) { icon.bitmap.asImageBitmap() }
    val offset = density.shadowPx()
    Image(
        painter = remember(image) { BitmapPainter(image, filterQuality = FilterQuality.None) },
        contentDescription = contentDescription,
        alpha = alpha,
        modifier = modifier
            .requiredSize(with(density) { side.toDp() })
            .rotate(90f * turns)
            .drawBehind {
                if (!shadow) return@drawBehind
                // 회전한 아이콘도 그림자는 늘 오른쪽 아래로 진다.
                val (dx, dy) = when (turns % 4) {
                    1 -> offset to -offset
                    2 -> -offset to -offset
                    3 -> -offset to offset
                    else -> offset to offset
                }
                drawContext.canvas.save()
                drawContext.canvas.translate(dx, dy)
                drawImage(
                    image, dstSize = IntSize(side, side), alpha = alpha, filterQuality = FilterQuality.None,
                    colorFilter = ColorFilter.tint(PixelShadowColor, BlendMode.SrcIn),
                )
                drawContext.canvas.restore()
            },
    )
}

/** 아이콘 + 글자. */
@Composable
fun PixelLabel(
    text: String,
    icon: PixelIcon,
    modifier: Modifier = Modifier,
    iconSize: Dp = 14.dp,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    shadow: Boolean = LocalPixelShadow.current,
    fit: Boolean = false,
) = Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    PixelIconImage(icon, iconSize, shadow = shadow)
    Text(
        // weight 를 쓰면 가로 스크롤 줄(폭 무한) 안에서 글자 폭이 0 이 된다.
        text, color = color, fontSize = fontSize, fontWeight = fontWeight,
        maxLines = maxLines, overflow = overflow, shadow = shadow, fit = fit,
    )
}
