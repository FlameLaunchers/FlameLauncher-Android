package kr.co.donghyun.flamelauncher.presentation.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.update.GithubRelease
import kr.co.donghyun.flamelauncher.data.util.markdownToHtml
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/**
 * "업데이트가 있습니다" 팝업. GitHub 릴리스 노트를 HTML 로 렌더해 보여준다.
 * "이 버전 건너뛰기" 를 체크한 채 닫으면 그 버전을 건너뛴다.
 *
 * @param onSkip   해당 태그를 저장해 다시 안내하지 않고 닫기(체크박스 체크 상태로 닫을 때)
 * @param onLater  이번만 닫기(체크 안 함)
 * @param onDownload 다운로드 처리 후 닫기(내부에서 URL 열기까지 하고 이 콜백은 닫기만)
 */
@Composable
fun UpdateAvailableDialog(
    release: GithubRelease,
    onDownload: () -> Unit,
    onSkip: () -> Unit,
    onLater: () -> Unit,
) {
    val context = LocalContext.current
    val notesHtml = remember(release) { markdownToHtml(release.body) }

    // 체크박스 상태 — 체크된 채로 닫거나 다운로드하면 이 버전을 건너뛴다.
    var skipThisVersion by remember { mutableStateOf(false) }

    // 체크 여부에 따라 "닫기"를 건너뛰기 저장(onSkip) 또는 단순 닫기(onLater)로 분기.
    val closeAction: () -> Unit = { if (skipThisVersion) onSkip() else onLater() }

    PixelDialog(
        title = stringResource(R.string.update_available_title),
        onDismiss = closeAction,
        icon = PixelIcon.Star,
        maxWidth = 560.dp,
        buttons = {
            // 노트가 길어도 늘 보이게 버튼 줄에 같이 둔다.
            Row(
                Modifier.weight(1.3f).pixelToggleable(skipThisVersion) { skipThisVersion = it }.padding(vertical = 10.dp),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                PixelCheckbox(skipThisVersion)
                Text(stringResource(R.string.skip_this_version), color = TextSub, fontSize = 11.sp, maxLines = 2)
            }
            PixelButton(stringResource(R.string.close_button), closeAction, Modifier.weight(1f), role = PixelRole.Stone)
            PixelButton(stringResource(R.string.download_button), {
                val url = release.apkUrl ?: release.htmlUrl
                if (url.isNotBlank()) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, url.toUri())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                // 다운로드로 닫을 때도 체크 상태를 반영(건너뛰기 저장 or 단순 닫기).
                if (skipThisVersion) onSkip() else onDownload()
            }, Modifier.weight(1f), icon = PixelIcon.Download)
        },
    ) {
        Text("${release.name} (${release.tagName})", Modifier.fillMaxWidth(), TextMain, 12.sp, textAlign = TextAlign.Center)
        if (notesHtml.isNotBlank()) {
            HtmlWebView(
                html = notesHtml,
                modifier = Modifier.fillMaxWidth(),
                baseUrl = release.htmlUrl.ifBlank { null },
            )
        } else {
            Text(stringResource(R.string.update_available_body), color = TextSub, fontSize = 12.sp)
        }
    }
}
