package kr.co.donghyun.flamelauncher.presentation.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.renderer.CustomVulkanDriverManager
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Red
import kr.co.donghyun.flamelauncher.presentation.ui.theme.TextSub

/**
 * 커스텀 Vulkan 드라이버(Turnip 등) 가져오기/선택/삭제 대화상자.
 *
 * ⚠️ 드라이버 파일 자체는 여기서 제공하지 않는다 — 신뢰할 수 있는 출처(Mesa 공식,
 * K11MCH1/AdrenoToolsDrivers 등)에서 사용자가 직접 zip 을 받아와야 한다. 이 화면은
 * "가져오기 → 목록 → 활성 선택"만 담당한다. 잘못된/기기와 안 맞는 드라이버를 선택하면
 * 게임이 크래시할 수 있고, 그 경우 여기서 다시 "시스템 기본"으로 되돌리면 된다.
 */
@Composable
fun CustomVulkanDriverSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var drivers by remember { mutableStateOf(CustomVulkanDriverManager.listDrivers(context)) }
    var activeId by remember { mutableStateOf(CustomVulkanDriverManager.getActiveDriverId(context)) }
    var importing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        errorMsg = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomVulkanDriverManager.importDriverZip(context, uri)
            }
            importing = false
            if (result == null) {
                errorMsg = context.getString(R.string.driver_import_failed)
            } else {
                drivers = CustomVulkanDriverManager.listDrivers(context)
            }
        }
    }

    PixelDialog(
        title = stringResource(R.string.custom_vulkan_driver_title),
        onDismiss = onDismiss,
        maxWidth = 520.dp,
        buttons = {
            PixelButton(stringResource(R.string.close_button), onDismiss, Modifier.weight(1f), role = PixelRole.Stone)
            PixelButton(
                onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                modifier = Modifier.weight(1f),
                enabled = !importing,
            ) {
                if (importing) PixelSpinner(size = 18.dp)
                else PixelLabel(stringResource(R.string.import_driver_zip), PixelIcon.Download, maxLines = 1, fit = true)
            }
        },
    ) {
        Text(stringResource(R.string.custom_vulkan_driver_desc), color = TextSub, fontSize = 11.sp)

        // 시스템 기본(커스텀 드라이버 안 씀)
        PixelOption(
            title = stringResource(R.string.system_default_driver),
            subtitle = stringResource(R.string.system_default_driver_desc),
            selected = activeId == null,
            onClick = {
                CustomVulkanDriverManager.setActiveDriverId(context, null)
                activeId = null
            },
        )

        drivers.forEach { driver ->
            PixelOption(
                title = driver.displayName,
                subtitle = driver.libraryName,
                selected = activeId == driver.id,
                onClick = {
                    CustomVulkanDriverManager.setActiveDriverId(context, driver.id)
                    activeId = driver.id
                },
            ) {
                PixelIconButton(PixelIcon.Trash, stringResource(R.string.delete_button), onClick = {
                    CustomVulkanDriverManager.deleteDriver(context, driver.id)
                    drivers = CustomVulkanDriverManager.listDrivers(context)
                    if (activeId == driver.id) activeId = null
                })
            }
        }

        errorMsg?.let { Text(it, color = Red, fontSize = 12.sp) }
    }
}
