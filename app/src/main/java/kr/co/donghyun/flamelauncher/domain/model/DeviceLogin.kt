package kr.co.donghyun.flamelauncher.domain.model

import java.io.Serializable

/**
 * 코드 로그인(OAuth 기기 코드 방식, RFC 8628). iOS 판 DeviceLogin.swift 와 같은 규칙이다.
 *
 * 앱은 짧은 코드를 받아 보여주기만 하고, 로그인은 브라우저에서 한다. 앱 안에 웹뷰를 띄우지
 * 않으므로 빈 화면에서 멈추는 문제(이슈 #3·#4)가 없고, 비밀번호가 앱을 거치지 않는다.
 *
 * Serializable 인 이유: 브라우저에 가 있는 동안 시스템이 앱을 죽여도 같은 코드로 이어서
 * 기다리려고 SavedStateHandle 에 넣는다.
 */
data class DeviceCode(
    val userCode: String,
    val deviceCode: String,
    val verificationUri: String,
    val intervalSeconds: Int,
    /** epoch milliseconds */
    val expiresAt: Long,
) : Serializable {
    /** 코드가 미리 채워진 주소. microsoft.com/link 는 `otc` 를 그대로 넘겨받는다(실측 2026-12-25). */
    val browserUrl: String get() = "$verificationUri?otc=$userCode"

    /** 다른 기기에서 직접 칠 주소. */
    val typedAddress: String get() = verificationUri.removePrefix("https://").removePrefix("www.")

    companion object {
        private const val serialVersionUID = 1L
    }
}

/** 승인을 기다리는 동안 서버가 돌려주는 "오류"의 뜻. 대부분은 오류가 아니라 **아직**이다. */
sealed interface DevicePoll {
    data object Pending : DevicePoll
    data object SlowDown : DevicePoll
    data object Declined : DevicePoll
    data object Expired : DevicePoll
    data class Failed(val detail: String) : DevicePoll

    companion object {
        fun classify(status: Int, error: String?, description: String?): DevicePoll = when (error) {
            "authorization_pending" -> Pending
            "slow_down" -> SlowDown
            "authorization_declined", "access_denied" -> Declined
            // live.com 은 다 쓴 코드나 지난 코드를 invalid_grant 로도 돌려준다.
            "expired_token", "code_expired", "invalid_grant" -> Expired
            // 본문에 사유가 없는 5xx·429 는 서버 쪽 일시 장애다. 코드는 살아 있으니 계속 기다린다.
            null -> if (status >= 500 || status == 429) Pending else Failed("HTTP $status")
            else -> Failed(description ?: error)
        }
    }
}

/** 승인 뒤에 거치는 단계. 화면에 그대로 순서대로 보여준다. */
enum class LoginStep { MICROSOFT, XBOX, MINECRAFT, PROFILE }

/** 로그인이 안 된 이유. 문구는 화면이 고른다. */
enum class LoginFailure {
    DECLINED, CODE_EXPIRED, NETWORK, NO_XBOX_PROFILE, REGION_BLOCKED, ADULT_CHECK, CHILD_ACCOUNT, NO_GAME, SERVER;

    companion object {
        /** XSTS 는 거절 사유를 본문의 XErr 코드로만 알려준다. */
        fun fromXErr(code: Long?): LoginFailure = when (code) {
            2_148_916_233L -> NO_XBOX_PROFILE
            2_148_916_235L -> REGION_BLOCKED
            2_148_916_236L, 2_148_916_237L -> ADULT_CHECK
            2_148_916_238L -> CHILD_ACCOUNT
            else -> SERVER
        }
    }
}

class LoginException(val failure: LoginFailure, val detail: String? = null) :
    Exception(detail ?: failure.name)
