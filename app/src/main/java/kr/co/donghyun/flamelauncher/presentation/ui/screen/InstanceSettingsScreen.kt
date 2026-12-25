package kr.co.donghyun.flamelauncher.presentation.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.jvm.JvmSettings
import kr.co.donghyun.flamelauncher.data.renderer.Renderer
import kr.co.donghyun.flamelauncher.domain.model.InstalledMod
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet
import kotlin.math.roundToInt

/**
 * 진행/결과 상태는 모두 이 Composable 이 소유한다(remember).
 * 상태(importing/statusMessage/설치된 모드/렌더러 등)는 InstanceSettingsViewModel 이 들고
 * 있고, 이 Composable 은 파라미터로 받은 값을 그리기만 하는 순수 UI다.
 *  - launchMapPicker(message, importing) : 월드 zip 가져오기 시작/종료 시 importing 토글
 *  - launchModPicker(message, importing) : 모드 .jar 추가 시작/종료 시 importing 토글
 *  - importModpack(message, importing)   : 모드팩(zip) 가져오기 시작/종료 시 importing 토글
 *  - exportModpack(message, importing)   : 현재 mods/config 를 모드팩(zip)으로 추출 시작/종료 시 importing 토글
 *  - deleteInstance(finish)              : 삭제 완료 시 finish.value = true
 *
 * @param loaderInstalled 이 인스턴스에 Forge/NeoForge/Fabric 이 설치돼 있으면 true.
 *                        false 면 모드 추가 메뉴를 비활성화한다(바닐라엔 모드 못 넣음).
 * @param loaderLabel     표시용 로더 이름("Forge"/"Fabric"/"NeoForge"). 없으면 null.
 *
 * @param currentRendererId 이 인스턴스에 저장된 렌더러 id. null 이면 전역 기본을 따른다.
 * @param onRendererSelected 렌더러를 고르면 호출(저장은 Activity 가 InstanceManager 로 처리).
 *                           null 을 넘기면 "전역 기본 사용"으로 되돌린다.
 *                        눌렀을 때. 렌더러 id 를 넘겨 Activity 가 해당 릴리스 페이지를 연다.
 *
 * @param installedMods   이 인스턴스 mods/ 에 들어있는 모드 목록(활성 .jar + 비활성 .jar.disabled).
 *                        화면 진입 시 Activity 가 스캔해 넘기고, 삭제 후 refreshMods 로 다시 채운다.
 * @param onDeleteMod     모드 1개 삭제 요청. fileName 은 InstalledMod.fileName(확장자 포함).
 * @param refreshMods     모드 목록을 다시 읽어달라는 요청(삭제 다이얼로그를 열 때/삭제 후 호출).
 */
@Composable
fun InstanceSettingsScreen(
    instanceName : String,
    loaderInstalled : Boolean,
    loaderLabel : String?,
    currentRendererId : String?,
    onRendererSelected : (rendererId : String?) -> Unit,
    installedMods : List<InstalledMod>,
    onDeleteMod : (fileName : String) -> Unit,
    refreshMods : () -> Unit,
    isImporting: Boolean,
    statusMessage: String,
    onLaunchMapPicker: () -> Unit,
    onLaunchModPicker: () -> Unit,
    onImportModpack: () -> Unit,
    onExportModpack: () -> Unit,
    onDeleteInstance: () -> Unit,
    deleted: Boolean,
    finish : () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRendererPicker by remember { mutableStateOf(false) }
    var showCustomDriverManager by remember { mutableStateOf(false) }
    var showModManager by remember { mutableStateOf(false) }

    // 삭제 완료되면 화면 종료
    LaunchedEffect(deleted) {
        if (deleted) finish()
    }

    PixelScreen(
        title = stringResource(R.string.instance_settings_title),
        onBack = finish,
        trailing = {
            Text(
                instanceName, Modifier.weight(1f), color = TextSub, fontSize = 12.sp, textAlign = TextAlign.End,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet()) 20.dp else 12.dp),
            Arrangement.spacedBy(if (isTablet()) 16.dp else 10.dp),
        ) {
            PixelSection(stringResource(R.string.section_graphics)) {
                // 렌더러 — 인스턴스별 설정. 탭하면 선택 다이얼로그.
                PixelActionRow(
                    icon = currentRendererId?.let { Renderer.fromId(it).icon } ?: PixelIcon.Painting,
                    title = stringResource(
                        R.string.renderer_row_title, rendererDisplayLabel(currentRendererId, LocalContext.current),
                    ),
                    subtitle = stringResource(
                        if (currentRendererId == null) R.string.renderer_uses_global else R.string.renderer_instance_only
                    ),
                    enabled = !isImporting,
                ) { showRendererPicker = true }
            }

            PixelSection(stringResource(R.string.section_add_content)) {
                // 모드(.jar) 추가 — 로더가 깔린 인스턴스에서만 활성
                PixelActionRow(
                    icon = PixelIcon.Puzzle,
                    title = stringResource(R.string.add_mod_title),
                    subtitle = if (loaderInstalled)
                        stringResource(R.string.add_mod_subtitle, loaderLabel ?: stringResource(R.string.loader_label))
                    else
                        stringResource(R.string.needs_loader),
                    enabled = !isImporting && loaderInstalled,
                    onClick = onLaunchModPicker,
                )
                // 설치된 모드 관리 — 개별 삭제. mods/ 가 있는(로더 설치된) 인스턴스에서만.
                PixelActionRow(
                    icon = PixelIcon.Chest,
                    title = stringResource(R.string.manage_mods_title),
                    subtitle = when {
                        !loaderInstalled -> stringResource(R.string.needs_loader)
                        installedMods.isEmpty() -> stringResource(R.string.no_mods_installed)
                        else -> stringResource(R.string.installed_mods_count, installedMods.size)
                    },
                    enabled = !isImporting && loaderInstalled,
                ) {
                    refreshMods()           // 다이얼로그 열기 직전 최신 목록으로 갱신
                    showModManager = true
                }
                PixelActionRow(
                    icon = PixelIcon.Map,
                    title = stringResource(R.string.import_world_title),
                    subtitle = stringResource(R.string.import_world_subtitle),
                    enabled = !isImporting,
                    onClick = onLaunchMapPicker,
                )
            }

            PixelSection(stringResource(R.string.section_modpack)) {
                // 모드팩 가져오기 — zip 의 mods/config 를 현재 인스턴스에 풀어넣음
                PixelActionRow(
                    icon = PixelIcon.Download,
                    title = stringResource(R.string.import_modpack_title),
                    subtitle = stringResource(R.string.import_modpack_subtitle),
                    enabled = !isImporting,
                    onClick = onImportModpack,
                )
                // 모드팩으로 추출 — 현재 mods/config 를 manifest 와 함께 zip 으로 저장
                PixelActionRow(
                    icon = PixelIcon.Disk,
                    title = stringResource(R.string.export_modpack_title),
                    subtitle = stringResource(R.string.export_modpack_subtitle),
                    enabled = !isImporting,
                    onClick = onExportModpack,
                )
            }

            PixelSection(stringResource(R.string.section_manage)) {
                PixelActionRow(
                    icon = PixelIcon.Trash,
                    title = stringResource(R.string.delete_instance_title),
                    subtitle = stringResource(R.string.delete_instance_subtitle),
                    enabled = !isImporting,
                    danger = true,
                ) { showDeleteConfirm = true }
            }
        }
    }

    // ── 진행 다이얼로그 (모드 추가/월드·모드팩 가져오기/모드팩 추출 공용). 진행 중에는 닫지 못한다 ──
    if (isImporting) PixelProgressDialog(statusMessage)

    if (showRendererPicker) {
        RendererPickerDialog(
            currentRendererId = currentRendererId,
            onDismiss = { showRendererPicker = false },
            onSelect = { id ->
                showRendererPicker = false
                onRendererSelected(id)
            },
            onManageCustomDriver = {
                showRendererPicker = false
                showCustomDriverManager = true
            },
        )
    }

    if (showCustomDriverManager) {
        CustomVulkanDriverSheet(onDismiss = { showCustomDriverManager = false })
    }

    if (showModManager) {
        ModManagerDialog(
            mods = installedMods,
            onDelete = { fileName ->
                onDeleteMod(fileName)
                refreshMods()       // 삭제 직후 목록 재조회 → 다이얼로그가 즉시 반영
            },
            onDismiss = { showModManager = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDelete(
            title = stringResource(R.string.delete_instance_title),
            message = stringResource(R.string.delete_instance_confirm, instanceName),
            onDismiss = { showDeleteConfirm = false },
            onDelete = onDeleteInstance,
        )
    }
}

/** 되돌릴 수 없는 삭제 앞의 확인. */
@Composable
private fun ConfirmDelete(title: String, message: String, onDismiss: () -> Unit, onDelete: () -> Unit) =
    PixelAlert(title, message, onDismiss, icon = PixelIcon.Warning) {
        PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
        PixelButton(
            stringResource(R.string.delete_button), { onDismiss(); onDelete() },
            Modifier.weight(1f), role = PixelRole.Danger,
        )
    }

/**
 * 렌더 해상도 배율 슬라이더 행. (ZalithLauncher2 의 Resolution 과 동일한 역할)
 * 100% = 네이티브, 낮출수록 FPS 상승. 5% 단위로 스냅.
 *
 * @param percent          현재 배율(%) — JvmSettings.resolutionScalePercent
 * @param onPercentChange  값이 바뀔 때 호출. 보통 여기서 settings.copy(...) + save 한다.
 */
@Composable
fun ResolutionScaleRow(
    percent: Int,
    onPercentChange: (Int) -> Unit,
    min: Int = JvmSettings.RES_SCALE_MIN_PERCENT,
    max: Int = JvmSettings.RES_SCALE_MAX_PERCENT,
    step: Int = 5,
) {
    val clamped = percent.coerceIn(min, max)
    PixelSliderRow(
        icon = PixelIcon.Resize,
        title = stringResource(R.string.render_resolution_label),
        value = "$clamped%",
        note = stringResource(
            if (clamped >= 100) R.string.native_resolution_label else R.string.lower_raises_fps_blur_hint
        ),
    ) {
        PixelSlider(
            value = clamped.toFloat(),
            onValueChange = { v ->
                val snapped = ((v / step).roundToInt() * step).coerceIn(min, max)
                if (snapped != clamped) onPercentChange(snapped)
            },
            valueRange = min.toFloat()..max.toFloat(),
            // 25~100 을 5% 단위로 → 선택 가능한 점 개수 - 2 = steps
            steps = (((max - min) / step) - 1).coerceAtLeast(0),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 렌더러 선택 UI
// ─────────────────────────────────────────────────────────────────────────────

/** currentRendererId → 표시 라벨. null 이면 "전역 기본". */
private fun rendererDisplayLabel(id: String?, context: android.content.Context): String = when (id) {
    null          -> context.getString(R.string.global_default_label)
    else          -> Renderer.fromId(id).displayName
}

/** 렌더러 선택 다이얼로그. "전역 기본 사용" + 렌더러들을 하나만 고르는 목록으로 나열한다. */
@Composable
private fun RendererPickerDialog(
    currentRendererId: String?,
    onDismiss: () -> Unit,
    onSelect: (rendererId: String?) -> Unit,
    onManageCustomDriver: () -> Unit = {},
) = PixelDialog(
    title = stringResource(R.string.select_renderer_title),
    onDismiss = onDismiss,
    maxWidth = 520.dp,
    buttons = {
        PixelButton(stringResource(R.string.close_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
    },
) {
    // 전역 기본 사용 (rendererId = null)
    PixelOption(
        title = stringResource(R.string.use_global_default),
        subtitle = stringResource(R.string.follows_launcher_default_renderer),
        selected = currentRendererId == null,
        onClick = { onSelect(null) },
        icon = PixelIcon.Painting,
    )
    Renderer.entries.forEach { r ->
        PixelOption(
            title = r.displayName,
            subtitle = stringResource(r.descriptionRes),
            selected = currentRendererId == r.id,
            onClick = { onSelect(r.id) },
            icon = r.icon,
        )
        if (r.id == "vulkan_zink") {
            PixelButton(
                stringResource(R.string.manage_custom_vulkan_driver), onManageCustomDriver,
                Modifier.fillMaxWidth(), role = PixelRole.Stone, icon = PixelIcon.Puzzle, height = 38.dp,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 설치된 모드 관리 (개별 삭제)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 설치된 모드 목록 다이얼로그. 각 항목 우측의 삭제 버튼으로 개별 제거한다.
 * 삭제 자체는 Activity(onDelete)가 파일을 지우고, 호출부가 refreshMods 로 목록을 다시 채운다.
 */
@Composable
private fun ModManagerDialog(
    mods: List<InstalledMod>,
    onDelete: (fileName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    // 삭제 재확인 대상(파일명). null 이면 확인창 안 띄움.
    var pendingDelete by remember { mutableStateOf<InstalledMod?>(null) }

    PixelDialog(
        title = stringResource(R.string.installed_mods_count, mods.size),
        onDismiss = onDismiss,
        maxWidth = 520.dp,
        scrolls = mods.isEmpty(),
        buttons = {
            PixelButton(stringResource(R.string.close_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
        },
    ) {
        if (mods.isEmpty()) {
            Text(
                stringResource(R.string.no_mods_installed_in_instance), Modifier.fillMaxWidth(),
                color = TextSub, fontSize = 12.sp, textAlign = TextAlign.Center,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(mods, key = { it.fileName }) { mod ->
                    ModRow(mod = mod, onDeleteClick = { pendingDelete = mod })
                }
            }
        }
    }

    pendingDelete?.let { target ->
        ConfirmDelete(
            title = stringResource(R.string.delete_mod),
            message = stringResource(R.string.confirm_delete_mod, target.displayName),
            onDismiss = { pendingDelete = null },
            onDelete = { onDelete(target.fileName) },
        )
    }
}

/** 모드 목록 한 줄: 이름 + (비활성 표시) + 크기 + 삭제 버튼. */
@Composable
private fun ModRow(mod: InstalledMod, onDeleteClick: () -> Unit) = PixelRowBody(
    icon = if (mod.enabled) PixelIcon.Puzzle else PixelIcon.Sleep,
    title = mod.displayName,
    subtitle = (if (mod.enabled) "" else stringResource(R.string.disabled_prefix)) + formatFileSize(mod.sizeBytes),
    modifier = Modifier.pixelBox(PixelBox.Row),
    titleColor = if (mod.enabled) TextMain else TextSub,
) {
    PixelIconButton(PixelIcon.Trash, stringResource(R.string.delete_button), onDeleteClick)
}

/** 바이트 → 사람이 읽기 쉬운 크기. */
private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L         -> String.format("%.0f KB", bytes / 1024.0)
    else                   -> "$bytes B"
}
