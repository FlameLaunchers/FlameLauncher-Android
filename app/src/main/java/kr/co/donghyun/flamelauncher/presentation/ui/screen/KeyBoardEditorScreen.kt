package kr.co.donghyun.flamelauncher.presentation.ui.screen

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.key.KeyButton
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet
import java.util.UUID

// ────────────────────────────────────────────────────────────────────────
// 공통 스케일 상수 (GameControllerView 와 반드시 동일하게 유지)
// ────────────────────────────────────────────────────────────────────────
private const val BASE_BUTTON_UNIT = 52f
private const val TARGET_DP_PHONE = 48f
private const val TARGET_DP_TABLET = 76f
// Galaxy Z Flip 커버 화면 등 아주 좁은 화면용 (GameControllerView 와 동일 값 유지)
private const val TARGET_DP_COMPACT = 40f

// 파워포인트 스타일 정렬 가이드 — 다른 버튼과 x 또는 y 좌표가 이 값(캔버스 비율) 이내로
// 가까워지면 그 좌표에 스냅 + 가이드 라인 표시 + 햅틱.
private const val ALIGNMENT_SNAP_THRESHOLD = 0.012f

// 리사이즈 가능한 버튼 크기 범위 ("unit" 단위, BASE_BUTTON_UNIT 과 같은 스케일)
private const val MIN_BUTTON_SIZE = 28f
private const val MAX_BUTTON_SIZE = 96f

/** 드래그 중 표시할 정렬 가이드 라인 — 캔버스 비율(0~1) 좌표 기준. null 이면 해당 축 가이드 없음. */
data class AlignmentGuides(val x: Float? = null, val y: Float? = null)

private fun calcBaseScale(tablet: Boolean, compact: Boolean, density: Float): Float {
    val targetDp = when {
        tablet  -> TARGET_DP_TABLET
        compact -> TARGET_DP_COMPACT
        else    -> TARGET_DP_PHONE
    }
    return (targetDp * density) / BASE_BUTTON_UNIT
}

// ────────────────────────────────────────────────────────────────────────
// 폰/가로화면용 게임패드 프리셋 (GLFW 코드 → (x, y) 비율)
// 마인크래프트 컨트롤러 표준 배치를 재현
// ────────────────────────────────────────────────────────────────────────
private val PHONE_LAYOUT_PRESETS: Map<Int, Pair<Float, Float>> = mapOf(
    // 이동 WASD (좌측 하단, 십자형)
    87  to (0.14f to 0.7f),  // W
    65  to (0.06f to 0.88f),  // A
    83  to (0.14f to 0.88f),  // S
    68  to (0.22f to 0.88f),  // D

    // 기능키 (좌측 상단)
    256 to (0.06f to 0.10f),  // ESC
    -6  to (0.14f to 0.10f),  // 키보드 토글
    292 to (0.22f to 0.10f),  // F3
    294 to (0.30f to 0.10f),  // F5

    // 채팅/커맨드/드롭 (좌측 중단)
    84  to (0.06f to 0.28f),  // T
    47  to (0.14f to 0.28f),  // /
    81  to (0.22f to 0.28f),  // Q

    // 우측 인벤토리 / 슬롯
    69  to (0.92f to 0.7f),  // E (인벤토리)
    -7 to (0.84f to 0.7f),

    // 점프/슬쩍/달리기 (우측 하단)
    340 to (0.76f to 0.88f),  // shift = sneak
    341 to (0.84f to 0.88f),  // ctrl  = sprint
    32  to (0.92f to 0.88f),  // space = jump
)

/** 저장 데이터의 width/height 가 0 이하이거나 비정상인 경우에만 표준값으로 보정 (예전 빌드 호환).
 *  ⚠️ 예전엔 "표준값과 다르면 무조건 표준값으로" 였는데, 이러면 사용자가 리사이즈해서
 *  커스텀 크기로 저장한 버튼도 편집기를 열 때마다 원래 크기로 되돌아가는 버그가 있었다. */
private fun normalizeButtons(buttons: List<KeyButton>): List<KeyButton> =
    buttons.map {
        val validWidth = if (it.width > 0f && !it.width.isNaN()) it.width else BASE_BUTTON_UNIT
        val validHeight = if (it.height > 0f && !it.height.isNaN()) it.height else BASE_BUTTON_UNIT
        if (validWidth == it.width && validHeight == it.height) it
        else it.copy(width = validWidth, height = validHeight)
    }

/** AABB 충돌 검사 — 임의의 두 버튼이 겹치면 true */
private fun hasOverlap(
    buttons: List<KeyButton>,
    canvasSize: IntSize,
    tablet: Boolean,
    compact: Boolean,
    density: Float
): Boolean {
    if (buttons.size < 2 || canvasSize.width == 0 || canvasSize.height == 0) return false

    val baseScale = calcBaseScale(tablet, compact, density)
    val w = canvasSize.width.toFloat()
    val h = canvasSize.height.toFloat()

    // ⚠️ 버튼마다 크기가 다를 수 있어서(리사이즈 지원) 균일한 half 대신
    //   각 버튼 자신의 width/height 로 충돌 판정해야 정확하다.
    val rects = Array(buttons.size) { i ->
        val halfW = (buttons[i].width * baseScale) / 2f
        val halfH = (buttons[i].height * baseScale) / 2f
        val cx = buttons[i].x * w
        val cy = buttons[i].y * h
        floatArrayOf(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
    }

    for (i in rects.indices) {
        for (j in i + 1 until rects.size) {
            val a = rects[i]; val b = rects[j]
            if (a[0] < b[2] && a[2] > b[0] && a[1] < b[3] && a[3] > b[1]) return true
        }
    }
    return false
}

/**
 * GLFW 코드별 프리셋 좌표로 매핑하여 정리한다.
 * 프리셋에 없는 커스텀 키들은 상단 중앙에 가로로 배치.
 */
private fun applyPresetLayout(
    buttons: List<KeyButton>,
    canvasSize: IntSize,
    tablet: Boolean,
    compact: Boolean,
    density: Float
): List<KeyButton> {
    if (buttons.isEmpty()) return buttons

    val recognized = mutableListOf<KeyButton>()
    val unrecognized = mutableListOf<KeyButton>()

    buttons.forEach { btn ->
        val preset = PHONE_LAYOUT_PRESETS[btn.glfwCode]
        if (preset != null) {
            recognized.add(btn.copy(
                x = preset.first,
                y = preset.second,
                width = BASE_BUTTON_UNIT,
                height = BASE_BUTTON_UNIT
            ))
        } else {
            unrecognized.add(btn)
        }
    }

    if (unrecognized.isEmpty() || canvasSize.width == 0) {
        return recognized
    }

    // 미인식 키는 상단 중앙(y=0.10)에 가로 한 줄로 배치
    val baseScale = calcBaseScale(tablet, compact, density)
    val buttonPx = BASE_BUTTON_UNIT * baseScale
    val gap = buttonPx * 0.3f
    val canvasW = canvasSize.width.toFloat()
    val totalW = unrecognized.size * buttonPx + (unrecognized.size - 1) * gap
    val startX = (canvasW - totalW) / 2f

    val extras = unrecognized.mapIndexed { i, btn ->
        val cx = startX + i * (buttonPx + gap) + buttonPx / 2f
        btn.copy(
            x = (cx / canvasW).coerceIn(0.05f, 0.95f),
            y = 0.42f,                                     // 미인식 키는 중앙쪽에
            width = BASE_BUTTON_UNIT,
            height = BASE_BUTTON_UNIT
        )
    }

    return recognized + extras
}

object GlfwKeysAll {
    data class KeyInfo(val label: String, val glfwCode: Int)

    val ALL_KEYS = listOf(
        KeyInfo("A", 65), KeyInfo("B", 66), KeyInfo("C", 67), KeyInfo("D", 68),
        KeyInfo("E", 69), KeyInfo("F", 70), KeyInfo("G", 71), KeyInfo("H", 72),
        KeyInfo("I", 73), KeyInfo("J", 74), KeyInfo("K", 75), KeyInfo("L", 76),
        KeyInfo("M", 77), KeyInfo("N", 78), KeyInfo("O", 79), KeyInfo("P", 80),
        KeyInfo("Q", 81), KeyInfo("R", 82), KeyInfo("S", 83), KeyInfo("T", 84),
        KeyInfo("U", 85), KeyInfo("V", 86), KeyInfo("W", 87), KeyInfo("X", 88),
        KeyInfo("Y", 89), KeyInfo("Z", 90),
        KeyInfo("0", 48), KeyInfo("1", 49), KeyInfo("2", 50), KeyInfo("3", 51),
        KeyInfo("4", 52), KeyInfo("5", 53), KeyInfo("6", 54), KeyInfo("7", 55),
        KeyInfo("8", 56), KeyInfo("9", 57),
        KeyInfo("ESC", 256), KeyInfo("↵", 257), KeyInfo("Tab", 258), KeyInfo("Space", 32),
        KeyInfo("BS", 259), KeyInfo("Del", 261), KeyInfo("Ins", 260),
        KeyInfo("↑", 265), KeyInfo("↓", 264), KeyInfo("←", 263), KeyInfo("→", 262),
        KeyInfo("⇧L", 340), KeyInfo("⌃L", 341), KeyInfo("AltL", 342),
        KeyInfo("F1", 290), KeyInfo("F2", 291), KeyInfo("F3", 292), KeyInfo("F4", 293),
        KeyInfo("F5", 294), KeyInfo("F6", 295), KeyInfo("F7", 296), KeyInfo("F8", 297),
        KeyInfo("F9", 298), KeyInfo("F10", 299), KeyInfo("F11", 300), KeyInfo("F12", 301)
    )
}

/** 글로 부를 이름. 예전 이모지 이름표 대신 키 목록의 이름을 쓴다. */
private val KeyButton.displayName: String
    get() = keyName ?: GlfwKeysAll.ALL_KEYS.firstOrNull { it.glfwCode == glfwCode }?.label ?: label

@Composable
fun KeyboardLayoutEditorScreen(
    onBack: () -> Unit,
    initialButtons: List<KeyButton>,
    onSave: (List<KeyButton>) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var buttons by remember { mutableStateOf(normalizeButtons(initialButtons)) }
    var selectedButtonId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var guides by remember { mutableStateOf(AlignmentGuides()) }
    val tablet = isTablet()
    val compact = isCompact()

    // 캔버스 측정 후 겹침 감지 → 프리셋 레이아웃으로 자동 정리
    LaunchedEffect(canvasSize.width, canvasSize.height) {
        if (canvasSize.width > 0 && canvasSize.height > 0 &&
            hasOverlap(buttons, canvasSize, tablet, compact, density.density)
        ) {
            buttons = applyPresetLayout(buttons, canvasSize, tablet, compact, density.density)
        }
    }

    PixelScreen(
        title = stringResource(R.string.edit_virtual_keypad),
        onBack = onBack,
        trailing = {
            PixelButton(stringResource(R.string.add_key_button), { showAddDialog = true }, role = PixelRole.Stone, height = 36.dp)
            PixelButton(stringResource(R.string.apply_button), { onSave(buttons); onBack() }, height = 36.dp)
        },
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.25f))
                .pointerInput(Unit) { detectTapGestures { selectedButtonId = null } }
                .onGloballyPositioned { canvasSize = it.size }
        ) {
            Text(
                stringResource(R.string.drag_to_place_hint), Modifier.align(Alignment.Center),
                color = TextSub.copy(alpha = 0.6f), fontSize = 11.sp,
            )

            buttons.forEach { btn ->
                // 지웠을 때 뒤 버튼이 앞 버튼의 제스처를 물려받지 않게 한다.
                key(btn.id) {
                    DraggableKeyButton(
                        button = btn,
                        otherButtons = buttons.filter { it.id != btn.id },
                        canvasSize = canvasSize,
                        isSelected = selectedButtonId == btn.id,
                        onSelect = { selectedButtonId = btn.id },
                        onMove = { nx, ny ->
                            buttons = buttons.map {
                                if (it.id == btn.id) it.copy(x = nx, y = ny) else it
                            }
                        },
                        onDragEnd = { guides = AlignmentGuides() },
                        onGuidesChanged = { guides = it },
                        haptic = haptic,
                    )
                }
            }

            // 파워포인트 스타일 정렬 가이드 라인 — 버튼들 위에 그려져야 하니 forEach 뒤에 위치.
            if (guides.x != null || guides.y != null) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    guides.x?.let { drawLine(Flame, Offset(it * size.width, 0f), Offset(it * size.width, size.height), 2f) }
                    guides.y?.let { drawLine(Flame, Offset(0f, it * size.height), Offset(size.width, it * size.height), 2f) }
                }
            }

            // 버튼에 붙이지 않고 **반대쪽 위**에 띄운다 — 옆 버튼에 가리거나, 아래쪽 버튼에서
            // 화면 밖으로 밀려나 누를 수 없는 일이 없다.
            buttons.find { it.id == selectedButtonId }?.let { selected ->
                SelectedButtonPanel(
                    button = selected,
                    onResize = { newSize ->
                        buttons = buttons.map {
                            if (it.id == selected.id) it.copy(width = newSize, height = newSize) else it
                        }
                    },
                    onDelete = {
                        buttons = buttons.filter { it.id != selected.id }
                        selectedButtonId = null
                    },
                    modifier = Modifier
                        .align(if (selected.x < 0.5f) Alignment.TopEnd else Alignment.TopStart)
                        .padding(12.dp),
                )
            }
        }
    }

    if (showAddDialog) {
        AddKeyDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { keyInfo ->
                buttons = buttons + KeyButton(
                    id = UUID.randomUUID().toString(),
                    label = keyInfo.label,
                    glfwCode = keyInfo.glfwCode,
                    x = 0.5f,
                    y = 0.5f,
                    width = BASE_BUTTON_UNIT,
                    height = BASE_BUTTON_UNIT,
                    isAccent = keyInfo.glfwCode == 32
                )
                showAddDialog = false
            },
        )
    }
}

@Composable
fun DraggableKeyButton(
    button: KeyButton,
    otherButtons: List<KeyButton>,
    canvasSize: IntSize,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onGuidesChanged: (AlignmentGuides) -> Unit,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val painter = remember(context) { PixelKeyPainter(context) }
    val tablet = isTablet()
    val compact = isCompact()
    val viewWidth = canvasSize.width.toFloat()
    val viewHeight = canvasSize.height.toFloat()

    val baseScale = calcBaseScale(tablet, compact, density.density)

    // ⚠️ pointerInput 코루틴은 button.id 가 같으면 재시작되지 않는데, 그 안에서
    //   otherButtons/button/각종 콜백을 "그때 그 시점" 값으로 캡처해버리면(stale
    //   closure), 재조합 때마다 이 값들이 바뀌어도 제스처 코드는 예전 값을 계속
    //   참조하게 된다 — 이게 "드래그하면 이전 위치로 되돌아간다"는 버그의 진짜
    //   원인이었다(정렬 스냅 판정에 오래된 otherButtons 좌표가 쓰이거나, 콜백이
    //   갱신되기 전의 상태를 참조). rememberUpdatedState 로 감싸서 제스처 코드가
    //   항상 "최신" 값을 보게 만든다.
    val currentButton by rememberUpdatedState(button)
    val currentOtherButtons by rememberUpdatedState(otherButtons)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnGuidesChanged by rememberUpdatedState(onGuidesChanged)

    var placed by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    fun inRoot(local: Offset): Offset = placed?.takeIf { it.isAttached }?.localToRoot(local) ?: local

    // ⚠️ 버튼마다 크기가 다를 수 있어서(리사이즈 지원) 전역 BASE_BUTTON_UNIT 이 아니라
    //   이 버튼 자신의 width/height 를 써야 한다.
    val drawWidthPx = button.width * baseScale
    val drawHeightPx = button.height * baseScale
    val btnWidthDp = with(density) { drawWidthPx.toDp() }
    val btnHeightDp = with(density) { drawHeightPx.toDp() }

    // Z Flip 커버 화면처럼 좁은 캔버스에서 버튼이 편집 영역 밖으로 밀려나지 않도록 clamp.
    val rawLeftPx = button.x * viewWidth - (drawWidthPx / 2f)
    val rawTopPx = button.y * viewHeight - (drawHeightPx / 2f)
    val clampedLeftPx = if (viewWidth > 0f) rawLeftPx.coerceIn(0f, (viewWidth - drawWidthPx).coerceAtLeast(0f)) else rawLeftPx
    val clampedTopPx = if (viewHeight > 0f) rawTopPx.coerceIn(0f, (viewHeight - drawHeightPx).coerceAtLeast(0f)) else rawTopPx

    Box(
        modifier = Modifier
            .offset(
                x = with(density) { clampedLeftPx.toDp() },
                y = with(density) { clampedTopPx.toDp() }
            )
            .size(width = btnWidthDp, height = btnHeightDp)
            .zIndex(if (isSelected) 10f else 0f)   // 촘촘히 놓여도 고른 버튼이 가리지 않게
            .drawBehind {
                drawIntoCanvas { painter.key(it.nativeCanvas, button, RectF(0f, 0f, size.width, size.height)) }
            }
            .then(if (isSelected) Modifier.border(2.dp, Flame) else Modifier)
            .semantics { contentDescription = button.displayName }
            .onPlaced { placed = it }
            .pointerInput(button.id, viewWidth, viewHeight) {
                // ⚠️ 이 블록 자체는 button.id/viewWidth/viewHeight 가 바뀔 때만 재시작되므로,
                //   그 밖의 값(otherButtons, 콜백들)은 위에서 만든 rememberUpdatedState 를
                //   통해서만 참조해야 항상 최신값을 본다.
                var wasAlignedX = false
                var wasAlignedY = false
                var hapticFiredThisGesture = false   // 한 번의 드래그(터치~뗌) 동안 햅틱 최대 1회.

                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    currentOnSelect()
                    wasAlignedX = false
                    wasAlignedY = false
                    hapticFiredThisGesture = false
                    // ⚠️ 버튼이 움직이면 포인터의 지역 좌표도 같이 움직인다. 지역 좌표끼리 빼면
                    //   버튼이 손가락의 절반만 따라오므로, 처음 누른 자리에서 얼마나 갔는지를
                    //   화면 좌표로 잰다. 스냅된 값에 이어 더하지 않아 가이드에 들러붙지도 않는다.
                    val startX = currentButton.x
                    val startY = currentButton.y
                    val startFinger = inRoot(down.position)
                    var lastFinger = startFinger
                    while (true) {
                        val event = awaitPointerEvent()
                        val dragEvent = event.changes.firstOrNull { it.pressed }
                        if (dragEvent == null) {
                            currentOnDragEnd()
                            break
                        }
                        val finger = inRoot(dragEvent.position)
                        if (finger != lastFinger) {
                            var nx = (startX + (finger.x - startFinger.x) / viewWidth).coerceIn(0.05f, 0.95f)
                            var ny = (startY + (finger.y - startFinger.y) / viewHeight).coerceIn(0.05f, 0.95f)

                            // 다른 버튼들과 x/y 가 가까우면 스냅 + 가이드 표시(항상 최신 otherButtons 기준).
                            val alignedOtherX = currentOtherButtons.firstOrNull { kotlin.math.abs(it.x - nx) < ALIGNMENT_SNAP_THRESHOLD }
                            val alignedOtherY = currentOtherButtons.firstOrNull { kotlin.math.abs(it.y - ny) < ALIGNMENT_SNAP_THRESHOLD }
                            if (alignedOtherX != null) nx = alignedOtherX.x
                            if (alignedOtherY != null) ny = alignedOtherY.y

                            currentOnGuidesChanged(AlignmentGuides(x = alignedOtherX?.x, y = alignedOtherY?.y))

                            val isAlignedXNow = alignedOtherX != null
                            val isAlignedYNow = alignedOtherY != null
                            val enteredAlignment = (isAlignedXNow && !wasAlignedX) || (isAlignedYNow && !wasAlignedY)
                            if (enteredAlignment && !hapticFiredThisGesture) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                hapticFiredThisGesture = true
                            }
                            wasAlignedX = isAlignedXNow
                            wasAlignedY = isAlignedYNow

                            currentOnMove(nx, ny)
                            dragEvent.consume()
                        }
                        lastFinger = finger
                    }
                }
            },
    )
}

/** 고른 버튼의 크기 조절과 삭제. */
@Composable
private fun SelectedButtonPanel(
    button: KeyButton,
    onResize: (Float) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier,
) = Row(
    modifier
        // 판을 눌러도 뒤의 "빈 곳 누르면 선택 해제" 로 새지 않게 한다.
        .pointerInput(Unit) { detectTapGestures {} }
        .pixelPanel()
        .padding(10.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically,
) {
    Text(button.displayName, color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    PixelIconButton(PixelIcon.Minus, "−", {
        onResize((button.width - 4f).coerceIn(MIN_BUTTON_SIZE, MAX_BUTTON_SIZE))
    })
    Text(
        button.width.toInt().toString(), Modifier.width(26.dp),
        color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
    )
    PixelIconButton(PixelIcon.Plus, "+", {
        onResize((button.width + 4f).coerceIn(MIN_BUTTON_SIZE, MAX_BUTTON_SIZE))
    })
    PixelIconButton(PixelIcon.Trash, stringResource(R.string.delete_button), onDelete, role = PixelRole.Danger)
}

@Composable
private fun AddKeyDialog(onDismiss: () -> Unit, onAdd: (GlfwKeysAll.KeyInfo) -> Unit) {
    val columns = if (isTablet()) 8 else if (isCompact()) 4 else 6
    PixelDialog(
        title = stringResource(R.string.select_key_to_add),
        onDismiss = onDismiss,
        icon = PixelIcon.Keyboard,
        maxWidth = 560.dp,
        scrolls = false,
        buttons = {
            PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(GlfwKeysAll.ALL_KEYS.chunked(columns)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { PixelChip(it.label, false, { onAdd(it) }, Modifier.weight(1f), inset = 4.dp) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
