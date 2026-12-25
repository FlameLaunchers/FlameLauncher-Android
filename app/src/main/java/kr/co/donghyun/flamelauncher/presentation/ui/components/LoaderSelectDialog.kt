package kr.co.donghyun.flamelauncher.presentation.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.presentation.util.fabric.FabricLoaderEntry
import kr.co.donghyun.flamelauncher.presentation.util.fabric.FabricMetaAPI
import kr.co.donghyun.flamelauncher.presentation.util.forge.ForgeLoaderEntry
import kr.co.donghyun.flamelauncher.presentation.util.forge.ForgeMetaAPI
import kr.co.donghyun.flamelauncher.presentation.util.forge.NeoForgeMetaAPI
import kr.co.donghyun.flamelauncher.presentation.util.window.isCompact
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

@Composable
fun LoaderSelectDialog(
    versionId: String,
    onDismiss: () -> Unit,
    onLaunchVanilla: () -> Unit,
    onLaunchFabric: (loaderVersion: String) -> Unit,
    onLaunchForge:  (forgeVersion: String) -> Unit,
    onLaunchNeoForge: (neoforgeVersion: String) -> Unit,
) {
    val context = LocalContext.current
    var choice by remember { mutableStateOf("vanilla") }

    // ─── Fabric ───
    var fabricList     by remember { mutableStateOf<List<FabricLoaderEntry>>(emptyList()) }
    var selectedLoader by remember { mutableStateOf<String?>(null) }

    // ─── Forge ───
    var forgeList     by remember { mutableStateOf<List<ForgeLoaderEntry>>(emptyList()) }
    var selectedForge by remember { mutableStateOf<String?>(null) }

    // ─── NeoForge ───
    var neoforgeList     by remember { mutableStateOf<List<ForgeLoaderEntry>>(emptyList()) }
    var selectedNeoForge by remember { mutableStateOf<String?>(null) }

    var loading by remember { mutableStateOf(false) }
    var error   by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadFabric() {
        if (fabricList.isNotEmpty() || loading) return
        loading = true; error = null
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { FabricMetaAPI().listLoaders(versionId) }
                fabricList = list
                selectedLoader = list.firstOrNull { it.loader.stable }?.loader?.version
                    ?: list.firstOrNull()?.loader?.version
            } catch (e: Exception) {
                error = e.message ?: context.getString(R.string.fabric_loader_list_load_failed)
            }
            loading = false
        }
    }

    fun loadNeoForge() {
        if (neoforgeList.isNotEmpty() || loading) return
        loading = true; error = null
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { NeoForgeMetaAPI().listLoaders(versionId) }
                if (list.isEmpty()) {
                    error = context.getString(R.string.neoforge_no_build_available, versionId)
                } else {
                    neoforgeList = list
                    selectedNeoForge = list.firstOrNull { it.recommended }?.forgeVersion
                        ?: list.firstOrNull { it.latest }?.forgeVersion
                                ?: list.first().forgeVersion
                }
            } catch (e: Exception) {
                error = e.message ?: context.getString(R.string.neoforge_loader_list_load_failed)
            }
            loading = false
        }
    }

    fun loadForge() {
        if (forgeList.isNotEmpty() || loading) return
        loading = true; error = null
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { ForgeMetaAPI().listLoaders(versionId) }
                if (list.isEmpty()) {
                    error = context.getString(R.string.forge_no_build_available, versionId)
                } else {
                    forgeList = list
                    // 기본 선택: recommended → latest → 첫 항목
                    selectedForge = list.firstOrNull { it.recommended }?.forgeVersion
                        ?: list.firstOrNull { it.latest }?.forgeVersion
                                ?: list.first().forgeVersion
                }
            } catch (e: Exception) {
                error = e.message ?: context.getString(R.string.forge_loader_list_load_failed)
            }
            loading = false
        }
    }

    val canRun = when (choice) {
        "vanilla"  -> true
        "fabric"   -> selectedLoader != null
        "forge"    -> selectedForge  != null
        "neoforge" -> selectedNeoForge != null
        else -> false
    }

    PixelDialog(
        title = stringResource(R.string.select_loader_for_version, versionId),
        onDismiss = onDismiss,
        maxWidth = 620.dp,
        scrolls = false,
        buttons = {
            PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
            PixelButton(
                text = stringResource(R.string.launch_button),
                onClick = {
                    when (choice) {
                        "vanilla"  -> onLaunchVanilla()
                        "fabric"   -> selectedLoader?.let(onLaunchFabric)
                        "forge"    -> selectedForge?.let(onLaunchForge)
                        "neoforge" -> selectedNeoForge?.let(onLaunchNeoForge)
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = canRun,
                icon = PixelIcon.Play,
            )
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LoaderTab(stringResource(R.string.vanilla_label), R.drawable.img_minecraft, choice == "vanilla") {
                choice = "vanilla"; error = null
            }
            LoaderTab("Fabric", R.drawable.img_loader_fabric, choice == "fabric") {
                choice = "fabric"; error = null; loadFabric()
            }
            LoaderTab("Forge", R.drawable.img_anvil, choice == "forge") {
                choice = "forge"; error = null; loadForge()
            }
            LoaderTab("NeoForge", R.drawable.img_loader_neoforge, choice == "neoforge") {
                choice = "neoforge"; error = null; loadNeoForge()
            }
        }

        if (choice == "vanilla") return@PixelDialog

        Text(
            stringResource(
                when (choice) {
                    "fabric" -> R.string.loader_version_label
                    "forge"  -> R.string.forge_build_label
                    else     -> R.string.neoforge_build_label
                }
            ),
            color = TextSub, fontSize = 11.sp,
        )

        val message = error
        when {
            loading -> Box(Modifier.fillMaxWidth().height(110.dp), Alignment.Center) { PixelSpinner(size = 28.dp) }
            message != null -> Row(
                Modifier.fillMaxWidth().pixelBox(PixelBox.Notice).padding(12.dp),
                Arrangement.spacedBy(10.dp),
                Alignment.CenterVertically,
            ) {
                PixelIconImage(PixelIcon.Warning, 18.dp)
                Text(message, color = TextMain, fontSize = 12.sp)
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                when (choice) {
                    "fabric" -> items(fabricList.filter { it.loader.stable }, key = { it.loader.version }) { entry ->
                        LoaderRow(entry.loader.version, "stable", selectedLoader == entry.loader.version) {
                            selectedLoader = entry.loader.version
                        }
                    }
                    // 기본은 recommended/latest 만. 둘 다 없으면 앞의 5개.
                    "forge" -> items(
                        forgeList.filter { it.recommended || it.latest }.ifEmpty { forgeList.take(5) }.reversed(),
                        key = { it.forgeVersion },
                    ) { entry ->
                        LoaderRow(entry.forgeVersion, entry.label(), selectedForge == entry.forgeVersion) {
                            selectedForge = entry.forgeVersion
                        }
                    }
                    else -> items(neoforgeList.shown(), key = { it.forgeVersion }) { entry ->
                        LoaderRow(entry.forgeVersion, entry.label(), selectedNeoForge == entry.forgeVersion) {
                            selectedNeoForge = entry.forgeVersion
                        }
                    }
                }
            }
        }
    }
}

/**
 * ⚠️ 26.x 처럼 **정식 빌드가 아직 하나도 없는** 버전이 있다. 그때 recommended 는 없고
 *    latest 하나만 남아 목록이 한 줄로 쪼그라든다 — 베타밖에 없는데 고를 게 없는 것처럼
 *    보인다. 정식이 없으면 최신 베타 5개를 그대로 보여준다.
 */
private fun List<ForgeLoaderEntry>.shown(): List<ForgeLoaderEntry> =
    if (any { it.recommended }) filter { it.recommended || it.latest } else take(5)

private fun ForgeLoaderEntry.label(): String = when {
    recommended && latest -> "recommended·latest"
    recommended -> "recommended"
    latest -> "latest"
    else -> ""
}

@Composable
private fun RowScope.LoaderTab(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // 폭이 좁으면 그림과 이름을 위아래로 쌓는다 — 옆으로 두면 "NeoForge" 가 잘린다.
    val stacked = !isTablet()
    val box = Modifier
        .weight(1f)
        .pixelBox(PixelBox.stone(selected))
        .selectable(selected, role = Role.Tab, onClick = onClick)
        .padding(horizontal = 6.dp, vertical = if (isCompact()) 7.dp else 9.dp)
    val icon = @Composable {
        Image(painterResource(iconRes), null, Modifier.size(24.dp), contentScale = ContentScale.Fit)
    }
    val name = @Composable {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 1, shadow = true, fit = true)
    }
    if (stacked) {
        Column(box, Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) { icon(); name() }
    } else {
        Row(box, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { icon(); name() }
    }
}

@Composable
private fun LoaderRow(version: String, label: String, selected: Boolean, onClick: () -> Unit) = PixelRowBody(
    icon = null,
    title = version,
    subtitle = null,
    modifier = Modifier
        .pixelBox(PixelBox.row(selected))
        .selectable(selected, role = Role.RadioButton, onClick = onClick),
) {
    if (label.isNotEmpty()) PixelTag(label, if (label == "latest") FlameAccent else TagRelease)
    if (selected) PixelIconImage(PixelIcon.Check, 14.dp)
}
