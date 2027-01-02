package com.huyzxr.originmanager

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioProgressView
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MonitorTab(
    ctrl: OriginController,
    listState: LazyListState,
    bottomPadding: Dp,
    topActions: @Composable RowScope.() -> Unit,
    onToggleHud: (Boolean) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val mv = ctrl.modelVersion
    @Suppress("UNUSED_VARIABLE")
    val lv = ctrl.langVersion
    val colors = LocalGlassColors.current
    val dark = colors.isDark
    val t = ctrl.telemetry
    val model = ctrl.model

    GlasmioPinnedListPage(
        title = I18n.t("tab_monitor"),
        listState = listState,
        bottomPadding = bottomPadding,
        verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
        actions = topActions,
    ) {
        // 1. Nhiệt độ trực tiếp (lưới 2x2)
        item(key = "mon-temps") {
            Column {
                GlasmioPreferenceGroupTitle(I18n.t("temp_card"))
                GlasmioCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TempTile(I18n.t("t_cpu"), "cpu", t?.tCpu ?: Float.NaN, false, dark, Modifier.weight(1f))
                            TempTile(I18n.t("t_gpu"), "cube.transparent", t?.tGpu ?: Float.NaN, false, dark, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TempTile(I18n.t("t_skin"), "iphone", t?.tSkin ?: Float.NaN, true, dark, Modifier.weight(1f))
                            TempTile(I18n.t("t_bat"), "battery.100", t?.tBat ?: Float.NaN, true, dark, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. Pin & công suất trực tiếp
        item(key = "mon-power") {
            val watts = t?.batWatts ?: Float.NaN
            val wCol = OriginPalette.powerColor(watts, dark, colors.secondaryContent)
            val wText = if (watts.isNaN()) "– ${I18n.watt()}" else {
                val sign = if (watts > 0.05f) "+" else if (watts < -0.05f) "−" else ""
                "$sign${HardwareModel.fmt1(abs(watts).toDouble())} ${I18n.watt()}"
            }
            val stKey = when {
                "Charging".equals(t?.batStatus, ignoreCase = true) -> "bat_charging"
                "Full".equals(t?.batStatus, ignoreCase = true) -> "bat_full"
                else -> "bat_discharging"
            }

            Column {
                GlasmioPreferenceGroupTitle(I18n.t("bat_card"))
                GlasmioCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = wText,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = wCol,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                Modifier
                                    .clip(ContinuousRoundedRectangle(12.dp))
                                    .background(wCol.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(I18n.t(stKey), style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = wCol)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PowerStatChip("battery.100", if ((t?.batCap ?: -1) >= 0) "${t!!.batCap}%" else "–", Modifier.weight(1f))
                            val ma = t?.batMa ?: 0
                            PowerStatChip("bolt.fill", "${if (ma > 0) "+" else ""}$ma mA", Modifier.weight(1f))
                            val v = t?.batVolts ?: Float.NaN
                            PowerStatChip("powerplug.fill", if (v.isNaN()) "– V" else "${HardwareModel.fmt1(v.toDouble())} V", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 3. Biểu đồ Sparkline 60 giây
        item(key = "mon-chart-temp") {
            val cCpu = OriginPalette.orange(dark)
            val cBat = OriginPalette.purple(dark)
            val valText = "${if (t == null || t.tCpu.isNaN()) "–" else "${HardwareModel.fmt1(t.tCpu.toDouble())}°"} / " +
                if (t == null || t.tBat.isNaN()) "–" else "${HardwareModel.fmt1(t.tBat.toDouble())}°"
            ChartCard(
                title = I18n.t("chart_temp"),
                valueText = valText,
                valueColor = cCpu,
                legend1 = I18n.t("legend_cpu") to cCpu,
                legend2 = I18n.t("legend_bat") to cBat,
            ) {
                GlasmioSparkline(
                    series1 = ctrl.histTempCpu.toList(),
                    series2 = ctrl.histTempBat.toList(),
                    color1 = cCpu,
                    color2 = cBat,
                    gridColor = colors.separator,
                    labelColor = colors.secondaryContent,
                    unit = "°",
                    modifier = Modifier.fillMaxWidth().height(104.dp),
                )
            }
        }

        item(key = "mon-chart-power") {
            val watts = t?.batWatts ?: Float.NaN
            val wCol = OriginPalette.powerColor(watts, dark, colors.accent)
            val wText = if (watts.isNaN()) "–" else {
                val sign = if (watts > 0.05f) "+" else if (watts < -0.05f) "−" else ""
                "$sign${HardwareModel.fmt1(abs(watts).toDouble())} ${I18n.watt()}"
            }
            ChartCard(
                title = I18n.t("chart_power"),
                valueText = wText,
                valueColor = wCol,
            ) {
                GlasmioSparkline(
                    series1 = ctrl.histPower.toList(),
                    color1 = wCol,
                    gridColor = colors.separator,
                    labelColor = colors.secondaryContent,
                    unit = I18n.watt(),
                    modifier = Modifier.fillMaxWidth().height(104.dp),
                )
            }
        }

        item(key = "mon-chart-load") {
            val cCpu = colors.accent
            val cGpu = OriginPalette.purple(dark)
            val lText = if ((t?.totalCpuLoad ?: -1) >= 0) {
                "${t!!.totalCpuLoad}%" + if (t.gpuLoadPct >= 0) " / ${t.gpuLoadPct}%" else ""
            } else "–"
            ChartCard(
                title = I18n.t("chart_load"),
                valueText = lText,
                valueColor = cCpu,
                legend1 = I18n.t("legend_cpu") to cCpu,
                legend2 = I18n.t("legend_gpu") to cGpu,
            ) {
                GlasmioSparkline(
                    series1 = ctrl.histCpuLoad.toList(),
                    series2 = ctrl.histGpuLoad.toList(),
                    color1 = cCpu,
                    color2 = cGpu,
                    gridColor = colors.separator,
                    labelColor = colors.secondaryContent,
                    fixedMin = 0f,
                    fixedMax = 100f,
                    unit = "%",
                    modifier = Modifier.fillMaxWidth().height(104.dp),
                )
            }
        }

        // 4. HUD nổi chơi game
        item(key = "mon-hud") {
            Column {
                GlasmioPreferenceGroupTitle(I18n.t("hud_title"))
                GlasmioGroupedList {
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText(I18n.t("hud_toggle"), Modifier.fillMaxWidth()) },
                        checked = ctrl.hudRunning,
                        onCheckedChange = onToggleHud,
                        showTopSeparator = false,
                        switchContentDescription = I18n.t("hud_toggle"),
                    )
                    GlasmioListRow(
                        title = I18n.t("hud_style"),
                        systemName = "rectangle.inset.filled.and.person.filled",
                        adjustment = {
                            GlasmioSegmentedControl(
                                items = listOf(0 to I18n.t("hud_compact"), 1 to I18n.t("hud_full")),
                                selected = if (ctrl.hudCompact) 0 else 1,
                                onSelected = { ctrl.setHudCompactMode(it == 0) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                    )
                }
                GlasmioGroupedTableFooter(I18n.t("hud_sub"))
            }
        }

        // 5. Thông tin thiết bị & hệ thống
        item(key = "mon-system") {
            val dev = "${Build.BRAND?.uppercase(Locale.US).orEmpty()} ${Build.MODEL}".trim()
            val ramTotal = t?.memTotalKb ?: 0L
            val ramUsed = (ramTotal - (t?.memAvailKb ?: 0L)).coerceAtLeast(0L)
            val ramPct = if (ramTotal > 0) (100.0 * ramUsed / ramTotal).roundToInt() else 0
            val ramText = if (ramTotal > 0) {
                val uGb = ramUsed / (1024.0 * 1024.0)
                val tGb = ramTotal / (1024.0 * 1024.0)
                "${HardwareModel.fmt1(uGb)} / ${HardwareModel.fmt1(tGb)} GB ($ramPct%)"
            } else "–"
            val modStr = when {
                model.modPresent -> "${model.modVer} · ${I18n.t(if (model.modKeep) "tk_game" else "tk_save")}"
                model.modOld -> "${model.modVer} (old)"
                else -> I18n.t("sys_mod_none")
            }

            Column {
                GlasmioPreferenceGroupTitle(I18n.t("sys_title"))
                GlasmioGroupedList {
                    GlasmioListRow(I18n.t("sys_device"), detail = dev, systemName = "iphone", showTopSeparator = false)
                    GlasmioListRow(I18n.t("sys_soc"), detail = model.socName.ifEmpty { Build.HARDWARE }, systemName = "cpu")
                    if (model.kernelVer.isNotEmpty()) {
                        GlasmioListRow(I18n.t("sys_kernel"), subtitle = model.kernelVer, systemName = "terminal")
                    }
                    GlasmioListRow(
                        title = I18n.t("sys_ram"),
                        detail = ramText,
                        systemName = "memorychip",
                        adjustment = {
                            GlasmioProgressView(
                                progress = ramPct / 100f,
                                progressTintColor = if (ramPct > 85) OriginPalette.orange(dark) else colors.accent,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        },
                    )
                    GlasmioListRow(
                        title = I18n.t("sys_uptime"),
                        detail = HardwareModel.fmtUptime(t?.uptimeSec ?: 0L),
                        systemName = "clock",
                    )
                    GlasmioListRow(
                        title = I18n.t("sys_module"),
                        detail = modStr,
                        systemName = "puzzlepiece.extension",
                    )
                }
            }
        }
    }
}

@Composable
private fun TempTile(label: String, symbol: String, deg: Float, skinOrBat: Boolean, dark: Boolean, modifier: Modifier) {
    val colors = LocalGlassColors.current
    val col = OriginPalette.tempColor(deg, skinOrBat, dark, colors.secondaryContent)
    Column(
        modifier
            .clip(ContinuousRoundedRectangle(15.dp))
            .background(colors.content.copy(alpha = 0.06f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SfIcon(symbol, null, size = 14.dp, tint = col)
            Text(label, style = IosTypography.caption1, color = colors.secondaryContent)
        }
        Text(
            text = if (deg.isNaN()) "–°C" else "${HardwareModel.fmt1(deg.toDouble())}°C",
            style = IosTypography.title2,
            fontWeight = FontWeight.Bold,
            color = col,
        )
    }
}

@Composable
private fun PowerStatChip(symbol: String, text: String, modifier: Modifier) {
    val colors = LocalGlassColors.current
    Row(
        modifier
            .clip(ContinuousRoundedRectangle(11.dp))
            .background(colors.content.copy(alpha = 0.06f))
            .padding(vertical = 7.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SfIcon(symbol, null, size = 12.dp, tint = colors.accent)
        Text(text, style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1)
    }
}

@Composable
private fun ChartCard(
    title: String,
    valueText: String,
    valueColor: Color,
    legend1: Pair<String, Color>? = null,
    legend2: Pair<String, Color>? = null,
    chart: @Composable () -> Unit,
) {
    val colors = LocalGlassColors.current
    GlasmioCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = IosTypography.headline, color = colors.content, modifier = Modifier.weight(1f))
                Text(valueText, style = IosTypography.subheadline, fontWeight = FontWeight.Bold, color = valueColor)
            }
            if (legend1 != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("● ${legend1.first}", style = IosTypography.caption2, fontWeight = FontWeight.SemiBold, color = legend1.second)
                    if (legend2 != null) {
                        Text("● ${legend2.first}", style = IosTypography.caption2, fontWeight = FontWeight.SemiBold, color = legend2.second)
                    }
                }
            }
            chart()
        }
    }
}
