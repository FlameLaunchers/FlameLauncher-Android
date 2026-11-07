package kr.co.donghyun.flamelauncher.presentation

import kr.co.donghyun.flamelauncher.R
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dagger.hilt.android.AndroidEntryPoint
import kr.co.donghyun.flamelauncher.presentation.base.BaseActivity
import kr.co.donghyun.flamelauncher.presentation.login.LoginEvent
import kr.co.donghyun.flamelauncher.presentation.login.LoginViewModel
import kr.co.donghyun.flamelauncher.presentation.ui.theme.BgBorder
import kr.co.donghyun.flamelauncher.presentation.ui.theme.BgSurface
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.FlameLauncherTheme
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/**
 * Microsoft 로그인 웹뷰 화면 — Clean Architecture 마이그레이션 완료.
 * 실제 토큰 교환/세션 저장은 LoginViewModel → AuthRepository 로 옮겼다.
 * WebView 자체는 Android API 라 Activity 에 남아있다.
 */
@AndroidEntryPoint
class LoginActivity : BaseActivity() {

    companion object {
        const val RESULT_ERROR = "login_error"
    }

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreated() {
        setContent {
            FlameLauncherTheme {
                val isLoading by viewModel.isLoading.collectAsState()
                val statusMessage by viewModel.statusMessage.collectAsState()

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is LoginEvent.Success -> {
                                setResult(RESULT_OK, Intent())
                                finish()
                            }
                            is LoginEvent.Failure -> {
                                setResult(RESULT_CANCELED, Intent().putExtra(RESULT_ERROR, event.message))
                                finish()
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0008))) {
                    // WebView 는 로딩 중에도 화면에서 빼지 않는다(항상 컴포지션에 유지).
                    // redirect 감지 즉시 이 웹페이지 위에 팝업만 오버레이로 띄운다.
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true

                                // ⚠️ 안드로이드 WebView 의 기본 UA 에는 "; wv" 가 들어간다.
                                //    마이크로소프트 로그인은 그걸 보고 **임베디드 웹뷰를 차단**하는데,
                                //    차단 화면이 아니라 **빈 흰 화면**이 뜬다(이슈 #3).
                                //    iOS 의 WKWebView 는 사파리와 같은 UA 라 애초에 걸리지 않는다 —
                                //    같은 client_id·리디렉션인데 iOS 만 되던 이유가 이것이다.
                                settings.userAgentString =
                                    settings.userAgentString.replace("; wv", "")

                                // login.live.com 은 교차 사이트 쿠키를 쓴다. 웹뷰는 그걸 기본으로
                                // 막아서(앱마다 다름) 로그인 폼이 통째로 안 뜰 수 있다.
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                // 로그인 과정에서 window.open / JS 대화상자가 나온다.
                                // WebChromeClient 가 없으면 그 호출이 조용히 버려진다.
                                webChromeClient = WebChromeClient()

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString() ?: return false
                                        if (viewModel.isRedirectUri(url)) {
                                            val code = request.url?.getQueryParameter("code")
                                            if (code != null) viewModel.login(code)
                                            return true
                                        }
                                        return false
                                    }

                                    // ⚠️ 예전에는 오류를 아무도 안 받아서 **흰 화면만** 남았다.
                                    //    사용자가 "로그인이 안 된다" 외에 말할 수 있는 게 없었다(이슈 #3).
                                    //    메인 프레임 오류만 올린다 — 광고·추적 리소스 실패는 정상이다.
                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame != true) return
                                        viewModel.noteWebError(
                                            "${error?.description ?: "알 수 없는 오류"} (${request.url})"
                                        )
                                    }
                                }
                                loadUrl(viewModel.getAuthUrl())
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isLoading) {
                        // 마인크래프트 부팅 오버레이(MinecraftBootOverlay)와 동일한 카드형 팝업을
                        // 웹페이지 위에 스크림과 함께 띄운다(다이얼로그처럼).
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 340.dp)
                                    .fillMaxWidth(0.85f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(BgSurface)
                                    .border(1.dp, BgBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 24.dp, vertical = 22.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    CircularProgressIndicator(color = Flame, modifier = Modifier.size(36.dp))
                                    Column {
                                        Text(
                                            getString(R.string.logging_in),
                                            color = TextMain,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (statusMessage.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(statusMessage, color = TextSub, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
