package kr.co.donghyun.flamelauncher.domain.repository

import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.domain.model.LoginStep
import kr.co.donghyun.flamelauncher.domain.model.UserSession

/**
 * 로그인 세션 조회 + 로그인 플로우 계약. 브라우저·웹뷰를 띄우는 일은 화면 몫이다.
 * 로그인 함수는 실패하면 LoginException(또는 네트워크 오류면 IOException)을 던진다.
 */
interface AuthRepository {
    /** 현재 저장된 세션(없거나 refreshToken 이 비어있으면 null). */
    fun getSession(): UserSession?

    /** MS 로그인 웹뷰에 로드할 인증 URL. */
    fun getAuthUrl(): String

    /** 이 URL이 로그인 완료 리다이렉트 URI 인지(웹뷰에서 가로챌 시점 판단용). */
    fun isRedirectUri(url: String): Boolean

    /** 코드 로그인에 쓸 새 코드를 받는다. */
    suspend fun requestDeviceCode(): DeviceCode

    /** 브라우저에서 [code] 를 승인할 때까지 기다렸다가 세션을 저장하고 반환한다. */
    suspend fun login(code: DeviceCode, onStep: (LoginStep) -> Unit): UserSession

    /** 웹뷰가 받은 인증 코드로 로그인을 마치고 세션을 저장 후 반환한다. */
    suspend fun login(authorizationCode: String, onStep: (LoginStep) -> Unit): UserSession
}
