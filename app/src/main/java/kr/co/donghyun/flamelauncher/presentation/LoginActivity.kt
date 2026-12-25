package kr.co.donghyun.flamelauncher.presentation

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.presentation.base.BaseActivity
import kr.co.donghyun.flamelauncher.presentation.login.LoginScreen
import kr.co.donghyun.flamelauncher.presentation.login.LoginState
import kr.co.donghyun.flamelauncher.presentation.login.LoginViewModel
import kr.co.donghyun.flamelauncher.presentation.login.LoginWebView
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.FlameLauncherTheme
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/**
 * Microsoft 로그인. 화면은 LoginScreen, 흐름은 LoginViewModel 이 갖고,
 * 여기서는 브라우저를 열고 닫는 일과 결과를 돌려주는 일만 한다.
 */
@AndroidEntryPoint
class LoginActivity : BaseActivity() {

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreated() {
        setContent {
            FlameLauncherTheme {
                val state by viewModel.state.collectAsState()

                LaunchedEffect(state) {
                    when (state) {
                        is LoginState.SigningIn, is LoginState.Failed -> closeBrowser()
                        is LoginState.Done -> {
                            closeBrowser()
                            setResult(RESULT_OK)
                            delay(1400)
                            finish()
                        }
                        else -> Unit
                    }
                }

                if (state == LoginState.Web) {
                    BackHandler { viewModel.startDeviceLogin() }
                    WebLogin()
                } else {
                    LoginScreen(
                        state = state,
                        onOpenBrowser = ::openBrowser,
                        onCopy = ::copy,
                        onRetry = { viewModel.startDeviceLogin() },
                        onWebLogin = viewModel::startWebLogin,
                        onClose = ::finish,
                    )
                }
            }
        }
    }

    /**
     * 브라우저를 앱 위에 연다(Custom Tab). 지원하지 않는 브라우저면 그냥 일반 창으로 열린다.
     * 세션을 붙이지 않으므로 라이브러리 없이 이 값 하나로 충분하다.
     */
    private fun openBrowser(code: DeviceCode) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(code.browserUrl))
            .putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.login_no_browser, Toast.LENGTH_LONG).show()
        }
    }

    /** 승인이 끝났으면 위에 떠 있는 브라우저를 걷어내고 이 화면을 다시 앞으로 가져온다. */
    private fun closeBrowser() {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    private fun copy(code: String) {
        getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("login code", code))
    }

    // ── 보조 수단: 웹뷰 ──────────────────────────────────────────────────

    @Composable
    private fun WebLogin() {
        val blankPage by viewModel.blankPage.collectAsState()
        var webView by remember { mutableStateOf<LoginWebView?>(null) }

        Box(Modifier.fillMaxSize().pixelBackground().safeDrawingPadding()) {
            AndroidView(
                factory = { context ->
                    LoginWebView(
                        context, viewModel.getAuthUrl(),
                        onRedirect = viewModel::handleRedirect,
                        onBlankPage = viewModel::setBlankPage,
                        onError = viewModel::noteWebError,
                    ).also { webView = it }
                },
                onRelease = { it.close() },
                modifier = Modifier.fillMaxSize(),
            )

            PixelIconButton(
                PixelIcon.Cross, stringResource(R.string.close_button), { viewModel.startDeviceLogin() },
                Modifier.align(Alignment.TopEnd).padding(8.dp),
            )

            blankPage?.let { page ->
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(0.85f)
                        .pixelPanel()
                        .padding(18.dp),
                    Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.login_blank_page), color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(page, color = TextSub, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PixelButton(
                            stringResource(R.string.login_use_code), { viewModel.startDeviceLogin() },
                            Modifier.weight(1f), role = PixelRole.Stone,
                        )
                        PixelButton(stringResource(R.string.retry_button), { webView?.restart() }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
