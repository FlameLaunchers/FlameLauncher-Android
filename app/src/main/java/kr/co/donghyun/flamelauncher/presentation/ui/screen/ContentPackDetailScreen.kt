import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.setting.SettingManager
import kr.co.donghyun.flamelauncher.presentation.ContentDetail
import kr.co.donghyun.flamelauncher.presentation.ui.components.HtmlWebView
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.screen.ContentType
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

/**
 * 컨텐츠 상세 화면.
 * - 상단: 뒤로가기 + 타이틀
 * - 헤더: 로고, 이름, 다운로드 수, 요약
 * - 스크린샷 캐러셀 (탭하면 onImageClick으로 인덱스 전달 → Activity에서 풀스크린 뷰어 띄움)
 * - 설명 (HTML 파싱된 평문)
 * - 제목 줄 오른쪽: 설치/열기 (가로 화면은 짧아서 아래 띠를 따로 두지 않는다)
 *
 * default package에 두는 이유는 기존 코드(`import ModPackDetailScreen`)가
 * default package import를 가정하고 있었기 때문에 그대로 호환되도록 맞춤.
 */
@Composable
fun ContentPackDetailScreen(
    modId: Int,
    modName: String,
    modSummary: String,
    modLogo: String?,
    modDownloads: Long,
    detail: ContentDetail?,
    isLoading: Boolean,
    isInstalled: Boolean,
    contentType: ContentType,
    onBack: () -> Unit,
    onInstall: () -> Unit,
    onLaunch: () -> Unit,
    onImageClick: (Int) -> Unit
) {
    val tablet = isTablet()
    val compact = isCompact()

    val context = LocalContext.current
    var showCautionDialog by remember { mutableStateOf(false) }
    var doNotShowAgain by remember { mutableStateOf(false) }

    val setting = SettingManager.load(context)

    PixelScreen(
        title = stringResource(R.string.details_label),
        onBack = onBack,
        trailing = {
            PixelButton(
                text = stringResource(if (isInstalled) R.string.open_button else R.string.install_label),
                onClick = {
                    when {
                        isInstalled -> onLaunch()
                        // 모드팩만 "완전하지 않습니다" 경고를 띄운다.
                        // 데이터팩/리소스팩/셰이더 등은 해당 경고가 부적절하므로 바로 설치 흐름으로.
                        contentType == ContentType.MODPACK && !setting.neverShowCautionAgain -> showCautionDialog = true
                        else -> onInstall()
                    }
                },
                modifier = Modifier.width(if (tablet) 160.dp else 128.dp),
                icon = if (isInstalled) PixelIcon.Play else PixelIcon.Download,
                height = 36.dp,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (tablet) 16.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().pixelBox(PixelBox.Panel).padding(if (tablet) 16.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = modLogo,
                    contentDescription = null,
                    modifier = Modifier.size(if (tablet) 88.dp else if (compact) 52.dp else 72.dp),
                    contentScale = ContentScale.Crop
                )
                Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                    Text(modName, color = TextMain, fontSize = if (compact) 12.sp else 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, shadow = true)
                    PixelLabel(formatDownloads(modDownloads), PixelIcon.Download, iconSize = 12.dp,
                        color = Flame, fontSize = 11.sp)
                    if (modSummary.isNotBlank()) {
                        Text(modSummary, color = TextSub, fontSize = if (tablet) 12.sp else 10.sp,
                            maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            val screenshots = detail?.screenshots ?: listOf()
            if (screenshots.isNotEmpty()) {
                PixelSectionTitle(stringResource(R.string.screenshots_label))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(screenshots.size) { index ->
                        AsyncImage(
                            model = screenshots[index].thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .height(if (tablet) 140.dp else 110.dp)
                                .aspectRatio(16f / 9f)
                                .pixelBox(PixelBox.Slot)
                                .clickable { onImageClick(index) }
                                .padding((2 * PixelBox.UNIT_DP).dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            PixelSection(stringResource(R.string.description_label)) {
                when {
                    isLoading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PixelSpinner(size = 18.dp)
                        Text(stringResource(R.string.loading_ellipsis), color = TextSub, fontSize = 12.sp)
                    }
                    // rawHtml 이 있으면 이미지·태그까지 포함해 WebView 로 그대로 렌더링.
                    detail?.rawHtml?.isNotBlank() == true ->
                        HtmlWebView(html = detail.rawHtml, modifier = Modifier.fillMaxWidth())
                    detail?.description?.isNotBlank() == true ->
                        Text(detail.description, color = TextMain, fontSize = 12.sp, lineHeight = 18.sp)
                    else -> Text(stringResource(R.string.no_description), color = TextSub, fontSize = 12.sp)
                }
            }
        }
    }

    if (showCautionDialog && !setting.neverShowCautionAgain) {
        PixelDialog(
            title = stringResource(R.string.modpack_incomplete_warning),
            onDismiss = { showCautionDialog = false },
            icon = PixelIcon.Warning,
            maxWidth = 520.dp,
            buttons = {
                PixelButton(stringResource(R.string.cancel_button), { showCautionDialog = false },
                    Modifier.weight(1f), role = PixelRole.Stone)
                PixelButton(stringResource(R.string.understood_button), {
                    showCautionDialog = false
                    onInstall()
                    SettingManager.save(context, setting.copy(neverShowCautionAgain = doNotShowAgain))
                }, Modifier.weight(1f))
            },
        ) {
            Text(stringResource(R.string.modpack_caution_body), color = TextMain, fontSize = 12.sp, lineHeight = 18.sp)
            Row(
                Modifier.fillMaxWidth().pixelToggleable(doNotShowAgain) { doNotShowAgain = it }.padding(vertical = 6.dp),
                Arrangement.spacedBy(10.dp),
                Alignment.CenterVertically,
            ) {
                PixelCheckbox(doNotShowAgain)
                Text(stringResource(R.string.dont_show_again), color = TextSub, fontSize = 12.sp)
            }
        }
    }
}

/** 1,234 / 12.3K / 1.2M 형태로 표시 */
private fun formatDownloads(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}
