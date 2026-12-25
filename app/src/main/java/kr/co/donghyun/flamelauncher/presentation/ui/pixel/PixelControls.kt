package kr.co.donghyun.flamelauncher.presentation.ui.pixel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.FlameLight
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Green
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

// ── 누르는 표시 ─────────────────────────────────────────────────────────────

/** 머티리얼의 둥근 물결 대신, 누르는 동안 네모난 칸 전체가 밝아진다. */
object PixelIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun hashCode() = -1
    override fun equals(other: Any?) = other === this

    private class PressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private var presses = 0

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect {
                    when (it) {
                        is PressInteraction.Press -> presses++
                        is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                    }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (presses > 0) drawRect(Color.White.copy(alpha = 0.14f))
        }
    }
}

// ── 버튼 ────────────────────────────────────────────────────────────────────

enum class PixelRole { Primary, Stone, Danger }

@Composable
fun PixelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: PixelRole = PixelRole.Primary,
    height: Dp = 44.dp,
    inset: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val box = when {
        !enabled -> PixelBox.Disabled
        pressed -> PixelBox.StoneSelected
        role == PixelRole.Primary -> PixelBox.Grass
        role == PixelRole.Danger -> PixelBox.Danger
        else -> PixelBox.Stone
    }
    Row(
        modifier = modifier
            .height(height)
            .pixelBox(box)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = inset),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides when {
                !enabled -> TextSub.copy(alpha = 0.7f)
                pressed -> FlameLight
                else -> Color.White
            },
            LocalPixelShadow provides true,
        ) { content() }
    }
}

/** 글자(+아이콘) 버튼. 긴 문구는 잘리지 않고 작아진다. */
@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: PixelRole = PixelRole.Primary,
    icon: PixelIcon? = null,
    height: Dp = 44.dp,
    inset: Dp = 12.dp,
    fontSize: TextUnit = 13.sp,
) = PixelButton(onClick, modifier, enabled, role, height, inset) {
    if (icon != null) PixelIconImage(icon, 14.dp, alpha = if (enabled) 1f else 0.5f)
    Text(
        text, fontSize = fontSize, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis, fit = true,
    )
}

/** 아이콘 하나짜리 돌 버튼. */
@Composable
fun PixelIconButton(
    icon: PixelIcon,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    side: Dp = 36.dp,
    role: PixelRole = PixelRole.Stone,
    enabled: Boolean = true,
) = PixelButton(onClick, modifier.width(side), enabled, role, side, inset = 0.dp) {
    PixelIconImage(icon, side * 0.5f, contentDescription = contentDescription, alpha = if (enabled) 1f else 0.4f)
}

/** 여럿 중 하나를 고르는 칸(탭·칩). 고른 것은 푸른 돌. */
@Composable
fun PixelChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: PixelIcon? = null,
    height: Dp = 36.dp,
    inset: Dp = 12.dp,
    fontSize: TextUnit = 12.sp,
) = Row(
    modifier = modifier
        .height(height)
        .pixelBox(PixelBox.stone(selected))
        .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
        .padding(horizontal = inset),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) PixelIconImage(icon, 14.dp, shadow = true)
    Text(
        text, color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold,
        maxLines = 1, overflow = TextOverflow.Ellipsis, shadow = true, fit = true,
    )
}

// ── 조작부 ──────────────────────────────────────────────────────────────────

/** 네모난 켜기/끄기 그림. 누르는 처리는 줄 전체가 한다([pixelToggleable]). */
@Composable
fun PixelSwitch(checked: Boolean, modifier: Modifier = Modifier) = Canvas(modifier.size(50.dp, 26.dp)) {
    val knob = 24.dp.toPx()
    drawPixelBox(if (checked) PixelBox.Grass else PixelBox.Disabled)
    drawPixelBox(PixelBox.Stone, Offset(if (checked) size.width - knob else 0f, 0f), Size(knob, size.height))
}

fun Modifier.pixelToggleable(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit): Modifier =
    toggleable(checked, enabled, Role.Switch, onValueChange = onChange)

/** 네모 확인 칸 그림. */
@Composable
fun PixelCheckbox(checked: Boolean, modifier: Modifier = Modifier) =
    Box(modifier.size(24.dp).pixelBox(PixelBox.Slot), Alignment.Center) {
        if (checked) PixelIconImage(PixelIcon.Check, 14.dp)
    }

/** 돌 손잡이가 달린 슬라이더. 끌기·접근성은 머티리얼 것을 그대로 쓴다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PixelSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) = Slider(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.height(34.dp),
    valueRange = valueRange,
    steps = steps,
    onValueChangeFinished = onValueChangeFinished,
    thumb = { Box(Modifier.size(16.dp, 28.dp).pixelBox(PixelBox.Stone)) },
    track = { Box(Modifier.fillMaxWidth().height(20.dp).pixelBox(PixelBox.Slot)) },
)

/** 움푹 들어간 입력 칸. */
@Composable
fun PixelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    enabled: Boolean = true,
    fontSize: TextUnit = 13.sp,
    height: Dp = 40.dp,
    leading: PixelIcon? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    val density = LocalDensity.current
    val face = PixelFont.face(fontSize.value, false, with(density) { fontSize.toPx() } / fontSize.value)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(Flame),
        textStyle = with(density) {
            TextStyle(
                color = if (enabled) TextMain else TextSub,
                fontFamily = PixelFont.family(face),
                fontSize = face.px.toFloat().toSp(),
                lineHeight = (face.px * 1.4f).toSp(),
            )
        },
        decorationBox = { field ->
            Row(
                Modifier
                    .then(if (singleLine) Modifier.height(height) else Modifier)
                    .pixelBox(PixelBox.Slot)
                    .padding(horizontal = 12.dp, vertical = if (singleLine) 0.dp else 10.dp),
                Arrangement.spacedBy(8.dp),
                if (singleLine) Alignment.CenterVertically else Alignment.Top,
            ) {
                if (leading != null) PixelIconImage(leading, 14.dp)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = TextSub.copy(alpha = 0.7f), fontSize = fontSize,
                            maxLines = if (singleLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
                    }
                    field()
                }
                trailing?.invoke()
            }
        },
    )
}

/** 펼침 목록. */
@Composable
fun PixelDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
    modifier = modifier.pixelPanel().padding(horizontal = 6.dp),
    shape = RectangleShape,
    containerColor = Color.Transparent,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    content = content,
)

@Composable
fun PixelDropdownItem(
    text: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    icon: PixelIcon? = null,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 12.sp,
) = Row(
    Modifier
        .widthIn(min = 140.dp)
        .fillMaxWidth()
        .height(40.dp)
        .then(if (selected) Modifier.pixelBox(PixelBox.RowSelected) else Modifier)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 12.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically,
) {
    if (icon != null) PixelIconImage(icon, 14.dp)
    Text(text, color = color, fontSize = fontSize, fontWeight = if (selected) FontWeight.Bold else null, maxLines = 1)
}

// ── 진행 표시 ───────────────────────────────────────────────────────────────

private val spinnerRing = listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2, 1 to 2, 0 to 2, 0 to 1)

/** 도는 네모 여덟 칸. */
@Composable
fun PixelSpinner(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    var head by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(110)
            head = (head + 1) % spinnerRing.size
        }
    }
    Canvas(modifier.size(size)) {
        val cell = this.size.width / 3
        spinnerRing.forEachIndexed { index, (x, y) ->
            val age = (head - index + spinnerRing.size) % spinnerRing.size
            drawRect(
                color = if (age == 0) Color.White else Green.copy(alpha = maxOf(0.15f, 1 - age * 0.16f)),
                topLeft = Offset(x * cell + cell * 0.1f, y * cell + cell * 0.1f),
                size = Size(cell * 0.8f, cell * 0.8f),
            )
        }
    }
}

/** 경험치 막대처럼 칸이 나뉜 진행 막대. */
@Composable
fun PixelProgressBar(fraction: Float, modifier: Modifier = Modifier) = Canvas(modifier.fillMaxWidth().height(8.dp)) {
    val u = Math.round(density).coerceAtLeast(1).toFloat()
    val inner = Size(size.width - 2 * u, size.height - 2 * u)
    val filled = inner.width * fraction.coerceIn(0f, 1f)
    drawRect(Color.Black)
    drawRect(Color(0xFF2E3A24), Offset(u, u), inner)
    drawRect(Color(0xFF6BC23D), Offset(u, u), Size(filled, inner.height))
    drawRect(Color(0xFFB6F08A), Offset(u, u), Size(filled, 2 * u))
    for (index in 1 until 18) {
        val x = Math.round(u + inner.width * index / 18).toFloat()
        drawRect(Color.Black.copy(alpha = 0.55f), Offset(x, u), Size(u, inner.height))
    }
}

/** 작은 이름표(정식·추천 등). */
@Composable
fun PixelTag(text: String, color: Color, modifier: Modifier = Modifier) = Text(
    text,
    modifier
        .drawBehind {
            val u = Math.round(density).coerceAtLeast(1).toFloat()
            drawRect(color.copy(alpha = 0.18f))
            val line = color.copy(alpha = 0.55f)
            drawRect(line, size = Size(size.width, u))
            drawRect(line, Offset(0f, size.height - u), Size(size.width, u))
            drawRect(line, Offset(0f, u), Size(u, size.height - 2 * u))
            drawRect(line, Offset(size.width - u, u), Size(u, size.height - 2 * u))
        }
        .padding(horizontal = 5.dp, vertical = 2.dp),
    color = color, fontSize = 10.sp, maxLines = 1, softWrap = false,
)
