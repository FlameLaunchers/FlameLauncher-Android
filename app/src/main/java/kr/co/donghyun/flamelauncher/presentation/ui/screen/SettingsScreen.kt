package kr.co.donghyun.flamelauncher.presentation.ui.screen

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.co.donghyun.flamelauncher.R
import kr.co.donghyun.flamelauncher.data.renderer.Renderer
import kr.co.donghyun.flamelauncher.data.settings.AppLocale
import kr.co.donghyun.flamelauncher.domain.model.JvmSettings
import kr.co.donghyun.flamelauncher.presentation.ui.pixel.*
import kr.co.donghyun.flamelauncher.presentation.ui.theme.Green
import kr.co.donghyun.flamelauncher.presentation.util.window.isTablet

/**
 * JVM/게임플레이 설정 화면. Clean Architecture 마이그레이션 이후: 상태(settings/saved/
 * globalRenderer)는 SettingsViewModel 이 들고 있고, 이 Composable 은 순수 UI만 담당한다
 * (예전엔 JvmSettingsManager/RendererManager 를 이 파일이 직접 호출했었음).
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    settings: JvmSettings,
    saved: Boolean,
    globalRenderer: Renderer,
    totalRamMb: Int,
    maxHeapCeilingMb: Int,
    onSettingsChange: (JvmSettings) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onGlobalRendererChange: (Renderer) -> Unit,
) {
    val context = LocalContext.current
    val tablet = isTablet()

    PixelScreen(
        title = stringResource(R.string.jvm_settings_title),
        onBack = onBack,
        trailing = {
            if (saved) {
                PixelLabel(stringResource(R.string.settings_saved_check), PixelIcon.Check, color = Green,
                    fontSize = 12.sp, maxLines = 1)
            }
            PixelButton(stringResource(R.string.initialize_button), onReset, role = PixelRole.Stone, height = 36.dp)
            PixelButton(stringResource(R.string.save_button), onSave, height = 36.dp)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (tablet) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 10.dp),
        ) {
            // 시스템 언어를 따르거나 영어·한국어로 고정한다(AppLocale 참고).
            PixelSection(
                stringResource(R.string.language_section_title),
                note = stringResource(R.string.language_section_desc),
            ) {
                val current = AppLocale.load(context)
                listOf(
                    AppLocale.SYSTEM to stringResource(R.string.language_system),
                    AppLocale.ENGLISH to "English",
                    AppLocale.KOREAN to "한국어",
                ).forEach { (locale, label) ->
                    PixelOption(label, null, selected = locale == current, onClick = {
                        AppLocale.save(context, locale)
                        // 리소스를 다시 읽어야 바뀐 언어가 보인다.
                        (context as? Activity)?.recreate()
                    })
                }
            }

            PixelSection(
                stringResource(R.string.default_renderer_label),
                note = stringResource(R.string.new_instance_default_renderer_desc) +
                        stringResource(R.string.override_per_instance_hint),
            ) {
                Renderer.selectableRenderers().forEach { r ->
                    PixelOption(
                        title = r.displayName,
                        subtitle = stringResource(r.descriptionRes),
                        selected = globalRenderer.id == r.id,
                        onClick = { onGlobalRendererChange(r) },
                        icon = r.icon,
                    )
                }
            }

            PixelSection(stringResource(R.string.screen_settings_label)) {
                PixelToggleRow(
                    icon = PixelIcon.Monitor,
                    title = stringResource(R.string.fullscreen_label),
                    subtitle = stringResource(R.string.hide_system_bars_fullscreen),
                    checked = settings.fullscreen,
                ) { onSettingsChange(settings.copy(fullscreen = it)) }
                ResolutionScaleRow(
                    percent = settings.resolutionScalePercent,
                    onPercentChange = { onSettingsChange(settings.copy(resolutionScalePercent = it)) },
                )
            }

            PixelSection(stringResource(R.string.memory_allocation_max_ram, totalRamMb)) {
                PixelSliderRow(
                    icon = PixelIcon.Memory,
                    title = stringResource(R.string.max_heap_title),
                    value = "${settings.maxHeapMb}MB",
                ) {
                    PixelSlider(
                        value = settings.maxHeapMb.toFloat(),
                        onValueChange = { onSettingsChange(settings.copy(maxHeapMb = it.toInt())) },
                        valueRange = 1024f..maxHeapCeilingMb.toFloat(),
                        steps = (maxHeapCeilingMb - 1024) / 256,
                    )
                }
            }

            PixelSection(stringResource(R.string.garbage_collector_gc_label)) {
                PixelToggleRow(
                    icon = PixelIcon.Recycle,
                    title = stringResource(R.string.gc_g1gc_use),
                    subtitle = stringResource(R.string.gc_optimized_for_large_heap),
                    checked = settings.useG1GC,
                ) { onSettingsChange(settings.copy(useG1GC = it)) }
            }

            PixelSection(stringResource(R.string.extra_jvm_args_label)) {
                PixelTextField(
                    value = settings.extraJvmArgs,
                    onValueChange = { onSettingsChange(settings.copy(extraJvmArgs = it)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (tablet) 100.dp else 70.dp),
                    singleLine = false,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
