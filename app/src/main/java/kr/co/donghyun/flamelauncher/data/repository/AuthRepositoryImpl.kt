package kr.co.donghyun.flamelauncher.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kr.co.donghyun.flamelauncher.data.auth.AuthSession
import kr.co.donghyun.flamelauncher.data.auth.MicrosoftAuthManager
import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.domain.model.LoginStep
import kr.co.donghyun.flamelauncher.domain.model.UserSession
import kr.co.donghyun.flamelauncher.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

/** AuthRepository 구현체 — 기존 MicrosoftAuthManager(SharedPreferences 기반)를 감싼다. */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AuthRepository {
    override fun getSession(): UserSession? {
        val session = MicrosoftAuthManager.loadSession(context)
        if (session == null || session.refreshToken.isEmpty()) return null
        return UserSession(username = session.username, uuid = session.uuid)
    }

    override fun getAuthUrl(): String = MicrosoftAuthManager.getAuthUrl()

    override fun isRedirectUri(url: String): Boolean = url.startsWith(MicrosoftAuthManager.REDIRECT_URI)

    override suspend fun requestDeviceCode(): DeviceCode =
        withContext(Dispatchers.IO) { MicrosoftAuthManager.requestDeviceCode() }

    override suspend fun login(code: DeviceCode, onStep: (LoginStep) -> Unit): UserSession =
        finish { MicrosoftAuthManager.loginWithDeviceCode(code, onStep) }

    override suspend fun login(authorizationCode: String, onStep: (LoginStep) -> Unit): UserSession =
        finish { MicrosoftAuthManager.loginWithCode(authorizationCode, onStep) }

    private suspend fun finish(obtain: suspend () -> AuthSession): UserSession =
        withContext(Dispatchers.IO) {
            val session = obtain()
            // 화면을 닫아 취소된 로그인이 늦게 끝나 세션을 저장하면 안 된다.
            ensureActive()
            MicrosoftAuthManager.saveSession(context, session)
            UserSession(username = session.username, uuid = session.uuid)
        }
}
