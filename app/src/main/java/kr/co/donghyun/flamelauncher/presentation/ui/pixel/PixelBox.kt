package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kr.co.donghyun.flamelauncher.presentation.ui.theme.BgBorder

// 마인크래프트풍 픽셀 UI 부품. iOS 의 PixelKit.swift 와 같은 값이다.
//
// ⚠️ 텍스처·글꼴·소리 같은 **마인크래프트 자산은 하나도 쓰지 않는다**(저작권). 돌 버튼의 결,
//    흙 배경, 아이콘까지 전부 여기서 그린다. 글꼴은 Galmuri(SIL OFL 1.1 — NOTICE 참고).
//
// 화면은 이 부품만으로 만든다. 색·테두리를 화면마다 직접 그리면 다시 제각각이 된다.

/** 각진 테두리 + 밝은 위·왼쪽 / 어두운 아래·오른쪽. 버튼·패널·입력칸이 모두 이 하나다. */
enum class PixelBox(
    val fill: Long,
    val outline: Long,
    val light: Long,
    val shade: Long,
    /** 돌 결을 얹는 세기(0~255). */
    val grain: Int = 0,
) {
    /** 어두운 반투명 판 */
    Panel(0xCC161616, 0xFF000000, 0xFF565656, 0xFF303030),
    /** 움푹 들어간 칸(입력·목록 안쪽) */
    Slot(0x8C000000, 0xFF5C5C5C, 0x99000000, 0xFF2A2A2A),
    /** 목록 한 줄 */
    Row(0x6B000000, 0x6B000000, 0, 0),
    RowSelected(0xE026305C, 0xFFFFFFFF, 0xFF5E6DB8, 0xFF141A36),
    /** 돌 버튼 */
    Stone(0xFF6C6C6C, 0xFF000000, 0xFFA8A8A8, 0xFF484848, 255),
    StoneSelected(0xFF6470AE, 0xFFFFFFFF, 0xFFA5B0EA, 0xFF3C4678, 255),
    Disabled(0xFF2B2B2B, 0xFF000000, 0xFF363636, 0xFF222222, 128),
    /** 가장 중요한 버튼(실행) */
    Grass(0xFF458E2C, 0xFF000000, 0xFF82CC5F, 0xFF2A5C19, 255),
    /** 되돌릴 수 없는 일 */
    Danger(0xFF92332D, 0xFF000000, 0xFFD0695F, 0xFF5C1B17, 255),
    /** 경고 문구 판 */
    Notice(0xE03A1210, 0xFF000000, 0xFF8E3A33, 0xFF5C1B17),
    /** 게임 위 반투명 버튼 */
    Key(0x853C3C3C, 0xBF000000, 0x80DADADA, 0x6B000000),
    KeyAccent(0x9E7A3A22, 0xBF000000, 0x99FFC08A, 0x73000000),
    KeyPressed(0xCC6470AE, 0xF2FFFFFF, 0x992A3258, 0xB3A5B0EA);

    companion object {
        /** 테두리 한 칸(dp). */
        const val UNIT_DP = 2f

        fun row(selected: Boolean) = if (selected) RowSelected else Row
        fun stone(selected: Boolean) = if (selected) StoneSelected else Stone
        fun key(pressed: Boolean, accent: Boolean) = when {
            pressed -> KeyPressed
            accent -> KeyAccent
            else -> Key
        }
    }
}

/**
 * [PixelBox] 를 안드로이드 캔버스에 그린다.
 * Compose 화면과 게임 위 키패드(일반 View)가 **같은 코드**를 써야 모양이 어긋나지 않는다.
 */
object PixelBoxPainter {
    private val paint = Paint()
    private val grainPaint = Paint()

    fun unitPx(density: Float): Float = maxOf(1, Math.round(PixelBox.UNIT_DP * density)).toFloat()

    // UI 스레드 전용(Paint 를 나눠 쓴다).
    fun draw(canvas: Canvas, box: PixelBox, left: Float, top: Float, width: Float, height: Float, density: Float) {
        val u = unitPx(density)
        val l = Math.round(left).toFloat()
        val t = Math.round(top).toFloat()
        val r = Math.round(left + width).toFloat()
        val b = Math.round(top + height).toFloat()

        // 반투명 색이 겹쳐 진해지지 않게 조각끼리 겹치지 않는다.
        fun bar(x0: Float, y0: Float, x1: Float, y1: Float, color: Long) {
            if (x1 <= x0 || y1 <= y0 || color ushr 24 == 0L) return
            paint.color = color.toInt()
            canvas.drawRect(x0, y0, x1, y1, paint)
        }
        bar(l, t, r, t + u, box.outline)
        bar(l, b - u, r, b, box.outline)
        bar(l, t + u, l + u, b - u, box.outline)
        bar(r - u, t + u, r, b - u, box.outline)

        bar(l + u, t + u, r - u, t + 2 * u, box.light)
        bar(l + u, t + 2 * u, l + 2 * u, b - 2 * u, box.light)
        bar(l + u, b - 2 * u, r - u, b - u, box.shade)
        bar(r - 2 * u, t + 2 * u, r - u, b - 2 * u, box.shade)

        bar(l + 2 * u, t + 2 * u, r - 2 * u, b - 2 * u, box.fill)
        if (box.grain > 0 && r - l > 4 * u && b - t > 4 * u) {
            grainPaint.shader = PixelTexture.grain(u.toInt())
            grainPaint.alpha = box.grain
            canvas.drawRect(l + 2 * u, t + 2 * u, r - 2 * u, b - 2 * u, grainPaint)
        }
    }
}

/** 직접 그리는 바탕 무늬. */
object PixelTexture {
    private val grains = HashMap<Int, BitmapShader>()
    private val dirts = HashMap<Int, BitmapShader>()

    /** 돌 버튼의 결. 회색 위에 얹는 옅은 얼룩. */
    fun grain(dot: Int): BitmapShader = grains.getOrPut(dot) {
        tile(16, dot) { v -> if (v < 0.30) 0x1A000000 else if (v > 0.72) 0x12FFFFFF else 0 }
    }

    /** 메뉴 뒤에 까는 어두운 흙. */
    fun dirt(dot: Int): BitmapShader = dirts.getOrPut(dot) {
        val tones = intArrayOf(0x2A1D14, 0x33241A, 0x3B2A1E, 0x453224, 0x3B2A1E, 0x33241A, 0x38322D)
        tile(32, dot) { v -> 0xFF000000.toInt() or tones[minOf(tones.size - 1, (v * tones.size).toInt())] }
    }

    /** 0~1 값의 고정된 수열(SplitMix64). 매번 같은 무늬여야 타일끼리 이어진다. */
    internal fun noise(count: Int): DoubleArray {
        val golden = 0x9E3779B97F4A7C15uL
        var state = golden
        return DoubleArray(count) {
            state += golden
            var z = state
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
            z = z xor (z shr 31)
            (z % 1000uL).toDouble() / 1000
        }
    }

    private fun tile(side: Int, dot: Int, color: (Double) -> Int): BitmapShader {
        val values = noise(side * side)
        val length = side * dot
        val pixels = IntArray(length * length) { i ->
            val x = (i % length) / dot
            val y = (i / length) / dot
            color(values[y * side + x])
        }
        val bitmap = Bitmap.createBitmap(pixels, length, length, Bitmap.Config.ARGB_8888)
        return BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}

fun DrawScope.drawPixelBox(box: PixelBox, topLeft: Offset = Offset.Zero, size: Size = this.size) {
    drawIntoCanvas {
        PixelBoxPainter.draw(it.nativeCanvas, box, topLeft.x, topLeft.y, size.width, size.height, density)
    }
}

fun Modifier.pixelBox(box: PixelBox): Modifier = drawBehind { drawPixelBox(box) }

/** 모든 화면의 바탕 — 흙 위에 아래로 갈수록 어두운 그늘. */
fun Modifier.pixelBackground(): Modifier = drawWithCache {
    val dirt = ShaderBrush(PixelTexture.dirt(maxOf(1, Math.round(4 * density))))
    val shade = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.45f)))
    onDrawBehind {
        drawRect(dirt)
        drawRect(shade)
    }
}

/** 뒤가 비치면 안 되는 판(대화상자·펼침 목록). */
fun Modifier.pixelPanel(): Modifier = pixelBackground().pixelBox(PixelBox.Panel)

/** 위·아래 띠의 바탕. 본문과 닿는 쪽에 어두운 줄 + 밝은 줄. */
fun Modifier.pixelBar(bottomEdge: Boolean = true): Modifier = drawBehind {
    val line = PixelBoxPainter.unitPx(density)
    drawRect(Color.Black.copy(alpha = 0.55f))
    val first = if (bottomEdge) size.height - 2 * line else 0f
    drawRect(if (bottomEdge) BgBorder else Color.Black, Offset(0f, first), Size(size.width, line))
    drawRect(if (bottomEdge) Color.Black else BgBorder, Offset(0f, first + line), Size(size.width, line))
}
