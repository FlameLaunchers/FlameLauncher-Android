package kr.co.donghyun.flamelauncher.presentation


import kr.co.donghyun.flamelauncher.R
import ContentPackDetailScreen
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.util.Log
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kr.co.donghyun.flamelauncher.BuildConfig
import kr.co.donghyun.flamelauncher.data.instance.InstanceManager
import kr.co.donghyun.flamelauncher.presentation.base.BaseActivity
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.screen.ContentType
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.data.jvm.isLegacyVersion
import kr.co.donghyun.flamelauncher.data.mods.ContentSource
import kr.co.donghyun.flamelauncher.data.mods.CurseForgeFile
import kr.co.donghyun.flamelauncher.data.mods.CurseForgeListResponse
import kr.co.donghyun.flamelauncher.data.mods.ModrinthVersion
import kr.co.donghyun.flamelauncher.presentation.util.mods.ModrinthAPI
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

data class ContentDetail(
    val screenshots: List<ContentScreenshot> = emptyList(),
    val description: String = "",
    val rawHtml: String = ""
)

data class ContentScreenshot(
    val thumbnailUrl: String,  // 작은 썸네일
    val fullUrl: String        // 원본
)

/** 모드 로더 종류 */
enum class ModLoader(val displayName: String, val curseForgeId: Int) {
    FABRIC("Fabric", 4),
    FORGE("Forge", 1),
    NEOFORGE("NeoForge", 6);
}

/**
 * 기존 인스턴스 요약 정보.
 * @param id 인스턴스 ID
 * @param name 표시명
 * @param gameVersion 마인크래프트 버전 (예: "1.20.1")
 * @param loader 설치된 모드 로더 (null이면 바닐라)
 */
data class InstanceSummary(
    val id: String,
    val name: String,
    val gameVersion: String,
    val loader: ModLoader?
)

/**
 * 모드/모드팩이 실제로 제공하는 (MC 버전 × 로더) 조합 한 개.
 * CurseForge files 응답에서 파일별로 뽑아 중복 제거해 만든다.
 * 사용자가 이 조합 하나를 탭하면 버전·로더를 따로 고를 필요 없이 그대로 새 인스턴스가 만들어진다.
 *
 * @param loader null이면 바닐라(로더 무관 — 텍스처/쉐이더/월드 등)
 * @param sortKey 내림차순 정렬용 비교키(major*10000 + minor*100 + patch). 최신 버전이 위로.
 */
data class VersionLoaderCombo(
    val mcVersion: String,
    val loader: ModLoader?,
    val sortKey: Int
) {
    /** 칩/리스트에 표시할 라벨. 예: "1.20.1 · Forge", "1.21.1 · Vanilla" */
    val label: String get() = "$mcVersion · ${loader?.displayName ?: "Vanilla"}"
}

/**
 * MC 버전 → 사람이 알아보기 쉬운 업데이트 이름.
 * 모르는 버전은 null (호출부에서 버전 숫자만 표시).
 */
fun mcVersionNickname(version: String): String? = when (version) {
    "1.21.8", "1.21.7", "1.21.6" -> "Chase the Skies"
    "1.21.5"                     -> "Spring to Life"
    "1.21.4"                     -> "The Garden Awakens"
    "1.21.2", "1.21.3"           -> "Bundles of Bravery"
    "1.21", "1.21.1"             -> "Tricky Trials"
    "1.20.5", "1.20.6"           -> "Armored Paws"
    "1.20.3", "1.20.4"           -> "Decorated Pots"
    "1.20.2"                     -> "Playful Update"
    "1.20", "1.20.1"             -> "Trails & Tales"
    "1.19.4"                     -> "Feature Preview"
    "1.19", "1.19.1", "1.19.2", "1.19.3" -> "The Wild Update"
    "1.18", "1.18.1", "1.18.2"   -> "Caves & Cliffs II"
    "1.17", "1.17.1"             -> "Caves & Cliffs I"
    "1.16", "1.16.1", "1.16.2", "1.16.3", "1.16.4", "1.16.5" -> "Nether Update"
    "1.15", "1.15.1", "1.15.2"   -> "Buzzy Bees"
    "1.14", "1.14.1", "1.14.2", "1.14.3", "1.14.4" -> "Village & Pillage"
    "1.13", "1.13.1", "1.13.2"   -> "Update Aquatic"
    "1.12", "1.12.1", "1.12.2"   -> "World of Color"
    else -> null
}

/**
 * Clean Architecture 마이그레이션 완료(Phase 4). 상세조회/버전-로더 감지/인스턴스 스캔은
 * ContentDetailRepositoryImpl, 다이얼로그 플로우·상태는 ContentDetailViewModel 로 이관했다.
 * 이 Activity는 UI 렌더링 + setResult()/finish() 호출(Android API라 ViewModel이 못 함)만 담당한다.
 */
@dagger.hilt.android.AndroidEntryPoint
class ContentPackDetailActivity : BaseActivity() {

    private val viewModel: kr.co.donghyun.flamelauncher.presentation.contentdetail.ContentDetailViewModel by viewModels()

    companion object {
        // "1.x" / "1.x.y" 형태만 매칭 (gameVersions 의 로더 태그와 MC 버전 구분)
        private val MC_VERSION_REGEX = Regex("""^\d+\.\d+(\.\d+)?$""")

        const val EXTRA_MOD_ID = "mod_id"
        const val EXTRA_MOD_KEY = "mod_key"            // 소스 무관 추적 키 ("cf:..","mr:..")
        const val EXTRA_SOURCE = "mod_source"          // CURSEFORGE | MODRINTH
        const val EXTRA_MOD_STRING_ID = "mod_string_id" // 소스 내 원본 id(문자열; Modrinth 용)
        const val EXTRA_MOD_NAME = "mod_name"
        const val EXTRA_MOD_SUMMARY = "mod_summary"
        const val EXTRA_MOD_LOGO = "mod_logo"
        const val EXTRA_MOD_DOWNLOADS = "mod_downloads"
        const val EXTRA_CONTENT_TYPE = "content_type"

        // 설치 결과로 전달되는 추가 정보
        const val EXTRA_TARGET_INSTANCE_ID = "target_instance_id"   // 기존 인스턴스 선택 시
        const val EXTRA_TARGET_VERSION = "target_version"           // 새 인스턴스 생성 시
        const val EXTRA_TARGET_LOADER = "target_loader"             // 새 인스턴스 생성 시 (ModLoader.name)
        const val EXTRA_TARGET_NEW_TOKEN = "target_new_token"       // 새 인스턴스 생성 시: 고유 분리 토큰(UUID8). 있으면 기존과 별개 인스턴스로 만듦
        const val EXTRA_TARGET_WORLD = "target_world"               // 데이터팩 설치 대상 월드명
        const val EXTRA_TARGET_FILE_ID = "target_file_id"           // 모드팩(CurseForge): 사용자가 고른 파일(버전) id (Int)
        const val EXTRA_TARGET_MR_VERSION_ID = "target_mr_version_id" // 모드팩(Modrinth): 사용자가 고른 버전 id (String)

        fun start(
            context: Context,
            modId: Int,
            modName: String,
            modSummary: String,
            modLogo: String?,
            modDownloads: Long,
            contentType: ContentType
        ) {
            context.startActivity(
                Intent(context, ContentPackDetailActivity::class.java).apply {
                    putExtra(EXTRA_MOD_ID, modId)
                    putExtra(EXTRA_MOD_NAME, modName)
                    putExtra(EXTRA_MOD_SUMMARY, modSummary)
                    putExtra(EXTRA_MOD_LOGO, modLogo)
                    putExtra(EXTRA_MOD_DOWNLOADS, modDownloads)
                    putExtra(EXTRA_CONTENT_TYPE, contentType.name)
                }
            )
        }
    }

    override fun onCreated() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = android.graphics.Color.TRANSPARENT
            )
        )
        val modId = intent.getIntExtra(EXTRA_MOD_ID, -1)
        val modKey = intent.getStringExtra(EXTRA_MOD_KEY) ?: ""
        val modSource = runCatching {
            ContentSource.valueOf(intent.getStringExtra(EXTRA_SOURCE) ?: ContentSource.CURSEFORGE.name)
        }.getOrDefault(ContentSource.CURSEFORGE)
        val modStringId = intent.getStringExtra(EXTRA_MOD_STRING_ID) ?: modId.toString()
        val modName = intent.getStringExtra(EXTRA_MOD_NAME) ?: ""
        val modSummary = intent.getStringExtra(EXTRA_MOD_SUMMARY) ?: ""
        val modLogo = intent.getStringExtra(EXTRA_MOD_LOGO)
        val modDownloads = intent.getLongExtra(EXTRA_MOD_DOWNLOADS, 0)
        val contentType = runCatching {
            ContentType.valueOf(intent.getStringExtra(EXTRA_CONTENT_TYPE) ?: ContentType.MODPACK.name)
        }.getOrDefault(ContentType.MODPACK)

        viewModel.initialize(modId, modKey, modSource, modStringId, modName, contentType)

        // ViewModel이 흘려보내는 결과/토스트 이벤트 구독.
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                launch {
                    viewModel.resultEvents.collect { result ->
                        val intent = when (result) {
                            is kr.co.donghyun.flamelauncher.presentation.contentdetail.DetailResult.Install -> Intent()
                                .putExtra(EXTRA_MOD_ID, result.modId)
                                .putExtra(EXTRA_MOD_KEY, result.modKey)
                                .putExtra("action", "install")
                                .apply {
                                    result.targetInstanceId?.let { putExtra(EXTRA_TARGET_INSTANCE_ID, it) }
                                    result.targetVersion?.let { putExtra(EXTRA_TARGET_VERSION, it) }
                                    result.targetLoader?.let { putExtra(EXTRA_TARGET_LOADER, it.name) }
                                    result.targetWorld?.let { putExtra(EXTRA_TARGET_WORLD, it) }
                                    result.targetFileId?.let { putExtra(EXTRA_TARGET_FILE_ID, it) }
                                    result.targetMrVersionId?.let { putExtra(EXTRA_TARGET_MR_VERSION_ID, it) }
                                    result.targetNewToken?.let { putExtra(EXTRA_TARGET_NEW_TOKEN, it) }
                                }
                            is kr.co.donghyun.flamelauncher.presentation.contentdetail.DetailResult.Launch -> Intent()
                                .putExtra(EXTRA_MOD_ID, result.modId)
                                .putExtra(EXTRA_MOD_KEY, result.modKey)
                                .putExtra("action", "launch")
                        }
                        setResult(RESULT_OK, intent)
                        finish()
                    }
                }
                launch {
                    viewModel.toastEvents.collect { message ->
                        Toast.makeText(this@ContentPackDetailActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        setContent {
            FlameLauncherTheme {
                val detail by viewModel.detail.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()
                val isInstalled by viewModel.isInstalled.collectAsState()

                Box(modifier = Modifier.fillMaxSize()) {
                    ContentPackDetailScreen(
                        modId = modId,
                        modName = modName,
                        modSummary = modSummary,
                        modLogo = modLogo,
                        modDownloads = modDownloads,
                        detail = detail,
                        isLoading = isLoading,
                        isInstalled = isInstalled,
                        contentType = contentType,
                        onBack = { finish() },
                        onInstall = { viewModel.handleInstallRequest() },
                        onLaunch = { viewModel.onLaunchRequest() },
                        onImageClick = { index -> viewModel.onImageClick(index) }
                    )

                    // 전체화면 이미지 뷰어
                    val fullscreenIndex by viewModel.fullscreenIndex.collectAsState()

                    fullscreenIndex?.let { startIndex ->
                        val screenshots = detail?.screenshots ?: emptyList()
                        Dialog(
                            onDismissRequest = { viewModel.dismissFullscreen() },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.97f))
                            ) {
                                val pagerState = rememberPagerState(
                                    initialPage = startIndex,
                                    pageCount = { screenshots.size }
                                )

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable { viewModel.dismissFullscreen() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = screenshots[page].fullUrl,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentScale = ContentScale.FillWidth
                                        )
                                    }
                                }

                                // 페이지 인디케이터
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 32.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    repeat(screenshots.size) { index ->
                                        val isSelected = pagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .size(if (isSelected) 8.dp else 6.dp)
                                                .background(
                                                    if (isSelected) Color.White
                                                    else Color.White.copy(alpha = 0.3f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 설치 타겟 선택 다이얼로그
                    val showInstallDialog by viewModel.showInstallTargetDialog.collectAsState()
                    val loaderInstances by viewModel.loaderInstances.collectAsState()
                    val supportedLoaders by viewModel.supportedLoaders.collectAsState()
                    val supportedMcVersions by viewModel.supportedMcVersions.collectAsState()
                    val supportedCombos by viewModel.supportedCombos.collectAsState()

                    if (showInstallDialog) {
                        InstallTargetDialog(
                            contentType = contentType,
                            allowVanilla = !contentType.requiresModLoader && supportedLoaders.isEmpty(),
                            supportedLoaders = supportedLoaders,
                            supportedMcVersions = supportedMcVersions,
                            supportedCombos = supportedCombos,
                            existingInstances = loaderInstances,
                            hideCreateNew = contentType == ContentType.DATAPACK,
                            onDismiss = { viewModel.dismissInstallDialog() },
                            onUseExisting = { instance -> viewModel.onUseExisting(instance) },
                            onCreateNew = { version, loader -> viewModel.onCreateNew(version, loader) }
                        )
                    }

                    // 데이터팩 월드 선택 다이얼로그
                    val showWorldDialog by viewModel.showWorldDialog.collectAsState()
                    val worldCandidates by viewModel.worldCandidates.collectAsState()
                    if (showWorldDialog) {
                        WorldSelectDialog(
                            worlds = worldCandidates,
                            onDismiss = { viewModel.dismissWorldDialog() },
                            onSelect = { world -> viewModel.onWorldSelected(world) }
                        )
                    }

                    // 모드팩 버전(파일) 선택 다이얼로그
                    val showVersionDialog by viewModel.showVersionDialog.collectAsState()
                    val versionFiles by viewModel.versionFiles.collectAsState()
                    val versionLoading by viewModel.versionLoading.collectAsState()
                    if (showVersionDialog) {
                        ModpackVersionDialog(
                            modName = modName,
                            files = versionFiles,
                            isLoading = versionLoading,
                            onDismiss = { viewModel.dismissVersionDialog() },
                            onSelect = { file -> viewModel.onVersionFileSelected(file) }
                        )
                    }

                    // Modrinth 모드팩 버전 선택 다이얼로그
                    val showMrVersionDialog by viewModel.showMrVersionDialog.collectAsState()
                    val mrVersionList by viewModel.mrVersionList.collectAsState()
                    val mrVersionLoading by viewModel.mrVersionLoading.collectAsState()
                    if (showMrVersionDialog) {
                        ModrinthVersionDialog(
                            modName = modName,
                            versions = mrVersionList,
                            isLoading = mrVersionLoading,
                            onDismiss = { viewModel.dismissMrVersionDialog() },
                            onSelect = { version -> viewModel.onMrVersionSelected(version) }
                        )
                    }
                }
            }
        }
    }
}


/**
 * 모드 설치 시 어떤 인스턴스에 설치할지 선택하는 다이얼로그.
 * - existingInstances 비어있으면 신규 생성 섹션만 노출
 * - 비어있지 않으면 두 섹션 모두 노출
 */
@Composable
private fun InstallTargetDialog(
    contentType: ContentType,
    allowVanilla: Boolean,
    supportedLoaders: Set<ModLoader>,           // ★ 추가
    supportedMcVersions: Set<String> = emptySet(),   // 데이터팩 지원 MC 버전(표기용)
    supportedCombos: List<VersionLoaderCombo> = emptyList(),   // 자동 감지된 (버전×로더) 조합
    existingInstances: List<InstanceSummary>,
    onDismiss: () -> Unit,
    onUseExisting: (InstanceSummary) -> Unit,
    onCreateNew: (version: String, loader: ModLoader?) -> Unit,
    hideCreateNew: Boolean = false,   // 데이터팩 등 — 새 인스턴스 생성 섹션 숨김(인스턴스 선택만)
) {
    // ── 로더 후보 — supportedLoaders 가 비어있으면 (감지 실패) 폴백으로 전체 ──
    val loaderOptions: List<ModLoader> = when {
        supportedLoaders.isNotEmpty() -> ModLoader.entries.filter { it in supportedLoaders }
        else -> ModLoader.entries.toList()
    }

    val supportedSingle = supportedLoaders.size == 1
    val loaderLocked = supportedSingle    // 로더가 하나뿐이면 선택 불가, 표시만

    // 자동 감지 조합이 있으면 그걸 1순위로 쓴다. (버전/로더 따로 고를 필요 X)
    // 비어있으면 = 감지 실패 → 아래 정적 폴백(수동 버전/로더 선택) 으로 떨어진다.
    val hasCombos = supportedCombos.isNotEmpty()
    var selectedCombo by remember(supportedCombos) {
        mutableStateOf(supportedCombos.firstOrNull())
    }

    // ── 정적 폴백 (조합 감지 실패 시에만 사용) ──
    val fallbackVersions = listOf("26.2", "1.21.8", "1.21.6", "1.21.5", "1.21.4", "1.21.1", "1.20.1", "1.19.4", "1.18.2", "1.16.5", "1.12.2")
    var selectedVersion by remember { mutableStateOf(fallbackVersions.first()) }
    var selectedLoader by remember {
        mutableStateOf<ModLoader?>(
            when {
                supportedSingle -> supportedLoaders.first()
                allowVanilla    -> null
                else            -> loaderOptions.firstOrNull() ?: ModLoader.FABRIC
            }
        )
    }

    PixelDialog(
        title = stringResource(R.string.install_target_select_for_type, stringResource(contentType.labelRes)),
        onDismiss = onDismiss,
        icon = contentType.icon,
        maxWidth = 620.dp,
        scrolls = false,
        buttons = {
            PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
            // 새로 만들고 설치 버튼 — 데이터팩이면 숨김(인스턴스 선택만)
            if (!hideCreateNew) {
                // 조합 모드면 selectedCombo, 폴백이면 selectedVersion/selectedLoader 사용
                PixelButton(
                    text = stringResource(R.string.create_new_and_install),
                    onClick = {
                        if (hasCombos) {
                            selectedCombo?.let { onCreateNew(it.mcVersion, it.loader) }
                        } else {
                            onCreateNew(selectedVersion, selectedLoader)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !hasCombos || selectedCombo != null,
                )
            }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // ── 안내 줄들 ──
            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        when {
                            supportedLoaders.isEmpty() && contentType.requiresModLoader ->
                                stringResource(R.string.supported_loader_info_unavailable)
                            supportedLoaders.isEmpty() ->
                                stringResource(R.string.content_loader_independent)
                            supportedSingle ->
                                stringResource(R.string.mod_loader_only_note, supportedLoaders.first().displayName)
                            else ->
                                stringResource(R.string.supported_loaders, supportedLoaders.joinToString(", ") { it.displayName })
                        },
                        color = TextSub, fontSize = 11.sp,
                    )
                    Text(
                        stringResource(
                            when {
                                hideCreateNew && existingInstances.isEmpty() -> R.string.no_installable_instances
                                hideCreateNew -> R.string.select_instance_for_datapack
                                existingInstances.isEmpty() -> R.string.no_compatible_instance_will_create
                                else -> R.string.add_to_existing_or_create_new
                            }
                        ),
                        color = TextSub, fontSize = 11.sp,
                    )
                }
            }

            // ── 기존 인스턴스 (누르면 바로 설치) ──
            if (existingInstances.isNotEmpty()) {
                item { PixelSectionTitle(stringResource(R.string.existing_instance_compat_only)) }
                items(existingInstances) { inst ->
                    PixelRowBody(
                        icon = null,
                        title = inst.name,
                        subtitle = "MC ${inst.gameVersion} · ${inst.loader?.displayName ?: "Vanilla"}",
                        modifier = Modifier.pixelBox(PixelBox.Stone).clickable { onUseExisting(inst) },
                    ) {
                        Text(stringResource(R.string.select_label), color = Flame, fontSize = 12.sp, shadow = true)
                        PixelIconImage(PixelIcon.Forward, 12.dp, shadow = true)
                    }
                }
            }

            // ── 새 인스턴스 만들기 (데이터팩이면 숨김) ──
            if (hideCreateNew) return@LazyColumn
            item { PixelSectionTitle(stringResource(R.string.create_new_instance), Modifier.padding(top = 6.dp)) }

            if (hasCombos) {
                // ── 자동 감지된 (버전 × 로더) 조합을 버전별로 그룹지어 리스트로 표시 ──
                item { Text(stringResource(R.string.compatible_version_loader_auto_detect), color = TextSub, fontSize = 11.sp) }
                // combos 는 이미 최신 버전 → 로더 순으로 정렬돼 있음
                supportedCombos.groupBy { it.mcVersion }.forEach { (version, combos) ->
                    item(key = "ver_$version") {
                        Row(
                            Modifier.padding(top = 4.dp),
                            Arrangement.spacedBy(6.dp),
                            Alignment.CenterVertically,
                        ) {
                            Text("MC $version", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            mcVersionNickname(version)?.let {
                                Text("· $it", color = TextSub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    items(combos, key = { "${it.mcVersion}_${it.loader?.name ?: "vanilla"}" }) { combo ->
                        PixelOption(
                            title = combo.loader?.displayName ?: "Vanilla",
                            subtitle = null,
                            selected = combo == selectedCombo,
                            onClick = { selectedCombo = combo },
                        )
                    }
                }
            } else {
                // ── 폴백: 조합 감지 실패 시 수동으로 버전/로더 선택 ──
                item { Text(stringResource(R.string.version_label), color = TextSub, fontSize = 11.sp) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(fallbackVersions) { v -> PixelChip(v, v == selectedVersion, { selectedVersion = v }) }
                    }
                }
                item {
                    Text(
                        stringResource(
                            when {
                                loaderLocked -> R.string.loader_for_this_mod_only
                                allowVanilla -> R.string.type_label2
                                else         -> R.string.mod_loader_label
                            }
                        ),
                        color = TextSub, fontSize = 11.sp,
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                        if (allowVanilla) {
                            PixelChip("Vanilla", selectedLoader == null, { selectedLoader = null }, Modifier.weight(1f))
                        }
                        loaderOptions.forEach { loader ->
                            PixelChip(
                                loader.displayName, loader == selectedLoader, { selectedLoader = loader },
                                Modifier.weight(1f), enabled = !loaderLocked,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 데이터팩 설치 시, 인스턴스 선택 후 그 인스턴스의 월드를 고르는 다이얼로그.
 * 월드는 saves/ 아래 level.dat 가 있는 폴더만 후보로 들어온다(호출부에서 listWorldsForInstance 로 필터).
 */
@Composable
private fun WorldSelectDialog(
    worlds: List<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) = PixelDialog(
    title = stringResource(R.string.select_world_for_datapack),
    onDismiss = onDismiss,
    icon = PixelIcon.Map,
    buttons = {
        PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
    },
) {
    Text(stringResource(R.string.datapack_installs_to_world_note), color = TextSub, fontSize = 11.sp)
    worlds.forEach { world ->
        PixelRowBody(
            PixelIcon.Map, world, null,
            Modifier.pixelBox(PixelBox.Stone).clickable { onSelect(world) },
        ) { PixelIconImage(PixelIcon.Forward, 12.dp, shadow = true) }
    }
}

/** 버전 고르기 한 줄에 쓰는 정보. CurseForge 와 Modrinth 의 모델이 달라서 여기로 모은다. */
private class VersionRow(
    val name: String,
    /** 1 = Release, 2 = Beta, 그 밖 = Alpha */
    val releaseType: Int,
    val mcVersion: String?,
    val loader: String?,
    val date: String?,
    val onSelect: () -> Unit,
)

private val MC_VERSION = Regex("""^\d+\.\d+(\.\d+)?$""")
private val LOADER_NAMES = listOf("Forge", "Fabric", "NeoForge", "Quilt")

/**
 * 모드팩 "버전(파일) 선택" 다이얼로그 — CurseForge.
 * 각 파일에 릴리스 이름 · 종류 · 타겟 MC 버전 · 모드로더 · 업로드 날짜를 보여준다.
 */
@Composable
private fun ModpackVersionDialog(
    modName: String,
    files: List<CurseForgeFile>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSelect: (CurseForgeFile) -> Unit,
) = VersionDialog(
    description = stringResource(R.string.modpack_version_pick_desc_auto, modName),
    isLoading = isLoading,
    onDismiss = onDismiss,
    rows = files.map { file ->
        VersionRow(
            name = file.displayName,
            releaseType = file.releaseType,
            mcVersion = file.gameVersions.firstOrNull { MC_VERSION.matches(it.trim()) },
            loader = file.gameVersions.firstOrNull { v -> LOADER_NAMES.any { it.equals(v, ignoreCase = true) } },
            date = formatFileDate(file.fileDate),
        ) { onSelect(file) }
    },
)

/** Modrinth 모드팩 "버전 선택" 다이얼로그. */
@Composable
private fun ModrinthVersionDialog(
    modName: String,
    versions: List<ModrinthVersion>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSelect: (ModrinthVersion) -> Unit,
) = VersionDialog(
    description = stringResource(R.string.modpack_version_pick_desc_deps, modName),
    isLoading = isLoading,
    onDismiss = onDismiss,
    rows = versions.map { version ->
        val mcVersion = version.gameVersions.firstOrNull { MC_VERSION.matches(it.trim()) }
        VersionRow(
            // 모델에 이름 필드가 없을 수 있어 primary 파일명으로 폴백
            name = version.files.firstOrNull { it.primary }?.filename
                ?: version.files.firstOrNull()?.filename
                ?: mcVersion.orEmpty(),
            releaseType = releaseTypeToInt(version.versionType),
            mcVersion = mcVersion,
            loader = version.loaders.firstOrNull()?.replaceFirstChar { it.uppercase() },
            date = formatFileDate(version.datePublished),
        ) { onSelect(version) }
    },
)

@Composable
private fun VersionDialog(
    description: String,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    rows: List<VersionRow>,
) = PixelDialog(
    title = stringResource(R.string.select_version_to_install),
    onDismiss = onDismiss,
    maxWidth = 620.dp,
    scrolls = false,
    buttons = {
        PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
    },
) {
    Text(description, color = TextSub, fontSize = 11.sp)
    when {
        isLoading -> Row(
            Modifier.fillMaxWidth().padding(vertical = 20.dp),
            Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            Alignment.CenterVertically,
        ) {
            PixelSpinner(size = 20.dp)
            Text(stringResource(R.string.loading_version_list), color = TextSub, fontSize = 12.sp)
        }
        rows.isEmpty() -> Text(
            stringResource(R.string.no_versions_to_show_retry), Modifier.padding(vertical = 16.dp),
            color = TextSub, fontSize = 12.sp,
        )
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(rows) { row -> VersionRowItem(row) }
        }
    }
}

@Composable
private fun VersionRowItem(row: VersionRow) = Column(
    Modifier
        .fillMaxWidth()
        .pixelBox(PixelBox.Stone)
        .clickable(onClick = row.onSelect)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    Arrangement.spacedBy(7.dp),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(row.name, Modifier.weight(1f), TextMain, 12.sp, FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis, shadow = true)
        // 글자색이 돌 바탕 위에 바로 놓이면 안 읽힌다 — 어두운 칸을 깐다.
        val (label, color) = when (row.releaseType) {
            1 -> "Release" to TagRelease
            2 -> "Beta" to Orange
            else -> "Alpha" to Red
        }
        PixelTag(label, color, Modifier.background(Color.Black.copy(alpha = 0.6f)))
    }
    Text(
        listOfNotNull(
            row.mcVersion?.let { "MC $it" } ?: stringResource(R.string.mc_version_unknown),
            row.loader ?: stringResource(R.string.loader_unknown),
            row.date,
        ).joinToString(" · "),
        color = FlameLight, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, shadow = true,
    )
}

/** Modrinth versionType("release"/"beta"/"alpha") → ReleaseTypeBadge 가 쓰는 Int(1/2/3) */
private fun releaseTypeToInt(versionType: String?): Int = when (versionType?.lowercase()) {
    "release" -> 1
    "beta"    -> 2
    else      -> 3   // alpha 및 미상
}

/** ISO8601("2024-03-01T12:34:56.789Z") → "2024-03-01". 파싱 실패/없으면 null. */
private fun formatFileDate(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    // 가장 흔한 형식: 앞 10자(yyyy-MM-dd)만 떼면 충분. 'T' 앞부분 사용.
    val datePart = iso.substringBefore('T').trim()
    return datePart.takeIf { Regex("""^\d{4}-\d{2}-\d{2}$""").matches(it) }
}
