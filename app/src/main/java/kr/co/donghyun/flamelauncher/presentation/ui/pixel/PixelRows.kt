package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.data.renderer.Renderer
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Red
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

// 설정·목록 화면들이 같이 쓰는 줄 모양.

/** 제목이 붙은 판. */
@Composable
fun PixelSection(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier
        .fillMaxWidth()
        .pixelBox(PixelBox.Panel)
        .padding(if (isTablet()) 16.dp else if (isCompact()) 9.dp else 12.dp),
    Arrangement.spacedBy(10.dp),
) {
    PixelSectionTitle(title)
    if (note != null) Text(note, color = TextSub, fontSize = if (isTablet()) 12.sp else 10.sp)
    content()
}

@Composable
fun PixelSectionTitle(text: String, modifier: Modifier = Modifier) = Text(
    text, modifier, TextMain, if (isTablet()) 16.sp else 13.sp, FontWeight.Bold, shadow = true,
)

/** 아이콘 + 제목 + 설명 한 줄의 속. */
@Composable
fun PixelRowBody(
    icon: PixelIcon?,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = TextMain,
    subtitleLines: Int = 2,
    trailing: @Composable RowScope.() -> Unit = {},
) = Row(
    modifier
        .fillMaxWidth()
        .padding(horizontal = if (isCompact()) 10.dp else 12.dp, vertical = if (isCompact()) 9.dp else 11.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    if (icon != null) PixelIconImage(icon, if (isCompact()) 20.dp else 24.dp)
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Text(
            title, color = titleColor, fontSize = if (isTablet()) 14.sp else 12.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrEmpty()) Text(
            subtitle, color = TextSub, fontSize = if (isTablet()) 12.sp else 10.sp,
            maxLines = subtitleLines, overflow = TextOverflow.Ellipsis,
        )
    }
    trailing()
}

/** 여럿 중 하나를 고르는 줄. */
@Composable
fun PixelOption(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    icon: PixelIcon? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) = PixelRowBody(
    icon, title, subtitle,
    Modifier.pixelBox(PixelBox.row(selected)).selectable(selected, role = Role.RadioButton, onClick = onClick),
    subtitleLines = 3,
) {
    if (selected) PixelIconImage(PixelIcon.Check, 14.dp)
    trailing()
}

/** 누르면 무언가를 하는 줄. */
@Composable
fun PixelActionRow(
    icon: PixelIcon,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) = PixelRowBody(
    icon, title, subtitle,
    Modifier
        .alpha(if (enabled) 1f else 0.45f)
        .pixelBox(PixelBox.Slot)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    titleColor = if (danger) Red else TextMain,
    subtitleLines = 3,
) { PixelIconImage(PixelIcon.Forward, 12.dp) }

/** 켜고 끄는 줄. 줄 전체가 눌린다. */
@Composable
fun PixelToggleRow(
    icon: PixelIcon,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) = PixelRowBody(
    icon, title, subtitle,
    Modifier.alpha(if (enabled) 1f else 0.45f).pixelBox(PixelBox.Slot).pixelToggleable(checked, enabled, onChange),
) { PixelSwitch(checked) }

/** 렌더러마다의 그림. */
val Renderer.icon: PixelIcon
    get() = when (this) {
        Renderer.ZINK -> PixelIcon.Lava
        Renderer.GL4ES -> PixelIcon.Joystick
        Renderer.MOBILEGLUES -> PixelIcon.Ice
        Renderer.KRYPTON -> PixelIcon.Bolt
    }

/** 이름 · 값 + 슬라이더 + 설명. */
@Composable
fun PixelSliderRow(
    icon: PixelIcon,
    title: String,
    value: String,
    note: String? = null,
    slider: @Composable () -> Unit,
) = Column(
    Modifier.fillMaxWidth().pixelBox(PixelBox.Slot).padding(horizontal = 12.dp, vertical = 11.dp),
    Arrangement.spacedBy(8.dp),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        PixelIconImage(icon, if (isCompact()) 20.dp else 24.dp)
        Text(
            title, Modifier.weight(1f), TextMain, if (isTablet()) 14.sp else 12.sp, FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(value, color = Flame, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
    slider()
    if (note != null) Text(note, color = TextSub, fontSize = if (isTablet()) 12.sp else 10.sp)
}
