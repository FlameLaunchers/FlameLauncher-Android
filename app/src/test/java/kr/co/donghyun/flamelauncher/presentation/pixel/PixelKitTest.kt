package kr.co.donghyun.flamelauncher.presentation.pixel

import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.key.KeyLayoutManager
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.PixelFont
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.PixelIcon
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.icon
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.keyName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelKitTest {

    @Test
    fun `아이콘은 모두 12x12 이고 아는 색만 쓴다`() {
        PixelIcon.entries.forEach { icon ->
            assertEquals("$icon 줄 수", PixelIcon.SIDE, icon.rows.size)
            icon.rows.forEach { row ->
                assertEquals("$icon 칸 수", PixelIcon.SIDE, row.length)
                assertTrue("$icon 색: $row", row.all { it == '.' || it in PixelIcon.palette })
            }
        }
    }

    @Test
    fun `글꼴은 화면 픽셀의 정수배 크기로만 나온다`() {
        for (scale in listOf(1f, 1.5f, 2f, 2.625f, 3f, 3.5f, 4f)) {
            for (size in 8..28) {
                val face = PixelFont.face(size.toFloat(), bold = false, scale = scale)
                assertTrue(face.dots >= 1)
                assertEquals(if (face.font == R.font.galmuri9) 10 else 12, face.grid)
            }
        }
        // 12sp 는 밀도 3 에서 한 칸이 3픽셀 = 36px
        assertEquals(36, PixelFont.face(12f, bold = false, scale = 3f).px)
    }

    @Test
    fun `글자를 줄이는 단계는 반드시 끝난다`() {
        var face = PixelFont.face(28f, bold = true, scale = 4f)
        var steps = 0
        while (true) {
            val next = PixelFont.smaller(face, bold = true) ?: break
            assertTrue("${face.px} → ${next.px}", next.px < face.px)
            face = next
            steps++
            assertTrue(steps < 50)
        }
    }

    /** 예전 이모지 이름표가 남은 기본 배치도 그림이나 글자로 나와야 한다. */
    @Test
    fun `기본 키 배치에는 이모지로 그려질 버튼이 없다`() {
        KeyLayoutManager.DEFAULT_LAYOUT.forEach { key ->
            assertTrue("${key.id}: ${key.label}", key.icon != null || key.label.all { it.code < 128 })
        }
        assertEquals("E", KeyLayoutManager.DEFAULT_LAYOUT.first { it.id == "inv" }.keyName)
        assertEquals(null, KeyLayoutManager.DEFAULT_LAYOUT.first { it.id == "jump" }.keyName)
    }
}
