package kr.co.donghyun.flamelauncher.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 승인을 기다리는 동안 서버는 HTTP 400 을 계속 돌려준다. 그걸 실패로 치면 코드를 띄우자마자
 * 로그인이 끝나 버리고, 반대로 거절·만료를 놓치면 영영 기다린다.
 */
class DeviceLoginTest {
    private fun classify(status: Int, error: String?, description: String? = null) =
        DevicePoll.classify(status, error, description)

    @Test
    fun `승인 대기 응답을 구분한다`() {
        assertEquals(DevicePoll.Pending, classify(400, "authorization_pending"))
        assertEquals(DevicePoll.SlowDown, classify(400, "slow_down"))
        assertEquals(DevicePoll.Declined, classify(400, "authorization_declined"))
        assertEquals(DevicePoll.Declined, classify(400, "access_denied"))
        assertEquals(DevicePoll.Expired, classify(400, "expired_token"))
        assertEquals(DevicePoll.Expired, classify(400, "invalid_grant"))
        assertEquals(DevicePoll.Failed("bad client"), classify(400, "invalid_client", "bad client"))
    }

    @Test
    fun `서버의 일시 장애는 실패가 아니다`() {
        assertEquals(DevicePoll.Pending, classify(503, null))
        assertEquals(DevicePoll.Pending, classify(429, null))
        assertEquals(DevicePoll.Failed("HTTP 404"), classify(404, null))
    }

    @Test
    fun `코드가 채워진 주소를 만든다`() {
        val code = DeviceCode("ABCD2345", "M.C5+x/1", "https://www.microsoft.com/link", 5, 0)
        assertEquals("https://www.microsoft.com/link?otc=ABCD2345", code.browserUrl)
        assertEquals("microsoft.com/link", code.typedAddress)
    }

    @Test
    fun `XSTS 거절 사유를 옮긴다`() {
        assertEquals(LoginFailure.NO_XBOX_PROFILE, LoginFailure.fromXErr(2_148_916_233))
        assertEquals(LoginFailure.CHILD_ACCOUNT, LoginFailure.fromXErr(2_148_916_238))
        assertEquals(LoginFailure.SERVER, LoginFailure.fromXErr(1))
    }
}
