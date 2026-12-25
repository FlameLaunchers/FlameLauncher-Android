package kr.co.donghyun.flamelauncher.presentation.login

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.domain.model.LoginFailure
import kr.co.donghyun.flamelauncher.domain.model.LoginStep
import kr.co.donghyun.flamelauncher.domain.model.UserSession
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*

/**
 * 로그인 화면. 앱이 코드를 받아 보여주고, 로그인은 브라우저에서 한다(DeviceCode).
 * 앱은 가로 전용이라 왼쪽에 안내, 오른쪽에 지금 할 일을 둔다. iOS 판 LoginView 와 같은 구성이다.
 */
@Composable
fun LoginScreen(
    state: LoginState,
    onOpenBrowser: (DeviceCode) -> Unit,
    onCopy: (String) -> Unit,
    onRetry: () -> Unit,
    onWebLogin: () -> Unit,
    onClose: () -> Unit,
) {
    Box(Modifier.fillMaxSize().pixelBackground().safeDrawingPadding()) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 860.dp)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            LoginGuide(
                // 토큰을 처리하는 동안과 끝난 뒤에는 다른 방법으로 바꿀 이유가 없다.
                canSwitch = state !is LoginState.SigningIn && state !is LoginState.Done,
                onWebLogin = onWebLogin,
                modifier = Modifier.weight(0.42f),
            )
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .pixelBox(PixelBox.Panel)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = 236.dp)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (state) {
                    LoginState.RequestingCode, LoginState.Web -> Requesting()
                    is LoginState.Waiting -> Waiting(state.code, onOpenBrowser, onCopy)
                    is LoginState.SigningIn -> Steps(state.step)
                    is LoginState.Done -> Done(state.user)
                    is LoginState.Failed -> Failed(state, onRetry)
                }
            }
        }

        PixelIconButton(
            PixelIcon.Cross, stringResource(R.string.close_button), onClose,
            Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
    }
}

/** 왼쪽 안내. 할 일 세 줄과 보조 로그인 버튼. */
@Composable
private fun LoginGuide(canSwitch: Boolean, onWebLogin: () -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        PixelatedImage(R.drawable.img_logo, 48.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.login_title), color = TextMain,
            fontSize = 20.sp, fontWeight = FontWeight.Bold, shadow = true,
        )
        Spacer(Modifier.height(12.dp))
        listOf(R.string.login_guide_1, R.string.login_guide_2, R.string.login_guide_3)
            .forEachIndexed { index, text ->
                Row(Modifier.padding(bottom = 8.dp)) {
                    Text("${index + 1}", Modifier.width(20.dp), FlameAccent, 12.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(text), color = TextSub, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        Text(
            AnnotatedString(
                stringResource(R.string.login_other_way),
                SpanStyle(textDecoration = TextDecoration.Underline),
            ),
            color = TextSub, fontSize = 12.sp,
            modifier = Modifier
                .alpha(if (canSwitch) 1f else 0f)
                .clickable(enabled = canSwitch, onClick = onWebLogin)
                .padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun Requesting() = Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
) {
    PixelSpinner(size = 36.dp)
    Text(stringResource(R.string.login_requesting_code), color = TextSub, fontSize = 12.sp)
}

@Composable
private fun Waiting(code: DeviceCode, onOpenBrowser: (DeviceCode) -> Unit, onCopy: (String) -> Unit) {
    var copied by remember(code) { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.login_code_label), Modifier.weight(1f),
                TextMain, 13.sp, fontWeight = FontWeight.Bold,
            )
            PixelLabel(remainingTime(code), PixelIcon.Clock, iconSize = 14.dp, color = TextSub, fontSize = 12.sp)
        }

        CodeCells(code.userCode)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelButton(
                stringResource(if (copied) R.string.login_copied else R.string.copy_button),
                onClick = { onCopy(code.userCode); copied = true },
                modifier = Modifier.width(112.dp),
                role = PixelRole.Stone,
                icon = if (copied) PixelIcon.Check else PixelIcon.Copy,
                height = 48.dp,
            )
            PixelButton(
                stringResource(R.string.login_open_browser),
                onClick = { onOpenBrowser(code) },
                modifier = Modifier.weight(1f),
                icon = PixelIcon.Globe,
                height = 48.dp,
            )
        }

        Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            PixelSpinner(size = 16.dp)
            Text(stringResource(R.string.login_waiting), color = TextSub, fontSize = 12.sp)
        }
        Text(
            stringResource(R.string.login_other_device, code.typedAddress),
            color = TextSub, fontSize = 10.sp, textAlign = TextAlign.Center,
        )
    }
}

/** 코드를 한 글자씩 칸에 넣는다. 구분 기호를 넣으면 그것까지 따라 치게 된다. */
@Composable
private fun CodeCells(code: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = code.toList().joinToString(" ") },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        code.forEachIndexed { index, letter ->
            if (index == code.length / 2) Spacer(Modifier.width(3.dp))
            Box(Modifier.weight(1f).height(50.dp).pixelBox(PixelBox.Slot), Alignment.Center) {
                Text(letter.toString(), color = FlameLight, fontSize = 24.sp, fontWeight = FontWeight.Bold, fit = true)
            }
        }
    }
}

@Composable
private fun remainingTime(code: DeviceCode): String {
    val seconds by produceState(secondsLeft(code), code) {
        while (true) {
            delay(1000)
            value = secondsLeft(code)
        }
    }
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun secondsLeft(code: DeviceCode): Long =
    ((code.expiresAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0)

/** 승인 뒤의 단계. 어디서 멈췄는지 보여야 제보를 받을 수 있다. */
@Composable
private fun Steps(current: LoginStep) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LoginStep.entries.forEach { step ->
            Row(Modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(22.dp), Alignment.Center) {
                    when {
                        step < current -> PixelIconImage(PixelIcon.Check, 18.dp)
                        step == current -> PixelSpinner(size = 16.dp)
                        else -> Box(Modifier.size(8.dp).background(BgBorder))
                    }
                }
                Text(
                    stringResource(step.label()),
                    color = if (step <= current) TextMain else TextSub,
                    fontSize = 14.sp,
                    fontWeight = if (step == current) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun Done(user: UserSession) = Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    Box(Modifier.size(72.dp).pixelBox(PixelBox.Slot).padding(4.dp), Alignment.Center) {
        Text(user.username.take(1).uppercase(), color = FlameLight, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        AsyncImage(
            "https://mc-heads.net/avatar/${user.uuid}/128", null,
            Modifier.fillMaxSize(), filterQuality = FilterQuality.None,   // 스킨은 픽셀 아트
        )
    }
    Text(user.username, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold, shadow = true)
    PixelLabel(stringResource(R.string.login_done), PixelIcon.Check, color = Green, fontSize = 13.sp)
}

@Composable
private fun Failed(state: LoginState.Failed, onRetry: () -> Unit) = Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    PixelIconImage(PixelIcon.Warning, 36.dp)
    Text(
        stringResource(state.failure.message()),
        color = TextMain, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
    )
    // 네트워크·서버 문제만 원문을 보여준다. 나머지는 위 문구로 충분하다.
    if (!state.detail.isNullOrBlank() &&
        (state.failure == LoginFailure.SERVER || state.failure == LoginFailure.NETWORK)) {
        Text(state.detail, color = TextSub, fontSize = 10.sp, textAlign = TextAlign.Center)
    }
    PixelButton(stringResource(R.string.login_retry), onRetry, Modifier.fillMaxWidth(), height = 48.dp)
}

@StringRes
private fun LoginStep.label(): Int = when (this) {
    LoginStep.MICROSOFT -> R.string.login_step_microsoft
    LoginStep.XBOX -> R.string.login_step_xbox
    LoginStep.MINECRAFT -> R.string.login_step_minecraft
    LoginStep.PROFILE -> R.string.login_step_profile
}

@StringRes
private fun LoginFailure.message(): Int = when (this) {
    LoginFailure.DECLINED -> R.string.login_fail_declined
    LoginFailure.CODE_EXPIRED -> R.string.login_fail_expired
    LoginFailure.NETWORK -> R.string.login_fail_network
    LoginFailure.NO_XBOX_PROFILE -> R.string.login_fail_no_xbox
    LoginFailure.REGION_BLOCKED -> R.string.login_fail_region
    LoginFailure.ADULT_CHECK -> R.string.login_fail_adult
    LoginFailure.CHILD_ACCOUNT -> R.string.login_fail_child
    LoginFailure.NO_GAME -> R.string.login_fail_no_game
    LoginFailure.SERVER -> R.string.login_fail_server
}
