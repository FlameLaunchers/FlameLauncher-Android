/*
 * Minimal Terracotta LAN-over-internet UI for FlameLauncher.
 *
 * This is original UI written for the minimal port; it drives TerracottaController.
 * Backend (Terracotta/EasyTier) is ported from ZalithLauncher2 (GPL-3.0) — see NOTICE.
 *
 * 흐름:
 *  - 대기(Waiting): "룸 만들기"(호스트) / "코드로 참여"(게스트) 선택
 *  - 호스트 진행: HostScanning → HostStarting → HostOK(룸 코드 표시·복사)
 *  - 게스트 진행: GuestConnecting → GuestStarting → GuestOK(접속 완료)
 *  - 예외: Exception(메시지 표시 + 대기 복귀)
 */
package kr.co.donghyun.flamelauncher.presentation.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Green
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Red
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.terracota.TerracottaController
import kr.co.donghyun.flamelauncher.presentation.util.terracota.TerracottaState

/**
 * Terracotta 최소 다이얼로그.
 *
 * @param controller 이미 start() 된 컨트롤러
 * @param userName   플레이어 이름(없으면 null → 익명)
 */
@Composable
fun TerracottaDialog(
    controller: TerracottaController,
    userName: String?,
    onClose: () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    PixelDialog(
        title = context.getString(R.string.online_lan_multiplayer),
        onDismiss = onClose,
        icon = PixelIcon.Globe,
        maxWidth = 520.dp,
        buttons = {
            PixelButton(stringResource(R.string.close_button), onClose, Modifier.weight(1f), role = PixelRole.Stone)
        },
    ) {
        when (val s = state) {
            null, is TerracottaState.Waiting -> WaitingContent(controller, userName)
            is TerracottaState.HostScanning,
            is TerracottaState.HostStarting -> ProgressContent(stringResource(R.string.creating_room), stringResource(R.string.preparing_code_for_friend))
            is TerracottaState.HostOK -> HostOkContent(s, controller)
            is TerracottaState.GuestConnecting,
            is TerracottaState.GuestStarting -> ProgressContent(stringResource(R.string.connecting_ellipsis), stringResource(R.string.connecting_to_host_world))
            is TerracottaState.GuestOK -> GuestOkContent(controller)
            is TerracottaState.Exception -> ExceptionContent(s, controller)
            else -> ProgressContent(stringResource(R.string.processing_ellipsis), null)
        }
    }
}

@Composable
private fun WaitingContent(controller: TerracottaController, userName: String?) {
    val context = LocalContext.current
    var showJoin by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf(false) }
    // 상태 폴링(50ms 간격)이 반영되기 전에 연타하면 방/참여 요청이 중복 전송될 수 있어
    // 한 번 누르면 이 화면이 떠 있는 동안은 다시 누르지 못하게 막는다.
    var actionRequested by remember { mutableStateOf(false) }

    Text(stringResource(R.string.lan_intro_explainer), color = TextSub, fontSize = 12.sp)

    // 호스트
    PixelActionRow(
        icon = PixelIcon.Signal,
        title = stringResource(R.string.create_room_host),
        subtitle = stringResource(R.string.share_my_lan_world),
        enabled = !actionRequested,
    ) {
        if (!actionRequested) {
            actionRequested = true
            controller.hostRoom(userName)
        }
    }

    // 게스트
    PixelActionRow(
        icon = PixelIcon.Key,
        title = stringResource(R.string.join_with_code_guest),
        subtitle = stringResource(R.string.join_with_friends_room_code),
        enabled = !actionRequested,
    ) { showJoin = !showJoin }

    if (showJoin) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PixelTextField(
                value = code,
                onValueChange = { code = it; codeError = false },
                modifier = Modifier.weight(1f),
                placeholder = stringResource(R.string.room_code_label),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
            PixelButton(
                text = stringResource(R.string.join_button),
                onClick = {
                    val trimmed = code.trim()
                    if (trimmed.isEmpty() || !controller.isValidRoomCode(trimmed)) {
                        codeError = true
                    } else {
                        actionRequested = true
                        val ok = controller.joinRoom(trimmed, userName)
                        if (!ok) {
                            actionRequested = false
                            codeError = true
                            Toast.makeText(context, context.getString(R.string.join_failed_check_code), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !actionRequested,
            )
        }
        if (codeError) Text(stringResource(R.string.invalid_room_code), color = Red, fontSize = 11.sp)
    }
}

@Composable
private fun HostOkContent(state: TerracottaState.HostOK, controller: TerracottaController) {
    val context = LocalContext.current
    val code = state.code ?: stringResource(R.string.no_code_placeholder)
    val copy = { copyToClipboard(context, "Terracotta room code", code) }

    StatusLine(PixelIcon.Check, stringResource(R.string.room_opened), Green)
    Text(stringResource(R.string.send_code_to_friend), color = TextSub, fontSize = 12.sp)
    Box(
        Modifier
            .fillMaxWidth()
            .pixelBox(PixelBox.Slot)
            .clickable(role = Role.Button, onClick = copy)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        Alignment.Center,
    ) {
        Text(code, color = Flame, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, shadow = true, fit = true)
    }
    Text(stringResource(R.string.tap_code_to_copy), color = TextSub, fontSize = 10.sp)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        PixelButton(stringResource(R.string.close_room), { controller.reset() }, Modifier.weight(1f), role = PixelRole.Stone)
        PixelButton(stringResource(R.string.copy_code), copy, Modifier.weight(1f), icon = PixelIcon.Copy)
    }
}

@Composable
private fun GuestOkContent(controller: TerracottaController) {
    StatusLine(PixelIcon.Check, stringResource(R.string.connected_done), Green)
    Text(stringResource(R.string.lan_world_shows_in_multiplayer), color = TextSub, fontSize = 12.sp)
    PixelButton(stringResource(R.string.disconnect_button), { controller.reset() }, Modifier.fillMaxWidth(), role = PixelRole.Stone)
}

@Composable
private fun ProgressContent(title: String, subtitle: String?) = Row(
    Modifier.padding(vertical = 8.dp),
    Arrangement.spacedBy(14.dp),
    Alignment.CenterVertically,
) {
    PixelSpinner(size = 36.dp)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, color = TextSub, fontSize = 11.sp)
    }
}

@Composable
private fun ExceptionContent(state: TerracottaState.Exception, controller: TerracottaController) {
    val context = LocalContext.current
    val msg = runCatching { context.getString(state.getEnumType().textRes) }
        .getOrElse { context.getString(R.string.unknown_error) }

    StatusLine(PixelIcon.Warning, stringResource(R.string.error_occurred), Red)
    Text(msg, color = TextSub, fontSize = 12.sp)
    PixelButton(stringResource(R.string.retry_button), { controller.reset() }, Modifier.fillMaxWidth())
}

@Composable
private fun StatusLine(icon: PixelIcon, text: String, color: Color) =
    PixelLabel(text, icon, iconSize = 18.dp, color = color, fontWeight = FontWeight.Bold)

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, context.getString(R.string.copied_done), Toast.LENGTH_SHORT).show()
}