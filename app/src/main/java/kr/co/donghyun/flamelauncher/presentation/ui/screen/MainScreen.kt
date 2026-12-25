package kr.co.donghyun.flamelauncher.presentation.ui.screen

import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kr.co.donghyun.flamelauncher.BuildConfig
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.instance.InstanceMeta
import kr.co.donghyun.flamelauncher.data.mojang.DownloadPhase
import kr.co.donghyun.flamelauncher.data.mojang.DownloadProgress
import kr.co.donghyun.flamelauncher.data.mojang.VersionEntry
import kr.co.donghyun.flamelauncher.presentation.ui.components.LoaderSelectDialog
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.presentation.util.isVersionSupported
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet
import java.net.URL

enum class MainTab(@StringRes val labelRes: Int, val icon: PixelIcon) {
    INSTALLED(R.string.installed_label, PixelIcon.Disk),
    RELEASE(R.string.release_label, PixelIcon.Star),
    ALL(R.string.all_label, PixelIcon.Grid),
}

/// 왼쪽 메뉴 항목. iOS 판과 같은 구성이다.
///
/// ⚠️ 예전에는 상단 배너에 아이콘 버튼을 늘어놓았다. 같은 곳으로 가는 입구가 두 개가 되고
///    (배너 + 메뉴) 화면이 좁아질수록 이름이 잘려서, 왼쪽 목록 하나로 합쳤다.
enum class MainSection(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: PixelIcon,
    /// 오른쪽 본문에서 다루는가(아니면 다른 화면으로 넘어가는가).
    val showsInDetail: Boolean,
) {
    INSTANCES(R.string.section_instances_title, R.string.section_instances_subtitle,
        PixelIcon.Block, true),
    MODPACKS(R.string.section_modpacks_title, R.string.section_modpacks_subtitle,
        PixelIcon.Chest, false),
    SETTINGS(R.string.section_settings_title, R.string.section_settings_subtitle,
        PixelIcon.Sliders, false),
    KEYBOARD(R.string.section_keyboard_title, R.string.section_keyboard_subtitle,
        PixelIcon.Keyboard, false),
    NOTES(R.string.section_notes_title, R.string.section_notes_subtitle,
        PixelIcon.Book, true),
}

@Composable
fun MainScreen(
    versions: List<VersionEntry>,
    instances: List<InstanceMeta>,
    progress: DownloadProgress,
    selectedVersion: VersionEntry?,
    isLoading: Boolean,
    onVersionSelect: (VersionEntry) -> Unit,
    onDownloadAndPlay: (VersionEntry) -> Unit,
    onLaunchFabric: (VersionEntry, String) -> Unit,
    onLaunchForge: (VersionEntry, String) -> Unit,
    onLaunchNeoForge: (VersionEntry, String) -> Unit,
    onLaunchInstance: (InstanceMeta) -> Unit,
    onOpenInstanceSettings: (InstanceMeta) -> Unit,
    onOpenContents: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenKeySettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRendererSettings: () -> Unit,
    uuid: String?,
    isLoggedIn: Boolean,
    username: String?,
    onLogin: () -> Unit,
    loginError: String? = null,
    launchingInstance: InstanceMeta? = null,
) {
    val isDownloading = progress.phase != DownloadPhase.IDLE &&
            progress.phase != DownloadPhase.DONE &&
            progress.phase != DownloadPhase.ERROR

    // 인스턴스가 있으면 INSTALLED 가 기본, 없으면 RELEASE
    var selectedTab by remember(instances.isEmpty()) {
        mutableStateOf(if (instances.isNotEmpty()) MainTab.INSTALLED else MainTab.RELEASE)
    }

    val filteredVersions = when (selectedTab) {
        MainTab.RELEASE -> versions.filter { it.type == "release" }
        MainTab.ALL     -> versions
        MainTab.INSTALLED -> emptyList()
    }

    var showLoaderDialog by remember { mutableStateOf(false) }
    val tablet = isTablet()

    // INSTALLED 탭에서 사용자가 고른 인스턴스. 항목을 탭하면 선택되고,
    // 실행은 (태블릿) 우측 패널 / (폰) 하단 실행 바의 ▶ 버튼으로만 한다.
    var selectedSection by remember { mutableStateOf(MainSection.INSTANCES) }
    var selectedInstanceId by remember { mutableStateOf<String?>(null) }
    // 목록이 갱신돼 선택했던 인스턴스가 사라지면 선택 해제, 후보가 있으면 첫 항목을 기본 선택.
    LaunchedEffect(instances) {
        if (instances.none { it.id == selectedInstanceId }) {
            selectedInstanceId = instances.firstOrNull()?.id
        }
    }
    val selectedInstance = instances.firstOrNull { it.id == selectedInstanceId }

    // ⚠️ 하단바는 본문과 **같은 세로 줄**에 놓는다. 예전에는 겹쳐 올리고 56dp 를 상수로 비워
    //    뒀는데, 그 값이 바 높이와 어긋나면(진행 막대가 뜰 때) 목록 마지막 줄이 가려졌다.
    // ⚠️ 태블릿도 이 바를 쓴다. 예전 태블릿 전용 SidePlayPanel 이 빠지면서 `!tablet` 만 남아,
    //    태블릿에서는 정식·전체 탭에 Play/진행 표시가 하나도 없어 설치 자체를 못 했다.
    val showBottomBar =
        selectedTab != MainTab.INSTALLED &&
        selectedSection != MainSection.NOTES

    Box(modifier = Modifier.fillMaxSize().pixelBackground()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (tablet) ProfileHeader(isLoggedIn, username, uuid, onLogin)
            else MobileTopBar(isLoggedIn, username, uuid, onLogin)

            // ── 본문: 왼쪽 메뉴 | 오른쪽 내용 (iOS 판과 같은 2:4 분할) ──
            //
            // ⚠️ 앱 전체가 가로 고정이라 이 비율이 성립한다. 왼쪽이 1/6 이던 시절에는
            //    "정식 출…" 처럼 메뉴 이름이 전부 잘렸다.
            BoxWithConstraints(modifier = Modifier.fillMaxSize().weight(1f)) {
                val sidebarWidth = maxOf(maxWidth / 3, 210.dp)
                Row(modifier = Modifier.fillMaxSize()) {
                    SectionSidebar(
                        selected = selectedSection,
                        modifier = Modifier.width(sidebarWidth).fillMaxHeight(),
                        onSelect = { section ->
                            when (section) {
                                MainSection.MODPACKS -> onOpenContents()
                                MainSection.SETTINGS -> onOpenSettings()
                                MainSection.KEYBOARD -> onOpenKeySettings()
                                else -> selectedSection = section
                            }
                        },
                    )
                    Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.Black))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    if (showBottomBar) WindowInsetsSides.End
                                    else WindowInsetsSides.End + WindowInsetsSides.Bottom
                                )
                            ),
                    ) {
                        if (selectedSection == MainSection.NOTES) {
                            ReleaseNotesPane()
                        } else {
                            MainTabBar(
                                selected = selectedTab,
                                installedCount = instances.size,
                                releaseCount = versions.count { it.type == "release" },
                                allCount = versions.size,
                                onSelect = { selectedTab = it },
                            )
                            when {
                                isLoading && selectedTab != MainTab.INSTALLED ->
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        PixelSpinner()
                                    }
                                else -> Column(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (selectedTab == MainTab.INSTALLED) {
                                            InstancesList(
                                                isLoggedIn = isLoggedIn,
                                                instances = instances,
                                                selectedInstanceId = selectedInstanceId,
                                                onSelect = { selectedInstanceId = it.id },
                                                onOpenSettings = onOpenInstanceSettings,
                                            )
                                        } else {
                                            VersionsList(filteredVersions, selectedVersion, onVersionSelect)
                                        }
                                    }
                                    // ⚠️ 정식·전체 탭에는 아래 띠를 두지 않는다. 거기서 고를 게
                                    //    없기 때문이다 — 실행 대상은 설치됨 탭이 갖는다.
                                    if (selectedTab == MainTab.INSTALLED) {
                                        InstalledPanel(
                                            selected = selectedInstance,
                                            isLoggedIn = isLoggedIn,
                                            onLaunch = { selectedInstance?.let { onLaunchInstance(it) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 버전 탭의 실행 줄. 설치됨 탭은 InstalledPanel 이 맡는다.
            if (showBottomBar) {
                MobileBottomBar(
                    selectedTab = selectedTab,
                    selectedVersion = selectedVersion,
                    selectedInstance = selectedInstance,
                    progress = progress,
                    isDownloading = isDownloading,
                    isLoggedIn = isLoggedIn,
                    onPlayVersion = { showLoaderDialog = true },
                    onPlayInstance = { selectedInstance?.let { onLaunchInstance(it) } },
                    onLogin = onLogin,
                )
            }
        }

        if (showLoaderDialog && selectedVersion != null) {
            LoaderSelectDialog(
                versionId = selectedVersion.id,
                onDismiss = { showLoaderDialog = false },
                onLaunchVanilla = { showLoaderDialog = false; onDownloadAndPlay(selectedVersion) },
                onLaunchFabric  = { v -> showLoaderDialog = false; onLaunchFabric(selectedVersion, v) },
                onLaunchForge   = { v -> showLoaderDialog = false; onLaunchForge(selectedVersion, v) },
                onLaunchNeoForge= { v -> showLoaderDialog = false; onLaunchNeoForge(selectedVersion, v) },
            )
        }

        // ── 게임 실행 중 팝업 ──
        // 실행을 누르면 표시되고, MinecraftActivity 로 전환돼 이 화면이 onPause 되면
        // Activity 가 launchingInstance 를 null 로 바꿔 자동으로 사라진다. (사용자 조작 불필요)
        if (launchingInstance != null) {
            LaunchingDialog(meta = launchingInstance)
        }
    }
}

/// 왼쪽 메뉴. 항목 하나가 한 줄을 다 쓰므로 이름이 잘리지 않는다.
@Composable
private fun SectionSidebar(
    selected: MainSection,
    modifier: Modifier = Modifier,
    onSelect: (MainSection) -> Unit,
) {
    val tablet = isTablet()
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.38f))
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (tablet) 6.dp else 5.dp),
    ) {
        MainSection.entries.forEach { section ->
            SectionRow(section = section, selected = section == selected) { onSelect(section) }
        }
    }
}

/// ⚠️ 두 종류를 한 눈에 구분해야 한다 — 오른쪽 칸을 바꾸는 항목은 **선택 상태**로,
///    다른 화면으로 넘어가는 항목은 **꺾쇠**로 표시한다. 같은 모양이면 눌러봐야 알 수 있다.
@Composable
private fun SectionRow(section: MainSection, selected: Boolean, onClick: () -> Unit) {
    CompositionLocalProvider(LocalPixelShadow provides true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pixelBox(PixelBox.stone(selected))
                .clickable(role = Role.Tab, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = if (isTablet()) 11.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            PixelIconImage(section.icon, 20.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(section.titleRes),
                    color = if (selected) FlameLight else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(section.subtitleRes),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!section.showsInDetail) PixelIconImage(PixelIcon.Forward, 10.dp)
        }
    }
}

/// 오른쪽 본문 위의 탭 — 아이콘 · 이름 · 개수를 한 줄에 둔다(iOS 판과 같다).
@Composable
private fun MainTabBar(
    selected: MainTab,
    installedCount: Int,
    releaseCount: Int,
    allCount: Int,
    onSelect: (MainTab) -> Unit,
) {
    val tablet = isTablet()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MainTab.entries.forEach { tab ->
            val count = when (tab) {
                MainTab.INSTALLED -> installedCount
                MainTab.RELEASE -> releaseCount
                MainTab.ALL -> allCount
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(if (tablet) 44.dp else 38.dp)
                    .pixelBox(PixelBox.stone(selected == tab))
                    .selectable(selected == tab, role = Role.Tab) { onSelect(tab) }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PixelIconImage(tab.icon, 14.dp, shadow = true)
                Text(
                    stringResource(tab.labelRes), Modifier.weight(1f, fill = false),
                    Color.White, 12.sp, FontWeight.Bold, maxLines = 1, shadow = true, fit = true,
                )
                if (count > 0) Text("$count", color = FlameLight, fontSize = 10.sp, maxLines = 1, shadow = true)
            }
        }
    }
}

@Composable
private fun VersionsList(
    versions: List<VersionEntry>,
    selectedVersion: VersionEntry?,
    onVersionSelect: (VersionEntry) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(versions) { v ->
            VersionItem(v, selectedVersion?.id == v.id) { onVersionSelect(v) }
        }
    }
}

@Composable
private fun InstancesList(
    isLoggedIn: Boolean,
    instances: List<InstanceMeta>,
    selectedInstanceId: String?,
    onSelect: (InstanceMeta) -> Unit,
    onOpenSettings: (InstanceMeta) -> Unit,
) {
    if (instances.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            Alignment.CenterHorizontally,
        ) {
            PixelIconImage(PixelIcon.Chest, 48.dp)
            Text(stringResource(R.string.no_installed_instances), color = TextSub, fontSize = 13.sp,
                textAlign = TextAlign.Center)
            Text(stringResource(R.string.download_from_version_tab_hint), color = TextSub.copy(alpha = 0.7f),
                fontSize = 11.sp, textAlign = TextAlign.Center)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(instances, key = { it.id }) { meta ->
            InstanceItem(
                meta,
                selected = meta.id == selectedInstanceId,
                onSelect = { onSelect(meta) },
                onOpenSettings = { onOpenSettings(meta) },
            )
        }
    }
}

/**
 * 인스턴스 목록/실행 바에서 쓰는 아이콘.
 * 우선순위:
 *   1) iconPath(다운로드한 콘텐츠 로고 파일) 가 있으면 그 이미지를 보여준다.
 *   2) 없고 모드팩/모드 출처(sourceModId != null)면 CurseForge 기본 아이콘.
 *   3) 그 외엔 로더 기본 아이콘(fabric/forge/neoforge) 또는 바닐라(마인크래프트) 아이콘.
 */
@Composable
private fun InstanceIcon(meta: InstanceMeta, size: androidx.compose.ui.unit.Dp) {
    val iconFile = meta.iconPath?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0 }
    when {
        iconFile != null -> {
            AsyncImage(
                model = iconFile,
                contentDescription = meta.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        }
        else -> {
            // 폴백 아이콘 리소스 결정
            val fallbackRes = when {
                // 모드팩/모드로 만든 인스턴스인데 아이콘 다운로드가 실패한 경우 → CurseForge 기본 아이콘
                meta.sourceModId != null -> R.drawable.img_curseforge_icon
                else -> when (meta.loaderType?.lowercase()) {
                    "fabric"   -> R.drawable.img_loader_fabric
                    "forge"    -> R.drawable.img_anvil
                    "neoforge" -> R.drawable.img_loader_neoforge
                    else       -> R.drawable.img_minecraft   // 바닐라(로더 없음)
                }
            }
            Image(
                painter = painterResource(fallbackRes),
                contentDescription = meta.loaderType ?: "Vanilla",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size),
            )
        }
    }
}

@Composable
private fun InstanceItem(
    meta: InstanceMeta,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val tablet = isTablet()
    val compact = isCompact()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pixelBox(PixelBox.row(selected))
            .selectable(selected, onClick = onSelect)
            .padding(
                horizontal = if (tablet) 14.dp else if (compact) 8.dp else 10.dp,
                vertical = if (tablet) 10.dp else if (compact) 6.dp else 7.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        InstanceIcon(meta = meta, size = if (tablet) 32.dp else if (compact) 22.dp else 26.dp)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                meta.name,
                color = TextMain,
                fontSize = if (tablet) 14.sp else if (compact) 10.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                // ⚠️ Fold 커버화면처럼 좁을 때는 "MC {버전} · {로더}" 전체가 한 줄에
                //   안 들어가서 줄임표로 잘리기 쉬웠다 — 로더 이름만 남겨서 항상 여유있게.
                text = if (compact) meta.loaderLabel() else "MC ${meta.mcVersion} · ${meta.loaderLabel()}",
                color = TextSub,
                fontSize = if (tablet) 11.sp else 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selected) PixelIconImage(PixelIcon.Check, 16.dp)

        // 설정 (맵/리소스팩 가져오기, 삭제 등)
        PixelIconButton(
            PixelIcon.Gear, stringResource(R.string.instance_settings_title), onOpenSettings,
            side = if (tablet) 40.dp else 36.dp,
        )
    }
}

/**
 * 설치됨 탭의 아래 띠 — 버전 카드 · 실행 버튼을 **한 줄**에 담는다.
 *
 * ⚠️ 버전 카드는 **표시 전용**이다. 예전에는 눌러서 인스턴스 설정으로 갔는데, 목록 각
 *    행에 이미 설정 아이콘이 있어서 같은 입구가 둘이었다. 렌더러 선택도 여기 있었지만
 *    인스턴스 설정으로 되돌렸다 — 이 줄은 "무엇을 · 실행" 두 가지만 말한다.
 */
@Composable
private fun InstalledPanel(
    selected: InstanceMeta?,
    isLoggedIn: Boolean,
    onLaunch: () -> Unit,
) {
    val tablet = isTablet()
    // 한 줄에 놓이는 칸(버전 · 실행)의 공통 높이.
    // 안쪽 여백으로 높이를 정하면 줄 수가 다른 칸끼리 몇 dp 씩 어긋난다.
    val rowHeight = if (tablet) 52.dp else 44.dp

    if (selected == null) {
        Text(
            stringResource(R.string.select_instance_left_list_hint),
            Modifier.fillMaxWidth().padding(18.dp),
            color = TextSub, fontSize = 12.sp, textAlign = TextAlign.Center,
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (tablet) 16.dp else 10.dp, vertical = if (tablet) 12.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ── 실행 대상 (표시 전용) ──
        Column(
            modifier = Modifier
                .weight(1f)
                .height(rowHeight)
                .pixelBox(PixelBox.Slot)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Text(
                selected.name, color = TextMain, fontSize = 14.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "MC ${selected.mcVersion} · ${selected.loaderLabel()}",
                color = TextSub, fontSize = if (tablet) 11.sp else 10.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }

        val canLaunch = isLoggedIn || BuildConfig.DEBUG
        PixelButton(
            text = stringResource(if (canLaunch) R.string.launch_button else R.string.login_short),
            onClick = onLaunch,
            modifier = Modifier.width(if (tablet) 140.dp else 112.dp),
            enabled = canLaunch,
            icon = if (canLaunch) PixelIcon.Play else null,
            height = rowHeight,
        )
    }
}

private fun InstanceMeta.loaderLabel(): String = when (loaderType?.lowercase()) {
    "fabric"   -> "Fabric ${loaderVersion ?: ""}"
    "forge"    -> "Forge ${loaderVersion ?: ""}"
    "neoforge" -> "NeoForge ${loaderVersion ?: ""}"
    "quilt"    -> "Quilt ${loaderVersion ?: ""}"
    else       -> "Vanilla"
}

/**
 * 게임 실행 중 모달 팝업. 실행을 누른 직후 표시되고,
 * MinecraftActivity 로 전환돼 호스트 화면이 onPause 되면 자동으로 사라진다.
 * 사용자가 닫지 못한다.
 */
@Composable
private fun LaunchingDialog(meta: InstanceMeta) = PixelDialog(
    title = stringResource(R.string.game_running),
    onDismiss = {},
    maxWidth = 300.dp,
    dismissable = false,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        PixelSpinner(size = 30.dp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(meta.name, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.mc_preparing_wait), color = TextSub, fontSize = 11.sp)
        }
    }
}

/**
 * 폰 전용 상단바. 높이를 52dp 로 고정해서, 리스트가 쓸 수 있는 세로 공간을 최대한 확보한다.
 *
 * ⚠️ 콘텐츠·설정·키보드 버튼은 전부 왼쪽 메뉴(SectionSidebar)로 옮겼다 —
 *    상단에 남겨 두면 같은 곳으로 가는 입구가 두 개가 된다.
 */
@Composable
private fun MobileTopBar(
    isLoggedIn: Boolean,
    username: String?,
    uuid: String?,
    onLogin: () -> Unit,
) {
    var showProfileMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pixelBar()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .height(52.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelatedImage(R.drawable.img_logo, 30.dp)
        Text(
            "FlameLauncher", Modifier.weight(1f), TextMain, 16.sp, FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, shadow = true,
        )
        Box {
            SkinFace(uuid, isLoggedIn, 34.dp, Modifier.clickable(role = Role.Button) { showProfileMenu = true })
            PixelDropdown(expanded = showProfileMenu, onDismiss = { showProfileMenu = false }) {
                if (isLoggedIn) {
                    Text(
                        username ?: "", Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = TextMain, fontSize = 12.sp,
                    )
                } else {
                    PixelDropdownItem(
                        stringResource(R.string.login_short),
                        onClick = { showProfileMenu = false; onLogin() },
                        icon = PixelIcon.Key,
                    )
                }
            }
        }
    }
}

/** 스킨 얼굴. 로그인 전이거나 그림을 못 받으면 사람 그림. */
@Composable
private fun SkinFace(uuid: String?, isLoggedIn: Boolean, size: Dp, modifier: Modifier = Modifier) {
    var face by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uuid) { face = loadSkinFace(uuid) }
    Box(
        modifier.size(size).pixelBox(PixelBox.stone(isLoggedIn)).padding((2 * PixelBox.UNIT_DP).dp),
        contentAlignment = Alignment.Center,
    ) {
        val image = face
        if (image != null) {
            // 스킨은 픽셀 아트 — 보간하면 뭉개진다.
            Image(image, stringResource(R.string.profile_label), Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None)
        } else {
            PixelIconImage(PixelIcon.Person, size * 0.6f, contentDescription = stringResource(R.string.profile_label))
        }
    }
}

/**
 * 버전 탭의 하단바 — 왼쪽엔 선택된 항목 이름 한 줄, 오른쪽엔 Play 버튼 하나.
 * 로그인 안 된 상태에서 누르면 onLogin 이 호출되므로 별도 안내 줄이 없다.
 */
@Composable
private fun MobileBottomBar(
    selectedTab: MainTab,
    selectedVersion: VersionEntry?,
    selectedInstance: InstanceMeta?,
    progress: DownloadProgress,
    isDownloading: Boolean,
    isLoggedIn: Boolean,
    onPlayVersion: () -> Unit,
    onPlayInstance: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isInstalledTab = selectedTab == MainTab.INSTALLED
    val isSelectedSupported = selectedVersion?.let { isVersionSupported(it.id) } == true
    val failed = progress.phase == DownloadPhase.ERROR

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pixelBar(bottomEdge = false)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 14.dp)
            .padding(top = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!isInstalledTab && (isDownloading || failed)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (failed) PixelIconImage(PixelIcon.Warning, 12.dp)
                    Text(
                        text = if (failed) progress.error ?: stringResource(R.string.error_label)
                               else progress.fileName.ifEmpty { stringResource(R.string.downloading_label) },
                        modifier = Modifier.weight(1f),
                        color = if (failed) Red else TextSub,
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (isDownloading) Text("${progress.percent}%", color = Flame, fontSize = 10.sp)
                }
                if (isDownloading) PixelProgressBar(progress.fraction)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isInstalledTab) selectedInstance?.let { InstanceIcon(meta = it, size = 22.dp) }
            Text(
                text = when {
                    isInstalledTab -> selectedInstance?.name ?: stringResource(R.string.pick_instance_hint)
                    selectedVersion == null -> stringResource(R.string.select_version_prompt)
                    isSelectedSupported -> "${selectedVersion.id} · ${selectedVersion.type}"
                    else -> "${selectedVersion.id} · " +
                            stringResource(R.string.version_unsupported_label, selectedVersion.type)
                },
                modifier = Modifier.weight(1f),
                color = when {
                    isInstalledTab -> if (selectedInstance != null) TextMain else TextSub
                    selectedVersion == null -> TextSub
                    !isSelectedSupported -> Red
                    else -> TextMain
                },
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val needsLogin = !isLoggedIn && !BuildConfig.DEBUG
            PixelButton(
                onClick = {
                    if (needsLogin) { onLogin(); return@PixelButton }
                    if (isInstalledTab) onPlayInstance() else onPlayVersion()
                },
                modifier = Modifier.width(112.dp),
                enabled = if (isInstalledTab) selectedInstance != null else (selectedVersion != null && !isDownloading && isSelectedSupported),
                height = 40.dp,
            ) {
                if (isDownloading && !isInstalledTab) {
                    PixelSpinner(size = 18.dp)
                } else {
                    if (!needsLogin) PixelIconImage(PixelIcon.Play, 12.dp)
                    Text(
                        stringResource(if (needsLogin) R.string.login_short else R.string.launch_button),
                        fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 태블릿 상단 배너. */
@Composable
fun ProfileHeader(
    isLoggedIn: Boolean,
    username: String?,
    uuid: String?,
    onLogin: () -> Unit,
) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .pixelBar()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        .padding(horizontal = 20.dp, vertical = 14.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    SkinFace(uuid, isLoggedIn, 52.dp)
    PixelatedImage(R.drawable.img_logo, 36.dp)
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Text("FlameLauncher", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, shadow = true)
        Text(
            if (isLoggedIn && username != null) username else stringResource(R.string.login_required_title),
            color = if (isLoggedIn) Flame else TextSub, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    if (!isLoggedIn) PixelButton(stringResource(R.string.login_label), onLogin, icon = PixelIcon.Key)
}

private suspend fun loadSkinFace(uuid: String?, size: Int = 64): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val cleanUuid = if (!uuid.isNullOrBlank()) uuid.replace("-", "") else "MHF_Alex"
        val url = URL("https://mc-heads.net/avatar/$cleanUuid/$size")
        BitmapFactory.decodeStream(url.openStream())?.asImageBitmap()
    } catch (e: Exception) { e.printStackTrace(); null }
}

@Composable
fun VersionItem(version: VersionEntry, isSelected: Boolean, onClick: () -> Unit) {
    val tablet = isTablet()
    val compact = isCompact()
    val typeColor = when (version.type) {
        "release" -> TagRelease
        "snapshot" -> TagSnapshot
        else -> TagOld
    }
    val isSupported = remember(version.id) { isVersionSupported(version.id) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pixelBox(PixelBox.row(isSelected))
            .selectable(isSelected, onClick = onClick)
            .padding(
                horizontal = if (tablet) 14.dp else if (compact) 10.dp else 12.dp,
                vertical = if (tablet) 13.dp else if (compact) 9.dp else 11.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            version.id, Modifier.weight(1f, fill = false),
            color = if (isSupported) TextMain else TextSub,
            fontSize = if (tablet) 14.sp else if (compact) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        PixelTag(version.type, typeColor)
        if (!isSupported) Text(stringResource(R.string.unsupported_short), color = Red, fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.weight(0.01f))
        Text(version.releaseTime.take(10), color = TextSub, fontSize = 10.sp, maxLines = 1)
        if (isSelected) PixelIconImage(PixelIcon.Check, 14.dp)
    }
}
