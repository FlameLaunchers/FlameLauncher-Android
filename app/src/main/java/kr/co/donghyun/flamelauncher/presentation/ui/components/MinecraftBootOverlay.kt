package kr.co.donghyun.flamelauncher.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.PixelSpinner
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.Text
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.pixelPanel
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact

/**
 * 마인크래프트 부팅 중 게임 surface 위에 떠 있는 안내 판. 첫 프레임이 렌더링되면 사라진다.
 *
 * ⚠️ iOS 와 달리 **화면 전체를 덮지 않는다.** 첫 프레임 신호가 오지 않는 렌더러에서는 시간이 다 돼야
 *    (몇 분) 닫히는데, 전체를 덮으면 그동안 이미 돌고 있는 게임이 안 보인다.
 *
 * @param modCount mods 폴더의 .jar 개수. 0 이면 바닐라로 간주하고 지연 문구를 숨긴다.
 * @param maxDelayMinutes 모드팩일 때 안내할 "최대 약 N분" 값.
 */
@Composable
fun MinecraftBootOverlay(modCount: Int, maxDelayMinutes: Int) {
    val compact = isCompact()
    Box(Modifier.fillMaxSize().padding(20.dp), Alignment.Center) {
        Row(
            Modifier
                .widthIn(max = 420.dp)
                .pixelPanel()
                .padding(horizontal = if (compact) 14.dp else 24.dp, vertical = if (compact) 14.dp else 22.dp),
            Arrangement.spacedBy(if (compact) 10.dp else 18.dp),
            Alignment.CenterVertically,
        ) {
            PixelSpinner(size = 36.dp)
            Column(Modifier.weight(1f, fill = false), Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.booting_minecraft), color = TextMain,
                    fontSize = if (compact) 12.sp else 16.sp, fontWeight = FontWeight.Bold, shadow = true,
                )
                Text(
                    if (modCount > 0) stringResource(R.string.loading_mod_count, modCount) +
                            stringResource(R.string.first_launch_delay_hint, maxDelayMinutes)
                    else stringResource(R.string.please_wait),
                    color = TextSub, fontSize = if (compact) 10.sp else 12.sp,
                )
            }
        }
    }
}
