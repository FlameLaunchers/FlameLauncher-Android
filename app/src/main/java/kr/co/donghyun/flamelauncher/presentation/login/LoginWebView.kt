package kr.co.donghyun.flamelauncher.presentation.login

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

/** 페이지가 다 뜬 뒤 이만큼 지나도 비어 있으면 멈춘 것으로 본다. */
private const val BLANK_CHECK_MS = 10_000L

/** 글자도, 입력칸도, 그림도 없으면 "blank". */
private const val BLANK_CHECK_JS =
    "(function(){var b=document.body;return b&&(b.innerText.trim()||" +
        "b.querySelector('input:not([type=hidden]),button,img,svg,canvas,iframe'))?'ok':'blank'})()"

/**
 * 보조 로그인용 웹뷰. 기본은 코드 로그인이고(LoginScreen), 그게 안 될 때만 쓴다.
 * 웹뷰의 콜백은 전부 메인 스레드에서 온다.
 */
@SuppressLint("SetJavaScriptEnabled", "ViewConstructor")
class LoginWebView(
    context: Context,
    private val authUrl: String,
    private val onRedirect: (String) -> Boolean,
    private val onBlankPage: (String?) -> Unit,
    private val onError: (String) -> Unit,
) : WebView(context) {

    /** 지금 페이지의 HTTP 상태(오류일 때만). 빈 페이지 안내에 같이 보여준다. */
    private var httpError: Int? = null
    private var closed = false

    private val blankCheck = Runnable {
        evaluateJavascript(BLANK_CHECK_JS) { result ->
            if (closed || result?.contains("blank") != true) return@evaluateJavascript
            // ⚠️ 쿼리는 빼고 보여준다 — 인증 코드나 이메일이 스크린샷에 찍혀 나간다.
            val page = url?.substringBefore('?')?.substringBefore('#') ?: "about:blank"
            onBlankPage(page + (httpError?.let { " (HTTP $it)" } ?: ""))
        }
    }

    init {
        // ⚠️ Compose 는 크기를 안 정한 뷰를 WRAP_CONTENT 로 붙인다. WebView 는
        //    높이가 WRAP_CONTENT 면 **레이아웃 높이를 0 으로** 두므로(100vh = 0)
        //    화면 높이에 맞춰 그리는 페이지가 통째로 하얗게 나온다.
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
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
                return onRedirect(url)
            }

            // shouldOverrideUrlLoading 은 POST 이동에는 불리지 않는다(문서).
            // 그렇게 완료 페이지에 닿은 경우를 여기서 받는다.
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                view?.removeCallbacks(blankCheck)
                onBlankPage(null)
                httpError = null
                if (url != null && onRedirect(url)) view?.stopLoading()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                view?.removeCallbacks(blankCheck)
                view?.postDelayed(blankCheck, BLANK_CHECK_MS)
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true) httpError = errorResponse?.statusCode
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
                onError(
                    "${error?.description ?: "알 수 없는 오류"} (${request.url})"
                )
            }
        }
        restart()
    }

    /**
     * 쿠키를 비우고 처음부터 연다.
     *
     * ⚠️ 안드로이드 WebView 는 지난 로그인 쿠키를 계속 들고 있어서 "이미 추가된 계정" 목록이 뜨고,
     *    그걸 고르면 흰 화면에서 멈춘다는 제보가 있다(이슈 #4). iOS 판은 처음부터 쿠키를 남기지
     *    않아 그 단계가 아예 없다. 갱신 토큰은 앱이 따로 저장하므로 로그인은 풀리지 않는다.
     */
    fun restart() {
        removeCallbacks(blankCheck)
        onBlankPage(null)
        CookieManager.getInstance().removeAllCookies { if (!closed) loadUrl(authUrl) }
    }

    /** 화면에서 빠질 때 부른다. */
    fun close() {
        closed = true
        removeCallbacks(blankCheck)
        stopLoading()
        destroy()
    }
}
