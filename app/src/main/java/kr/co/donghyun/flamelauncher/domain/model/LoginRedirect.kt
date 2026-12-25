package kr.co.donghyun.flamelauncher.domain.model

import java.net.URLDecoder

/**
 * 마이크로소프트 로그인이 끝나고 돌아온 리디렉션 URL 의 결과.
 * 화면 없이 테스트할 수 있도록 android.net.Uri 를 쓰지 않는다(iOS 판 parse(redirect:) 와 같은 규칙).
 */
sealed interface LoginRedirect {
    data class Code(val code: String) : LoginRedirect

    /** 사용자가 동의 화면에서 거절했다. */
    data object Cancelled : LoginRedirect

    /** 코드 대신 오류가 왔다. [detail] 은 서버가 준 설명 그대로다. */
    data class Error(val detail: String) : LoginRedirect

    companion object {
        fun parse(url: String): LoginRedirect {
            val params = url.substringAfter('?', "").substringBefore('#')
                .split('&')
                .filter { '=' in it }
                .associate { it.substringBefore('=') to decode(it.substringAfter('=')) }

            val code = params["code"]
            if (!code.isNullOrEmpty()) return Code(code)

            val error = params["error"]
            if (error?.startsWith("access_denied") == true) return Cancelled
            return Error(
                listOfNotNull(error, params["error_description"])
                    .filter { it.isNotBlank() }
                    .joinToString(": ")
                    .ifEmpty { "no authorization code" }
            )
        }

        private fun decode(value: String): String =
            try { URLDecoder.decode(value, "UTF-8") } catch (_: IllegalArgumentException) { value }
    }
}
