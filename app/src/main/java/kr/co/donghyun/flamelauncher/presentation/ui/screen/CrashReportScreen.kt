package kr.co.donghyun.flamelauncher.presentation.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Flame
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextMain
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub
import kr.co.donghyun.flamelauncher.presentation.util.crash.CrashLogParser
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

@Composable
fun CrashReportScreen(
    logPath: String,
    logContent: String,
    isLoading: Boolean,
    suspects: List<CrashLogParser.SuspectMod>,
    onBack: () -> Unit,
    onToggleMod: (jarName: String, enable: Boolean) -> Unit,
) {
    val context = LocalContext.current

    // 크래시 원문 접기/펼치기 (기본 접힘)
    var rawExpanded by remember { mutableStateOf(false) }

    PixelScreen(
        title = stringResource(R.string.crash_log_title),
        onBack = onBack,
        trailing = {
            PixelButton(stringResource(R.string.copy_button), {
                copyToClipboard(context, logContent)
                Toast.makeText(context, context.getString(R.string.log_copied), Toast.LENGTH_SHORT).show()
            }, enabled = logContent.isNotEmpty(), role = PixelRole.Stone, icon = PixelIcon.Copy, height = 36.dp)
        },
    ) {
        if (isLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { PixelSpinner() }
            return@PixelScreen
        }
        if (logPath.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                Alignment.CenterHorizontally,
            ) {
                PixelIconImage(PixelIcon.Check, 36.dp)
                Text(stringResource(R.string.no_saved_crash_logs), color = TextSub)
            }
            return@PixelScreen
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet()) 20.dp else 12.dp),
            Arrangement.spacedBy(if (isTablet()) 16.dp else 10.dp),
        ) {
            if (suspects.isNotEmpty()) {
                PixelSection(
                    stringResource(R.string.possibly_problematic_mods),
                    note = stringResource(R.string.crash_log_extracted_mod_note) +
                            stringResource(R.string.retry_hint_one_by_one),
                ) {
                    suspects.forEach { mod -> SuspectRow(mod) { enable -> onToggleMod(mod.jarName, enable) } }
                }
            }

            PixelSection(stringResource(R.string.log_path_label)) {
                Text(
                    logPath, Modifier.fillMaxWidth().pixelBox(PixelBox.Slot).padding(12.dp),
                    color = TextSub, fontSize = 10.sp,
                )
            }

            Column(Modifier.fillMaxWidth().pixelBox(PixelBox.Panel)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { rawExpanded = !rawExpanded }
                        .padding(12.dp),
                    Arrangement.spacedBy(8.dp),
                    Alignment.CenterVertically,
                ) {
                    PixelSectionTitle(stringResource(R.string.crash_raw_text_label), Modifier.weight(1f))
                    Text(
                        stringResource(if (rawExpanded) R.string.collapse_arrow else R.string.expand_arrow),
                        color = Flame, fontSize = 12.sp,
                    )
                    PixelIconImage(PixelIcon.Forward, 12.dp, turns = if (rawExpanded) 3 else 1)
                }
                if (rawExpanded) {
                    Text(
                        logContent,
                        Modifier
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            .fillMaxWidth()
                            .pixelBox(PixelBox.Slot)
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                        color = TextMain, fontSize = 10.sp, softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SuspectRow(mod: CrashLogParser.SuspectMod, onToggle: (Boolean) -> Unit) {
    // 토글 가능 여부: mods 에 .jar 로 있거나(끄기 가능), .pingdisabled 로 있음(켜기 가능)
    val canToggle = mod.existsInMods || mod.currentlyDisabled
    // 현재 켜져 있는가 = mods 에 활성 jar 로 존재
    val isEnabled = mod.existsInMods && !mod.currentlyDisabled

    val state = when {
        !canToggle && mod.jarName.isEmpty() -> stringResource(R.string.log_suspect_mod_no_file)
        mod.currentlyDisabled -> stringResource(R.string.currently_off_stack_count, mod.occurrences)
        canToggle -> stringResource(R.string.stack_occurred_count, mod.occurrences)
        else -> stringResource(R.string.not_in_mods_folder)
    }
    PixelRowBody(
        icon = PixelIcon.Puzzle,
        title = mod.displayName,
        subtitle = if (mod.jarName.isEmpty()) state else "$state\n${mod.jarName}",
        modifier = Modifier
            .pixelBox(PixelBox.Notice)
            .then(if (canToggle) Modifier.pixelToggleable(isEnabled, onChange = onToggle) else Modifier),
    ) { if (canToggle) PixelSwitch(isEnabled) }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("crash log", text))
}
