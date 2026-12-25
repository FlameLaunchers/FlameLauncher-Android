package kr.co.donghyun.flamelauncher.presentation.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.PixelIndication

// ⚠️ **다크 전용이다.** 라이트 스킴도, 다이내믹 컬러도 두지 않는다.
//
//    다이내믹 컬러를 켜면 안드로이드 12+ 에서 **사용자 배경화면 색이 우리 팔레트를 덮어쓴다.**
//    런처는 게임 화면(항상 어둡다) 옆에 붙어 있는 UI라 밝은 테마가 의미가 없고,
//    두 플랫폼의 화면이 같아 보여야 하므로 iOS 와 같이 다크 하나로 고정한다.
//
//    화면의 모양은 머티리얼이 아니라 `ui/pixel` 부품이 그린다. 여기 색은 머티리얼 부품이
//    남아 있는 곳(펼침 목록·선택 손잡이)에만 닿는다.
private val FlameDarkScheme = darkColorScheme(
    primary = Flame,
    onPrimary = BgDark,
    secondary = FlameLight,
    onSecondary = BgDark,
    tertiary = FlameAccent,
    onTertiary = BgDark,
    background = BgDark,
    onBackground = TextMain,
    surface = BgSurface,
    onSurface = TextMain,
    surfaceVariant = BgSurface,
    onSurfaceVariant = TextSub,
    outline = BgBorder,
    outlineVariant = BgBorder,
    error = Red,
    onError = BgDark,
)

@Composable
fun FlameLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FlameDarkScheme) {
        CompositionLocalProvider(
            LocalContentColor provides TextMain,
            LocalIndication provides PixelIndication,
            LocalTextSelectionColors provides TextSelectionColors(Flame, Flame.copy(alpha = 0.35f)),
            content = content,
        )
    }
}
