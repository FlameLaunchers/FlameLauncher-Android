package kr.co.donghyun.flamelauncher.presentation.ui.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.mods.ContentItem
import kr.co.donghyun.flamelauncher.data.mods.ContentSource
import kr.co.donghyun.flamelauncher.data.mojang.DownloadProgress
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

/**
 * CurseForge classId 기반 컨텐츠 분류.
 * - MODPACK: 4471
 * - MOD: 6
 * - TEXTURE_PACK(Resource Pack): 12
 * - SHADER_PACK: 6552
 */
enum class ContentType(val classId: Int, @param:StringRes val labelRes: Int, val icon: PixelIcon) {
    MODPACK(4471, R.string.modpack_icon_label, PixelIcon.Chest),
    MOD(6, R.string.mods_folder_icon_label, PixelIcon.Puzzle),
    DATAPACK(6945, R.string.datapack_label, PixelIcon.Book),
    TEXTURE_PACK(12, R.string.texture_pack_label, PixelIcon.Painting),
    SHADER_PACK(6552, R.string.shader_pack_label, PixelIcon.Potion),
    WORLD(17, R.string.world_type_label, PixelIcon.Map);

    val needsWorldSelection: Boolean get() = this == DATAPACK

    /** Modrinth project_type facet 값 (mod/modpack/resourcepack/shader/datapack). */
    val modrinthType: String
        get() = when (this) {
            MODPACK -> "modpack"
            MOD -> "mod"
            DATAPACK -> "datapack"
            TEXTURE_PACK -> "resourcepack"
            SHADER_PACK -> "shader"
            WORLD -> "modpack"   // Modrinth 엔 'world' 타입이 없음 — 검색은 modpack 으로 대체
        }

    /** 설치 시 사용자가 타겟 인스턴스를 골라야 하는 타입. 모드팩만 자체 인스턴스를 만듦. */
    val needsTargetInstance: Boolean
        get() = this != MODPACK

    /** 새 인스턴스를 만들 때 Fabric/Forge 같은 모드 로더가 반드시 필요한지. */
    val requiresModLoader: Boolean
        get() = this == MOD

    /** 하위호환 — 기존 코드에서 호출하던 이름 유지 */
    @Deprecated("requiresModLoader 사용", ReplaceWith("requiresModLoader"))
    val requiresLoader: Boolean get() = requiresModLoader
}

@Composable
fun ContentPackBrowserScreen(
    onBack : () -> Unit,
    contentPacks: List<ContentItem>,
    progress: DownloadProgress,
    isLoading: Boolean,
    isInstalling: Boolean,
    installingModId: String?,
    statusMessage: String,
    selectedSource: ContentSource,
    selectedContentType: ContentType,
    installedIds: Set<String>,
    onSearch: (query: String, type: ContentType) -> Unit,
    onSourceFilter: (ContentSource) -> Unit,
    onContentTypeFilter: (ContentType) -> Unit,
    onLoadMore: () -> Unit,
    hasMore: Boolean,
    onInstall: (ContentItem) -> Unit,
    onLaunch: (ContentItem) -> Unit,
    searchError: String? = null,
    selectedMcVersion: String = "",
    availableMcVersions: List<String> = emptyList(),
    onMcVersionFilter: (String) -> Unit = {},
    selectedLoaderFilter: String = "",
    onLoaderFilter: (String) -> Unit = {},
) {
    val tablet = isTablet()
    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo }.collect { info ->
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = info.totalItemsCount
            if (last >= total - 3 && total > 0 && hasMore && !isLoading) onLoadMore()
        }
    }

    var searchQuery by remember { mutableStateOf("") }

    PixelScreen(
        title = stringResource(R.string.content_search_title),
        onBack = onBack,
        trailing = {
            PixelTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    onSearch(it, selectedContentType)
                },
                modifier = Modifier.weight(1.4f),
                placeholder = stringResource(R.string.search_label),
                height = 36.dp,
                leading = PixelIcon.Search,
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(vertical = 8.dp),
            Arrangement.spacedBy(6.dp),
        ) {
            FilterRow {
                ContentType.entries.forEach { type ->
                    PixelChip(stringResource(type.labelRes), selectedContentType == type, {
                        onContentTypeFilter(type)
                        onSearch(searchQuery, type)
                    }, icon = type.icon)
                }
            }
            // 소스 + MC버전 + 모드로더를 한 줄에 넣고 전체를 가로로 민다.
            FilterRow {
                ContentSource.entries.forEach { source ->
                    SourceChip(source, selectedSource == source) {
                        if (selectedSource != source) {
                            onSourceFilter(source)
                            onSearch(searchQuery, selectedContentType)
                        }
                    }
                }
                FilterDivider()

                var versionMenuOpen by remember { mutableStateOf(false) }
                Box {
                    PixelChip(
                        selectedMcVersion.ifBlank { stringResource(R.string.all_versions_chip) },
                        selectedMcVersion.isNotBlank(),
                        { versionMenuOpen = true },
                        icon = PixelIcon.Block,
                    )
                    PixelDropdown(versionMenuOpen, { versionMenuOpen = false }, Modifier.heightIn(max = 320.dp)) {
                        PixelDropdownItem(stringResource(R.string.all_versions), selected = selectedMcVersion.isBlank(),
                            onClick = { versionMenuOpen = false; onMcVersionFilter("") })
                        availableMcVersions.forEach { v ->
                            PixelDropdownItem(v, selected = v == selectedMcVersion,
                                onClick = { versionMenuOpen = false; onMcVersionFilter(v) })
                        }
                    }
                }

                // 모드/모드팩일 때만 의미 있음(리소스팩/쉐이더/월드엔 로더가 없음).
                if (selectedContentType == ContentType.MOD || selectedContentType == ContentType.MODPACK) {
                    FilterDivider()
                    listOf("" to stringResource(R.string.all_loaders_chip), "fabric" to "Fabric", "forge" to "Forge",
                        "neoforge" to "NeoForge", "quilt" to "Quilt").forEach { (value, label) ->
                        PixelChip(label, selectedLoaderFilter == value, { onLoaderFilter(value) })
                    }
                }
            }
        }

        // 태블릿은 2열, 폰은 1열
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (tablet) 2 else 1),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(contentPacks, key = { it.trackKey }) { mod ->
                ContentPackItem(
                    mod = mod,
                    isInstalling = isInstalling && installingModId == mod.trackKey,
                    isInstalled = installedIds.contains(mod.trackKey),
                    onDetail = { onInstall(mod) },
                )
            }

            if (isLoading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        PixelSpinner()
                    }
                }
            } else if (contentPacks.isEmpty()) {
                // 검색이 끝났는데 결과가 0개 — 진짜 검색결과가 없는 건지, 네트워크/파싱 오류로
                // 조용히 실패한 건지 사용자가 구분할 수 있게 표시한다(예전엔 그냥 빈 화면이었음).
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PixelIconImage(if (searchError != null) PixelIcon.Signal else PixelIcon.Search, 36.dp)
                        if (searchError != null) {
                            Text(stringResource(R.string.load_failed), color = Red, fontWeight = FontWeight.Bold)
                            Text(searchError, color = TextSub, fontSize = 11.sp, textAlign = TextAlign.Center)
                        } else {
                            Text(stringResource(R.string.no_search_results), color = TextSub)
                        }
                    }
                }
            }
        }
    }

    // 설치/다운로드 중에는 무엇을, 어디까지, 얼마나 빠르게 받는지 한 곳에 모아 보여준다.
    if (isInstalling) DownloadProgressDialog(statusMessage, progress)
}

@Composable
private fun FilterRow(content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
    Arrangement.spacedBy(6.dp),
    Alignment.CenterVertically,
    content,
)

@Composable
private fun FilterDivider() = Box(Modifier.padding(horizontal = 2.dp).size(2.dp, 20.dp).background(BgBorder))

@Composable
private fun SourceChip(source: ContentSource, selected: Boolean, onClick: () -> Unit) = Row(
    Modifier
        .height(36.dp)
        .pixelBox(PixelBox.stone(selected))
        .selectable(selected, role = Role.Tab, onClick = onClick)
        .padding(horizontal = 12.dp),
    Arrangement.spacedBy(6.dp),
    Alignment.CenterVertically,
) {
    Image(
        painterResource(if (source.prefix == "cf") R.drawable.img_curseforge_icon else R.drawable.img_modrith_icon),
        contentDescription = null, modifier = Modifier.size(16.dp),
    )
    Text(source.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, shadow = true)
}

@Composable
fun ContentPackItem(
    mod: ContentItem,
    isInstalling: Boolean,
    isInstalled: Boolean,
    onDetail: () -> Unit,
) {
    val tablet = isTablet()
    val compact = isCompact()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pixelBox(PixelBox.Row)
            // 설치(다운로드) 중인 카드는 탭으로 상세 진입을 막는다.
            .clickable(enabled = !isInstalling, onClick = onDetail)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 설치 중이면 콘텐츠를 흐리게 하여 비활성 상태임을 표시
        val dim = Modifier.alpha(if (isInstalling) 0.4f else 1f)
        AsyncImage(
            model = mod.logoUrl,
            contentDescription = null,
            modifier = dim.size(if (tablet) 56.dp else if (compact) 38.dp else 46.dp),
            contentScale = ContentScale.Crop
        )
        Column(modifier = dim.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = mod.name,
                color = TextMain,
                fontSize = if (tablet) 14.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mod.summary,
                color = TextSub,
                fontSize = if (tablet) 11.sp else 10.sp,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        when {
            isInstalling -> {
                PixelSpinner(size = 20.dp)
                if (!compact) Text(stringResource(R.string.installing_label), color = Flame, fontSize = 10.sp)
            }
            isInstalled -> PixelIconImage(PixelIcon.Check, 16.dp)
            else -> PixelIconImage(PixelIcon.Forward, 12.dp)
        }
    }
}

/**
 * 다운로드 진행 모달 팝업.
 *
 * 표시 정보:
 *  - 단계 메시지(statusMessage) — 예: "OptiFine 다운로드 중...", "Forge 0.x 설치 중..."
 *  - 무엇을 받는지(progress.fileName) — Activity 가 "<파일명> · 12.3 MB / 45.0 MB · 8.4 MB/s"
 *    형태로 합성해 넘긴다. 여기서 ' · ' 로 쪼개 파일명과 상세(크기/속도)를 두 줄로 나눠 보여준다.
 *  - 진행률 막대 + 퍼센트
 *
 * 진행 중에는 사용자가 닫을 수 없다 — 설치가 끝나면 호출부가 자동으로 내린다.
 */
@Composable
private fun DownloadProgressDialog(statusMessage: String, progress: DownloadProgress) = PixelDialog(
    title = stringResource(R.string.downloading_label),
    onDismiss = {},
    icon = PixelIcon.Download,
    dismissable = false,
) {
    val fileName = progress.fileName.substringBefore(" · ")
    val detail = progress.fileName.substringAfter(" · ", "")

    if (statusMessage.isNotBlank()) Text(statusMessage, color = TextSub, fontSize = 11.sp)
    if (fileName.isNotBlank()) {
        Text(fileName, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (detail.isNotBlank()) Text(detail, color = Flame, fontSize = 10.sp)
    PixelProgressBar(progress.fraction)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(if (progress.total > 0) "${progress.current} / ${progress.total}" else "", color = TextSub, fontSize = 10.sp)
        Text("${progress.percent}%", color = Flame, fontSize = 10.sp)
    }
}
