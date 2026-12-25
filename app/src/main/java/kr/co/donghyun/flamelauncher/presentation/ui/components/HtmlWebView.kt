package kr.co.donghyun.flamelauncher.presentation.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.PixelFont

/**
 * HTML(모드/모드팩 설명, 릴리스 노트 등)을 이미지까지 포함해 실제로 렌더링하는 뷰어.
 *
 * 기존에는 서버가 준 HTML 태그를 정규식으로 벗겨 평문만 보여줬는데, 그 과정에서
 * Modrinth 처럼 본문에 원시 HTML(`<img>`, `<details>` 등)이 섞여 있으면 태그가 그대로
 * 노출됐다. 여기서는 WebView 로 HTML 을 그대로 렌더링해 이미지·표·코드블록까지 보여준다.
 *
 * 배치 주의:
 *  - 부모가 세로 스크롤(Compose verticalScroll) 컨테이너인 곳에 넣는다는 전제로,
 *    WebView 자체 스크롤을 끄고 내용 높이만큼 자연스럽게 커지게 한다(WRAP_CONTENT).
 *
 * @param html      body 안에 들어갈 HTML 조각(또는 완전한 HTML). 이미지 태그 포함 가능.
 * @param baseUrl   상대 경로 이미지/링크 해석용 기준 URL(대부분 절대경로라 없어도 무방).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlWebView(
    html: String,
    modifier: Modifier = Modifier,
    baseUrl: String? = "https://www.curseforge.com/",
) {
    val density = LocalDensity.current.density
    // 글꼴 한 칸이 화면 픽셀의 정수배가 되는 크기(CSS px = dp).
    val document = remember(html, density) { wrapHtmlDocument(html, PixelFont.face(12f, false, density).px / density) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                // 부모(Compose)가 스크롤을 담당하므로 WebView 내부 스크롤/오버스크롤은 끈다.
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                isNestedScrollingEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER
                setBackgroundColor(AndroidColor.TRANSPARENT)

                settings.apply {
                    javaScriptEnabled = false               // 설명 렌더에 JS 불필요 — 보안상 끔
                    loadsImagesAutomatically = true
                    blockNetworkImage = false
                    @Suppress("DEPRECATION")
                    mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    domStorageEnabled = false
                    builtInZoomControls = false
                    displayZoomControls = false
                    setSupportZoom(false)
                    textZoom = 100
                }

                // 문서 내 링크는 앱이 아니라 외부 브라우저로 연다.
                webViewClient = object : WebViewClient() {
                    // 웹 보기는 앱 글꼴을 모른다. https 페이지라 file:// 도 막혀서, 가짜 주소로 건네준다.
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        val font = when (request.url.toString()) {
                            FONT_REGULAR -> R.font.galmuri11
                            FONT_BOLD -> R.font.galmuri11_bold
                            else -> return null
                        }
                        return WebResourceResponse(
                            "font/ttf", null, 200, "OK",
                            mapOf("Access-Control-Allow-Origin" to "*"),
                            view.resources.openRawResource(font),
                        )
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        return try {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                request.url,
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            view.context.startActivity(intent)
                            true
                        } catch (_: Exception) {
                            false
                        }
                    }
                }
            }
        },
        update = { web ->
            // 매 recomposition 마다 reload 되지 않도록 마지막 로드 내용을 tag 에 저장해 비교.
            if (web.tag != document) {
                web.tag = document
                web.loadDataWithBaseURL(baseUrl, document, "text/html", "UTF-8", null)
            }
        },
    )
}

private const val FONT_REGULAR = "https://fonts.flamelauncher.invalid/galmuri11.ttf"
private const val FONT_BOLD = "https://fonts.flamelauncher.invalid/galmuri11-bold.ttf"

/** body 조각을 픽셀 테마 CSS 로 감싼 완전한 HTML 문서로 만든다. 색은 iOS 의 ReleaseNotes.page 와 같다. */
private fun wrapHtmlDocument(body: String, size: Float): String = """
    <!DOCTYPE html>
    <html>
    <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
    <style>
      @font-face{font-family:'Galmuri';font-weight:400;src:url('$FONT_REGULAR');}
      @font-face{font-family:'Galmuri';font-weight:700;src:url('$FONT_BOLD');}
      html,body{margin:0;padding:0;background:transparent;}
      body{
        color:#D6D6D6;
        font:${size}px/1.75 'Galmuri',sans-serif;
        word-wrap:break-word;overflow-wrap:break-word;
      }
      img{max-width:100%!important;height:auto;margin:6px 0;}
      a{color:#8FB4FF;text-decoration:none;}
      strong{color:#FFFFFF;}
      h1,h2,h3,h4,h5,h6{color:#55FFFF;font-size:${size}px;line-height:1.4;margin:1.5em 0 .6em;text-shadow:1px 1px 0 #3F3F3F;}
      h1,h2{color:#FFFF55;border-bottom:2px solid #5C5C5C;padding-bottom:.4em;}
      h1{color:#FFFFFF;font-size:${size * 2}px;}
      p{margin:8px 0;}
      ul,ol{padding-left:22px;margin:8px 0;}
      code{background:#000000;color:#FFFFA0;padding:.16em .4em;font-family:'Galmuri',monospace;font-size:${size}px;}
      pre{background:rgba(0,0,0,.6);border:2px solid #5C5C5C;padding:12px;overflow-x:auto;}
      pre code{background:transparent;color:#D6D6D6;padding:0;}
      blockquote{border-left:4px solid #458E2C;margin:8px 0;padding:2px 0 2px 12px;color:#B4B4B4;}
      hr{border:none;border-top:2px solid #5C5C5C;margin:1.6em 0;}
      table{border-collapse:collapse;display:block;overflow-x:auto;max-width:100%;}
      th,td{border:1px solid #5C5C5C;padding:5px 9px;}
      th{background:#000000;color:#FFFFFF;}
      iframe,video{max-width:100%;}
    </style>
    </head>
    <body>$body</body>
    </html>
""".trimIndent()
