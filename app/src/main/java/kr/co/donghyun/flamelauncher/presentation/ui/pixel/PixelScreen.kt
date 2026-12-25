package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/** 제목 줄 + 본문. 메인을 뺀 모든 화면의 틀. */
@Composable
fun PixelScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Column(modifier.fillMaxSize().pixelBackground().systemBarsPadding()) {
    PixelHeader(title, onBack, trailing = trailing)
    content()
}

/** @param closes 뒤로 가는 화면이 아니라 닫는 판. */
@Composable
fun PixelHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    closes: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) = Row(
    modifier.fillMaxWidth().pixelBar().padding(horizontal = 12.dp, vertical = 6.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically,
) {
    PixelIconButton(
        if (closes) PixelIcon.Cross else PixelIcon.Back,
        stringResource(if (closes) R.string.close_button else R.string.back_button),
        onBack,
    )
    Text(
        title,
        Modifier.weight(1f).semantics { heading() },
        color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis, shadow = true, fit = true,
    )
    trailing()
}

/**
 * 가운데 뜨는 판. 시스템 알림·머티리얼 대화상자 대신 쓴다.
 *
 * [content] 가 길어도 [buttons] 는 늘 보인다(본문만 스크롤). 스스로 스크롤하는 본문(LazyColumn)은
 * [scrolls] 를 끈다.
 */
@Composable
fun PixelDialog(
    title: String,
    onDismiss: () -> Unit,
    icon: PixelIcon? = null,
    maxWidth: Dp = 440.dp,
    dismissable: Boolean = true,
    scrolls: Boolean = true,
    buttons: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Dialog(
    onDismissRequest = { if (dismissable) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(remember { MutableInteractionSource() }, null, enabled = dismissable, onClick = onDismiss)
            .safeDrawingPadding()
            .padding(16.dp),
        Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .pixelPanel()
                // 판 안을 눌러도 뒤의 "바깥 누르면 닫기" 로 새지 않게 한다.
                .clickable(remember { MutableInteractionSource() }, null, onClick = {})
                .padding(horizontal = 20.dp, vertical = 18.dp),
            Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.align(Alignment.CenterHorizontally).semantics { heading() },
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                if (icon != null) PixelIconImage(icon, 20.dp, shadow = true)
                Text(title, color = Flame, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, shadow = true)
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                Arrangement.spacedBy(10.dp),
                content = content,
            )
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), content = buttons)
        }
    }
}

/** 문구 한 덩이 + 버튼. */
@Composable
fun PixelAlert(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    icon: PixelIcon? = null,
    dismissable: Boolean = true,
    buttons: @Composable RowScope.() -> Unit,
) = PixelDialog(title, onDismiss, icon, dismissable = dismissable, buttons = buttons) {
    Text(message, Modifier.fillMaxWidth(), TextMain, 12.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
}

/** 끝날 때까지 닫지 못하는 진행 표시. [fraction] 을 알면 막대를 붙인다. */
@Composable
fun PixelProgressDialog(message: String, fraction: Float? = null, detail: String? = null) =
    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = 420.dp).padding(16.dp).pixelPanel().padding(horizontal = 22.dp, vertical = 20.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PixelSpinner(size = 30.dp)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(message, color = TextMain, fontSize = 13.sp)
                    if (detail != null) Text(detail, color = TextSub, fontSize = 10.sp)
                }
            }
            if (fraction != null) PixelProgressBar(fraction)
        }
    }
