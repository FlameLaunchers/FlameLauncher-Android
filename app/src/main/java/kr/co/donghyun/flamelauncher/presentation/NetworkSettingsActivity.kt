package kr.co.donghyun.flamelauncher.presentation

import android.content.Context
import android.content.Intent
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.AndroidEntryPoint
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.domain.model.HostEntry
import kr.co.donghyun.flamelauncher.domain.model.Instance
import kr.co.donghyun.flamelauncher.domain.model.ServerRow
import kr.co.donghyun.flamelauncher.presentation.base.BaseActivity
import kr.co.donghyun.flamelauncher.presentation.network.NetworkSettingsViewModel
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.*
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

@AndroidEntryPoint
class NetworkSettingsActivity : BaseActivity() {
    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, NetworkSettingsActivity::class.java))
        }
    }

    private val viewModel: NetworkSettingsViewModel by viewModels()

    override fun onCreated() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(scrim = android.graphics.Color.TRANSPARENT)
        )
        setContent {
            FlameLauncherTheme {
                val hostEntries by viewModel.hostEntries.collectAsState()
                val instances by viewModel.instances.collectAsState()
                val serverRows by viewModel.serverRows.collectAsState()

                NetworkSettingsScreen(
                    onBack = { finish() },
                    hostEntries = hostEntries,
                    instances = instances,
                    serverRows = serverRows,
                    onAddHost = { viewModel.addHostEntry(it) },
                    onUpdateHost = { old, updated -> viewModel.updateHostEntry(old, updated) },
                    onToggleHost = { viewModel.toggleHostEntry(it) },
                    onDeleteHost = { viewModel.deleteHostEntry(it) },
                    onAddServer = { id, mc, name, addr -> viewModel.addServerFavorite(id, mc, name, addr) },
                    onRemoveServer = { id, mc, addr -> viewModel.removeServerFavorite(id, mc, addr) },
                )
            }
        }
    }
}

@Composable
private fun NetworkSettingsScreen(
    onBack: () -> Unit,
    hostEntries: List<HostEntry>,
    instances: List<Instance>,
    serverRows: List<ServerRow>,
    onAddHost: (HostEntry) -> Unit,
    onUpdateHost: (HostEntry, HostEntry) -> Unit,
    onToggleHost: (HostEntry) -> Unit,
    onDeleteHost: (HostEntry) -> Unit,
    onAddServer: (instanceId: String, mcVersion: String, name: String, address: String) -> Unit,
    onRemoveServer: (instanceId: String, mcVersion: String, address: String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<HostEntry?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    PixelScreen(stringResource(R.string.network_settings_title), onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet()) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PixelSection(stringResource(R.string.how_it_works_label)) {
                Text(
                    stringResource(R.string.kr_domain_dns_hint) +
                            stringResource(R.string.hamachi_hostname_hint) +
                            stringResource(R.string.hamachi_app_required_hint),
                    color = TextSub, fontSize = 11.sp, lineHeight = 17.sp,
                )
            }

            // ── 내 서버 (멀티플레이) ──
            Column(Modifier.fillMaxWidth().pixelBox(PixelBox.Panel).padding(12.dp), Arrangement.spacedBy(8.dp)) {
                ListHeader(
                    stringResource(R.string.my_servers_count, serverRows.size),
                    stringResource(R.string.add_server_button),
                    enabled = instances.isNotEmpty(),
                ) { showServerDialog = true }
                when {
                    instances.isEmpty() -> EmptyNote(stringResource(R.string.no_instances_create_first_note))
                    serverRows.isEmpty() -> EmptyNote(stringResource(R.string.no_registered_servers))
                    else -> serverRows.forEach { row ->
                        ServerRowItem(row) { onRemoveServer(row.instanceId, row.mcVersion, row.address) }
                    }
                }
            }

            // ── 호스트 이름 ──
            Column(Modifier.fillMaxWidth().pixelBox(PixelBox.Panel).padding(12.dp), Arrangement.spacedBy(8.dp)) {
                ListHeader(
                    stringResource(R.string.host_mapping_count, hostEntries.size),
                    stringResource(R.string.add_button),
                ) { showAddDialog = true }
                if (hostEntries.isEmpty()) EmptyNote(stringResource(R.string.no_registered_hosts_note))
                hostEntries.forEach { entry ->
                    HostEntryItem(
                        entry = entry,
                        onToggle = { onToggleHost(entry) },
                        onEdit = { editingEntry = entry },
                        onDelete = { onDeleteHost(entry) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        HostEntryDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { newEntry ->
                onAddHost(newEntry)
                showAddDialog = false
            },
        )
    }
    editingEntry?.let { e ->
        HostEntryDialog(
            initial = e,
            onDismiss = { editingEntry = null },
            onSave = { updated ->
                onUpdateHost(e, updated)
                editingEntry = null
            },
        )
    }
    if (showServerDialog) {
        ServerAddDialog(
            instances = instances,
            onDismiss = { showServerDialog = false },
            onSave = { instanceId, mcVersion, name, address ->
                onAddServer(instanceId, mcVersion, name, address)
                showServerDialog = false
            },
        )
    }
}

@Composable
private fun ListHeader(title: String, action: String, enabled: Boolean = true, onAdd: () -> Unit) = Row(
    Modifier.fillMaxWidth(),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically,
) {
    PixelSectionTitle(title, Modifier.weight(1f))
    PixelButton(action, onAdd, enabled = enabled, height = 36.dp)
}

@Composable
private fun EmptyNote(text: String) = Box(
    Modifier.fillMaxWidth().pixelBox(PixelBox.Slot).padding(18.dp),
    Alignment.Center,
) {
    Text(text, color = TextSub, fontSize = 11.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
}

@Composable
private fun HostEntryItem(entry: HostEntry, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .pixelBox(PixelBox.Row)
        .clickable(role = Role.Button, onClick = onEdit)
        .padding(12.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    EntryText(
        name = entry.hostname,
        address = entry.ip,
        note = entry.note,
        enabled = entry.enabled,
        modifier = Modifier.weight(1f),
    )
    Box(Modifier.pixelToggleable(entry.enabled) { onToggle() }.padding(vertical = 8.dp)) {
        PixelSwitch(entry.enabled)
    }
    PixelIconButton(PixelIcon.Trash, stringResource(R.string.delete_button), onDelete)
}

@Composable
private fun ServerRowItem(row: ServerRow, onDelete: () -> Unit) = Row(
    Modifier.fillMaxWidth().pixelBox(PixelBox.Row).padding(12.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    EntryText(
        name = row.name,
        address = row.address,
        note = "${row.instanceName} · MC ${row.mcVersion}",
        enabled = true,
        modifier = Modifier.weight(1f),
    )
    PixelIconButton(PixelIcon.Trash, stringResource(R.string.delete_button), onDelete)
}

/** 이름 · 주소 · 덧붙임 세 줄. */
@Composable
private fun EntryText(name: String, address: String, note: String, enabled: Boolean, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(5.dp)) {
        Text(name, color = if (enabled) TextMain else TextSub, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(address, color = if (enabled) FlameAccent else TextSub, fontSize = 11.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (note.isNotBlank()) {
            Text(note, color = TextSub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

@Composable
private fun HostEntryDialog(initial: HostEntry?, onDismiss: () -> Unit, onSave: (HostEntry) -> Unit) {
    val context = LocalContext.current
    var hostname by remember { mutableStateOf(initial?.hostname ?: "") }
    var ip       by remember { mutableStateOf(initial?.ip ?: "") }
    var note     by remember { mutableStateOf(initial?.note ?: "") }
    var error    by remember { mutableStateOf<String?>(null) }

    EntryDialog(
        title = stringResource(if (initial == null) R.string.add_host else R.string.edit_host),
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val h = hostname.trim()
            val i = ip.trim()
            when {
                h.isBlank() -> error = context.getString(R.string.hostname_hint)
                i.isBlank() -> error = context.getString(R.string.ip_address_hint)
                !validateIp(i) -> error = context.getString(R.string.ipv4_format_invalid)
                !validateHost(h) -> error = context.getString(R.string.hostname_invalid_chars)
                else -> onSave(HostEntry(h, i, note.trim(), enabled = initial?.enabled ?: true))
            }
        },
    ) {
        LabeledField(stringResource(R.string.hostname_label), hostname, stringResource(R.string.hamachi_example_placeholder)) { hostname = it; error = null }
        LabeledField(stringResource(R.string.ip_address_label), ip, stringResource(R.string.ip_example_placeholder)) { ip = it; error = null }
        LabeledField(stringResource(R.string.memo_optional), note, stringResource(R.string.server_name_example_placeholder)) { note = it }
    }
}

@Composable
private fun ServerAddDialog(
    instances: List<Instance>,
    onDismiss: () -> Unit,
    onSave: (instanceId: String, mcVersion: String, name: String, address: String) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(instances.firstOrNull()) }
    var error by remember { mutableStateOf<String?>(null) }

    EntryDialog(
        title = stringResource(R.string.add_server),
        error = error,
        onDismiss = onDismiss,
        onSave = {
            val n = name.trim()
            val a = address.trim()
            val inst = selected
            when {
                a.isBlank() -> error = context.getString(R.string.address_hint)
                inst == null -> error = context.getString(R.string.select_instance_prompt)
                else -> onSave(inst.id, inst.mcVersion, n.ifBlank { a }, a)
            }
        },
    ) {
        LabeledField(stringResource(R.string.server_name_label), name, stringResource(R.string.world_name_example_placeholder)) { name = it; error = null }
        LabeledField(stringResource(R.string.address_label), address, stringResource(R.string.playit_example_placeholder)) { address = it; error = null }

        Text(stringResource(R.string.instance_to_install_label), color = TextSub, fontSize = 11.sp)
        instances.forEach { inst ->
            PixelOption(inst.name, "MC ${inst.mcVersion}", selected?.id == inst.id, { selected = inst; error = null })
        }
    }
}

@Composable
private fun EntryDialog(
    title: String,
    error: String?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
) = PixelDialog(
    title = title,
    onDismiss = onDismiss,
    maxWidth = 520.dp,
    buttons = {
        PixelButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
        PixelButton(stringResource(R.string.save_button), onSave, Modifier.weight(1f))
    },
) {
    // 내용이 길면 스크롤되므로 오류는 맨 위에 둔다 — 아래에 두면 저장을 눌러도 아무 일이 없어 보인다.
    if (error != null) PixelLabel(error, PixelIcon.Warning, color = Red, fontSize = 11.sp, maxLines = 2)
    fields()
}

@Composable
private fun LabeledField(label: String, value: String, hint: String, onChange: (String) -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = TextSub, fontSize = 11.sp)
        PixelTextField(value, onChange, Modifier.fillMaxWidth(), placeholder = hint)
    }

private fun validateIp(s: String): Boolean {
    val parts = s.split('.')
    if (parts.size != 4) return false
    return parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }
}

private fun validateHost(s: String): Boolean =
    s.isNotBlank() && s.length <= 253 &&
            s.all { c -> c.isLetterOrDigit() || c == '.' || c == '-' || c == '_' }
