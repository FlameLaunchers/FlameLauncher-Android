package kr.co.donghyun.flamelauncher.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/**
 * 기기 비호환으로 자동 비활성화된 모드를 알리는 오버레이.
 *
 * 게임의 첫 프레임이 렌더된 뒤(= 게임이 정상 진입한 직후) 한 번 표시된다.
 * 실행 전 [MinecraftActivity.disableUnsupportedMods] 가 데스크탑 전용(arm64 미지원
 * 네이티브 포함) 모드를 `.jar.pingdisabled` 로 비활성화하면서 그 목록을 수집하고,
 * 여기로 전달한다.
 *
 * @param disabled  비활성화된 모드 표시명 목록(파일명 기반). 비어 있으면 호출되지 않는다.
 * @param onClose   닫기(이후 다시 표시되지 않음)
 */
@Composable
fun DisabledModsOverlay(
    disabled: List<DisabledModInfo>,
    onClose: () -> Unit,
) = PixelDialog(
    title = stringResource(R.string.disabled_mods_label),
    onDismiss = onClose,
    icon = PixelIcon.Warning,
    maxWidth = 560.dp,
    buttons = { PixelButton(stringResource(R.string.confirm_button), onClose, Modifier.weight(1f)) },
) {
    Text(
        // 문자열 리소스는 끝의 공백이 잘린다 — 이어 붙일 때 띄어 준다.
        listOf(
            stringResource(R.string.auto_disabled_incompatible_mods, disabled.size),
            stringResource(R.string.desktop_only_native_not_android_note),
            stringResource(R.string.game_runs_excluding_these_mods),
        ).joinToString(" "),
        color = TextMain, fontSize = 12.sp, lineHeight = 18.sp,
    )
    Column(
        Modifier.fillMaxWidth().pixelBox(PixelBox.Slot).padding(12.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        disabled.forEach { mod ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(mod.displayName, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(mod.reason, color = TextSub, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Text(
        stringResource(R.string.disabled_mods_not_deleted_note) + " " + stringResource(R.string.revert_via_file_manager_hint),
        color = TextSub, fontSize = 10.sp,
    )
}

/**
 * 비활성화된 모드 한 개의 표시 정보.
 * @param displayName  사용자에게 보여줄 이름(원본 .jar 파일명)
 * @param reason       비활성화 사유(짧은 설명)
 */
data class DisabledModInfo(
    val displayName: String,
    val reason: String,
)
