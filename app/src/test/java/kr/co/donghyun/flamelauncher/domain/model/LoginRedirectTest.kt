package kr.co.donghyun.flamelauncher.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ⚠️ 이 테스트가 막는 것: 코드 없이 돌아온 리디렉션을 앱이 조용히 버려서,
 *    오류 안내 없이 직전의 빈 화면에 영영 멈추던 버그(이슈 #4).
 */
class LoginRedirectTest {
    private val base = "https://login.live.com/oauth20_desktop.srf"

    @Test
    fun `코드가 있으면 코드를 돌려준다`() {
        assertEquals(LoginRedirect.Code("M.C5_BAY.2.U.abc-1"),
            LoginRedirect.parse("$base?code=M.C5_BAY.2.U.abc-1&lc=1042"))
        assertEquals(LoginRedirect.Code("a!b"), LoginRedirect.parse("$base?lc=1042&code=a%21b#x"))
    }

    /** 실제 서버가 prompt=none 요청에 돌려준 응답이다(2026-12-25). */
    @Test
    fun `오류 리디렉션은 서버 설명을 그대로 보여준다`() {
        val r = LoginRedirect.parse(
            "$base?error=login_required&error_description=Silent%20authentication%20was%20denied.&lc=1033")
        assertEquals(LoginRedirect.Error("login_required: Silent authentication was denied."), r)
    }

    @Test
    fun `동의를 거절하면 취소로 친다`() {
        assertEquals(LoginRedirect.Cancelled,
            LoginRedirect.parse("$base?error=access_denied&error_description=The+user+has+denied"))
    }

    @Test
    fun `아무것도 없거나 깨진 값이 와도 오류로 끝난다`() {
        for (tail in listOf("", "?", "?removed=true", "?code=", "?error=%ZZ")) {
            assertTrue(tail, LoginRedirect.parse(base + tail) is LoginRedirect.Error)
        }
    }
}
