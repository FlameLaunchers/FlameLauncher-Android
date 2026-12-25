package kr.co.donghyun.flamelauncher.presentation.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.domain.model.LoginException
import kr.co.donghyun.flamelauncher.domain.model.LoginFailure
import kr.co.donghyun.flamelauncher.domain.model.LoginRedirect
import kr.co.donghyun.flamelauncher.domain.model.LoginStep
import kr.co.donghyun.flamelauncher.domain.model.UserSession
import kr.co.donghyun.flamelauncher.domain.repository.AuthRepository
import java.io.IOException
import javax.inject.Inject

/** 로그인 화면이 그리는 상태. iOS 판 LoginPhase 와 같다(웹뷰만 별도 화면이라 여기 있다). */
sealed interface LoginState {
    data object RequestingCode : LoginState
    data class Waiting(val code: DeviceCode) : LoginState

    /** 보조 수단: 앱 안의 웹뷰로 로그인하는 중. */
    data object Web : LoginState
    data class SigningIn(val step: LoginStep) : LoginState
    data class Done(val user: UserSession) : LoginState
    data class Failed(val failure: LoginFailure, val detail: String?) : LoginState
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private companion object {
        const val KEY_CODE = "device_code"
    }

    private val _state = MutableStateFlow<LoginState>(LoginState.RequestingCode)
    val state: StateFlow<LoginState> = _state.asStateFlow()

    /** 웹뷰가 빈 페이지에 멈췄을 때 그 페이지의 주소(쿼리 제외). null 이면 정상. */
    private val _blankPage = MutableStateFlow<String?>(null)
    val blankPage: StateFlow<String?> = _blankPage.asStateFlow()

    private var job: Job? = null
    private var redirectHandled = false

    init {
        // 브라우저에 가 있는 동안 앱이 죽었다 살아났으면 **같은 코드로** 이어서 기다린다.
        // 새 코드를 받으면 사용자가 방금 승인한 것이 헛일이 된다.
        startDeviceLogin(saved.get<DeviceCode>(KEY_CODE)?.takeIf { it.expiresAt > System.currentTimeMillis() })
    }

    fun startDeviceLogin(resume: DeviceCode? = null) {
        _blankPage.value = null
        _state.value = resume?.let(LoginState::Waiting) ?: LoginState.RequestingCode
        run {
            val code = resume ?: repository.requestDeviceCode()
            ensureActive()
            saved[KEY_CODE] = code
            _state.value = LoginState.Waiting(code)
            repository.login(code, ::onStep)
        }
    }

    // ── 웹뷰 로그인 ──────────────────────────────────────────────────────

    fun getAuthUrl(): String = repository.getAuthUrl()

    fun startWebLogin() {
        job?.cancel()
        redirectHandled = false
        _blankPage.value = null
        _state.value = LoginState.Web
    }

    fun setBlankPage(page: String?) { _blankPage.value = page }

    /**
     * 로그인 완료 리디렉션이면 결과를 처리하고 true 를 돌려준다.
     *
     * ⚠️ 예전에는 `code` 가 있을 때만 처리하고 **없으면 아무것도 안 한 채** 이동만 막았다.
     *    서버가 오류를 돌려주면 직전 화면(대개 자동 제출용 빈 페이지)에 영영 멈춘다(이슈 #4).
     */
    fun handleRedirect(url: String): Boolean {
        if (!repository.isRedirectUri(url)) return false
        if (redirectHandled) return true
        redirectHandled = true
        _blankPage.value = null
        when (val result = LoginRedirect.parse(url)) {
            is LoginRedirect.Code -> {
                _state.value = LoginState.SigningIn(LoginStep.MICROSOFT)
                run { repository.login(result.code, ::onStep) }
            }
            LoginRedirect.Cancelled -> startDeviceLogin()
            is LoginRedirect.Error ->
                _state.value = LoginState.Failed(LoginFailure.SERVER, "Microsoft: ${result.detail}")
        }
        return true
    }

    /**
     * 로그인 페이지 자체가 안 뜬 경우. 예전에는 아무도 안 받아서 **흰 화면만** 남았다
     * (이슈 #3) — 사용자가 전할 수 있는 정보가 "로그인이 안 된다" 뿐이었다.
     */
    fun noteWebError(detail: String) {
        if (_state.value == LoginState.Web) _state.value = LoginState.Failed(LoginFailure.NETWORK, detail)
    }

    // ── 공통 ────────────────────────────────────────────────────────────

    private fun onStep(step: LoginStep) { _state.value = LoginState.SigningIn(step) }

    private fun run(login: suspend CoroutineScope.() -> UserSession) {
        job?.cancel()
        job = viewModelScope.launch {
            try {
                val user = login()
                saved.remove<DeviceCode>(KEY_CODE)
                _state.value = LoginState.Done(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 다른 방법으로 바꾼 뒤 늦게 도착한 실패가 새 화면을 덮으면 안 된다.
                ensureActive()
                saved.remove<DeviceCode>(KEY_CODE)
                _state.value = when (e) {
                    is LoginException -> LoginState.Failed(e.failure, e.detail)
                    is IOException -> LoginState.Failed(LoginFailure.NETWORK, e.message)
                    else -> LoginState.Failed(LoginFailure.SERVER, e.message ?: e.javaClass.simpleName)
                }
            }
        }
    }
}
