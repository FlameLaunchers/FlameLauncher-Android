package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import kr.co.donghyun.flamelauncher.data.key.KeyButton

/** 이름표 대신 그릴 그림. 저장된 배치에는 예전 이모지 이름표가 남아 있으므로 키 코드로 정한다. */
val KeyButton.icon: PixelIcon?
    get() = when (glfwCode) {
        32 -> PixelIcon.Jump
        340 -> PixelIcon.Sneak
        341 -> PixelIcon.Sprint
        69 -> PixelIcon.Chest       // E — 인벤토리
        81 -> PixelIcon.Drop        // Q — 버리기
        84 -> PixelIcon.Chat        // T
        294 -> PixelIcon.Camera     // F5 — 시점
        -6 -> PixelIcon.Keyboard
        -7 -> PixelIcon.Sword
        else -> null
    }

/** 그림 구석에 적을 키 이름(짧은 영문·숫자일 때만). */
val KeyButton.keyName: String?
    get() = label.takeIf { it.length <= 2 && it.all { c -> c.code < 128 && c.isLetterOrDigit() } }

/**
 * 게임 위 키패드와 배치 편집기가 **같이 쓰는** 버튼 그림.
 * 따로 그리면 편집한 모양과 게임이 어긋난다. iOS 의 PixelKey 와 같은 모양이다.
 */
class PixelKeyPainter(private val context: Context) {
    private val density = context.resources.displayMetrics.density
    private val shadow = maxOf(1, Math.round(density)).toFloat()

    private val iconPaint = Paint().apply { isFilterBitmap = false }
    private val iconShadowPaint = Paint().apply {
        isFilterBitmap = false
        colorFilter = PorterDuffColorFilter(SHADOW, PorterDuff.Mode.SRC_IN)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val typefaces = HashMap<Int, Typeface?>()
    private val target = RectF()

    fun box(canvas: Canvas, box: PixelBox, rect: RectF) =
        PixelBoxPainter.draw(canvas, box, rect.left, rect.top, rect.width(), rect.height(), density)

    fun key(canvas: Canvas, button: KeyButton, rect: RectF, pressed: Boolean = false) {
        box(canvas, PixelBox.key(pressed, button.isAccent), rect)
        val short = minOf(rect.width(), rect.height())
        val icon = button.icon
        if (icon == null) {
            val size = if (short >= 44 * density && button.label.length <= 2) 16f else 12f
            text(canvas, button.label, rect.centerX(), rect.centerY(), size, bold = true,
                color = if (pressed) PRESSED_TEXT else Color.WHITE, maxWidth = rect.width() - 10 * density)
            return
        }
        icon(canvas, icon, rect.centerX(), rect.centerY(), short * 0.5f)
        // 그림만으로는 어느 키인지 모른다 — 아이템 개수 자리에 키 이름을 적는다.
        button.keyName?.let { name ->
            val face = PixelFont.face(10f, false, density)
            val width = measure(name, face)
            text(canvas, name, rect.right - 6 * density - width / 2, rect.bottom - 4 * density - face.px / 2f, 10f)
        }
    }

    /** 가운데가 ([cx], [cy]) 인 그림. [turns] 는 시계 방향 90도 회전 횟수. */
    fun icon(canvas: Canvas, icon: PixelIcon, cx: Float, cy: Float, size: Float, turns: Int = 0) {
        val side = PixelIcon.crispPx(size)
        val left = Math.round(cx - side / 2f).toFloat()
        val top = Math.round(cy - side / 2f).toFloat()
        fun draw(offset: Float, paint: Paint) {
            target.set(left + offset, top + offset, left + offset + side, top + offset + side)
            canvas.save()
            canvas.rotate(turns * 90f, target.centerX(), target.centerY())
            canvas.drawBitmap(icon.bitmap, null, target, paint)
            canvas.restore()
        }
        draw(shadow, iconShadowPaint)
        draw(0f, iconPaint)
    }

    /** 가운데가 ([cx], [cy]) 인 한 줄. [maxWidth] 를 넘으면 글자를 줄인다. */
    fun text(
        canvas: Canvas, text: String, cx: Float, cy: Float, size: Float,
        bold: Boolean = false, color: Int = Color.WHITE, maxWidth: Float = Float.MAX_VALUE,
    ) {
        var face = PixelFont.face(size, bold, density)
        while (measure(text, face) > maxWidth) face = PixelFont.smaller(face, bold) ?: break
        val x = Math.round(cx - measure(text, face) / 2f).toFloat()
        val metrics = textPaint.fontMetrics
        val y = Math.round(cy - (metrics.ascent + metrics.descent) / 2f).toFloat()
        textPaint.color = SHADOW
        canvas.drawText(text, x + shadow, y + shadow, textPaint)
        textPaint.color = color
        canvas.drawText(text, x, y, textPaint)
    }

    fun textWidth(text: String, size: Float): Float = measure(text, PixelFont.face(size, false, density))

    private fun measure(text: String, face: PixelFace): Float {
        textPaint.typeface = typefaces.getOrPut(face.font) { ResourcesCompat.getFont(context, face.font) }
        textPaint.textSize = face.px.toFloat()
        return textPaint.measureText(text)
    }

    private companion object {
        val SHADOW = Color.argb(191, 0, 0, 0)
        val PRESSED_TEXT = Color.rgb(255, 255, 160)
    }
}
