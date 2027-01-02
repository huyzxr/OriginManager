package com.huyzxr.originmanager

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableAction
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioListValuePill
import io.github.neoruaa.glasmio.ui.GlasmioProgressView
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClocksTab(
    ctrl: OriginController,
    listState: LazyListState,
    bottomPadding: Dp,
    topActions: @Composable RowScope.() -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenPicker: (PickerRequest) -> Unit,
    onRequestSaveProfile: () -> Unit,
    onRequestDeleteProfile: (String) -> Unit,
) {
    // Đọc các state version để tự động cập nhật khi đổi xung hoặc ngôn ngữ
    @Suppress("UNUSED_VARIABLE")
    val mv = ctrl.modelVersion
    @Suppress("UNUSED_VARIABLE")
    val lv = ctrl.langVersion
    val colors = LocalGlassColors.current
    val dark = colors.isDark
    val t = ctrl.telemetry
    val model = ctrl.model

    GlasmioPinnedListPage(
        title = "OriginManager",
        listState = listState,
        bottomPadding = bottomPadding,
        verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
        actions = topActions,
    ) {
        if (ctrl.rootState == 0) {
            item(key = "root-loading") {
                GlasmioGroupedList {
                    GlasmioContentUnavailableView(
                        GlasmioContentUnavailableConfiguration.loading(I18n.t("root_wait")),
                        Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
            }
            return@GlasmioPinnedListPage
        }

        if (ctrl.rootState == 2 || !ctrl.loaded) {
            item(key = "no-root") {
                GlasmioGroupedList {
                    val cfg = GlasmioContentUnavailableConfiguration.empty(
                        text = I18n.t("no_root"),
                        secondaryText = I18n.t("no_root_msg"),
                        systemName = "lock.shield",
                    ).copy(
                        button = GlasmioContentUnavailableAction(I18n.t("retry")) { ctrl.retryRoot() },
                    )
                    GlasmioContentUnavailableView(cfg, Modifier.fillMaxWidth().padding(vertical = 28.dp))
                }
            }
            return@GlasmioPinnedListPage
        }

        // 1. Mini Dashboard Card (4 nhiệt độ + công suất W + tải CPU/GPU)
        item(key = "mini-dash") {
            GlasmioCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenMonitor) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniTempPill(I18n.t("t_cpu"), t?.tCpu ?: Float.NaN, false, dark, Modifier.weight(1f))
                        MiniTempPill(I18n.t("t_gpu"), t?.tGpu ?: Float.NaN, false, dark, Modifier.weight(1f))
                        MiniTempPill(I18n.t("t_skin"), t?.tSkin ?: Float.NaN, true, dark, Modifier.weight(1f))
                        MiniTempPill(I18n.t("t_bat"), t?.tBat ?: Float.NaN, true, dark, Modifier.weight(1f))
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val watts = t?.batWatts ?: Float.NaN
                        val wCol = OriginPalette.powerColor(watts, dark, colors.secondaryContent)
                        val wStr = if (watts.isNaN()) "– ${I18n.watt()}" else {
                            val sign = if (watts > 0.05f) "+" else if (watts < -0.05f) "−" else ""
                            "$sign${HardwareModel.fmt1(abs(watts).toDouble())} ${I18n.watt()}"
                        }
                        SfIcon("bolt.fill", null, size = 14.dp, tint = wCol)
                        Text(
                            text = wStr + if ((t?.batCap ?: -1) >= 0) " (${t!!.batCap}%)" else "",
                            style = IosTypography.footnote,
                            fontWeight = FontWeight.SemiBold,
                            color = wCol,
                        )
                        val loads = buildString {
                            if ((t?.totalCpuLoad ?: -1) >= 0) append("· CPU ${t!!.totalCpuLoad}%")
                            if (model.hasGpu && (t?.gpuLoadPct ?: -1) >= 0) append(" · GPU ${t!!.gpuLoadPct}%")
                        }
                        Text(
                            text = loads.ifEmpty { I18n.t("dash_hint") },
                            style = IosTypography.caption1,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        SfIcon("chevron.right", null, size = 13.dp, tint = colors.tertiaryContent, mirrored = true)
                    }
                }
            }
        }

        // 2. Chuyển nhanh chế độ Thermal Killer (chỉ hiện khi có module v2.9.14+)
        if (model.modPresent) {
            item(key = "thermal-killer") {
                Column {
                    GlasmioPreferenceGroupTitle(I18n.t("tk_title"))
                    GlasmioGroupedList {
                        val ver = model.modVer
                        GlasmioListRow(
                            title = I18n.t("tk_title"),
                            subtitle = I18n.t(if (model.modKeep) "tk_sub_game" else "tk_sub_save", "v", ver),
                            systemName = "flame.fill",
                            showTopSeparator = false,
                            enabled = !ctrl.switchingTk,
                            adjustment = {
                                GlasmioSegmentedControl(
                                    items = listOf(
                                        0 to I18n.t("tk_game"),
                                        1 to I18n.t("tk_save"),
                                    ),
                                    selected = if (model.modKeep) 0 else 1,
                                    onSelected = { idx -> ctrl.switchThermalKiller(if (idx == 0) "game" else "save") },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !ctrl.switchingTk,
                                )
                            },
                        )
                    }
                }
            }
        }

        // 3. Cấu hình nhanh (4 Preset + Hồ sơ tự lưu)
        item(key = "presets") {
            Column {
                GlasmioPreferenceGroupTitle(I18n.t("preset_title"))
                GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip(
                                label = I18n.t("p_save"),
                                symbol = "leaf.fill",
                                tint = OriginPalette.green(dark),
                                modifier = Modifier.weight(1f),
                                onClick = { ctrl.stagePreset("save", I18n.t("p_save")) },
                            )
                            PresetChip(
                                label = I18n.t("p_smooth"),
                                symbol = "sparkles",
                                tint = colors.accent,
                                modifier = Modifier.weight(1f),
                                onClick = { ctrl.stagePreset("smooth", I18n.t("p_smooth")) },
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip(
                                label = I18n.t("p_game"),
                                symbol = "gamecontroller.fill",
                                tint = OriginPalette.purple(dark),
                                modifier = Modifier.weight(1f),
                                onClick = { ctrl.stagePreset("game", I18n.t("p_game")) },
                            )
                            PresetChip(
                                label = I18n.t("p_max"),
                                symbol = "flame.fill",
                                tint = OriginPalette.red(dark),
                                modifier = Modifier.weight(1f),
                                onClick = { ctrl.stagePreset("max", I18n.t("p_max")) },
                            )
                        }

                        // Hàng cuộn ngang hồ sơ tự lưu
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlasmioButton(
                                onClick = onRequestSaveProfile,
                                size = GlasmioButtonSize.Small,
                            ) {
                                SfIcon("plus", null, size = 12.dp, tint = colors.accent)
                                Spacer(Modifier.width(4.dp))
                                Text(I18n.t("p_save_new").replace("＋ ", ""), style = IosTypography.caption1, fontWeight = FontWeight.SemiBold)
                            }
                            ctrl.profiles.forEach { prof ->
                                Box(
                                    Modifier
                                        .clip(ContinuousRoundedRectangle(14.dp))
                                        .background(colors.content.copy(alpha = 0.08f))
                                        .combinedClickable(
                                            onClick = { ctrl.stageProfile(prof) },
                                            onLongClick = { onRequestDeleteProfile(prof.name) },
                                        )
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        SfIcon("star.fill", null, size = 11.dp, tint = OriginPalette.orange(dark))
                                        Text(prof.name, style = IosTypography.caption1, fontWeight = FontWeight.Medium, color = colors.content)
                                    }
                                }
                            }
                        }
                    }
                }
                GlasmioGroupedTableFooter(
                    if (ctrl.profiles.isNotEmpty()) "${I18n.t("preset_sub")} · ${I18n.t("p_longpress_hint")}"
                    else I18n.t("preset_sub"),
                )
            }
        }

        // 4. Các cụm CPU
        val clusterCount = model.clusters.size
        for (i in 0 until clusterCount) {
            val c = model.clusters[i]
            item(key = "cluster-${c.policy}") {
                val title = HardwareModel.clusterName(i, clusterCount, c)
                val curFreq = t?.curFreqs?.get(c.policy)
                val load = t?.clusterLoad?.get(c.policy)
                val warn = model.clusterWarning(c, i)
                val maxIdx = HardwareModel.idx(c.freqs, c.selMax)
                val minIdx = HardwareModel.idx(c.freqs, c.selMin)

                Column {
                    GlasmioPreferenceGroupTitle("$title · ${I18n.t("cpus", "x", HardwareModel.cpuRange(c.cpus))}")
                    GlasmioGroupedList {
                        // Hàng trạng thái trực tiếp (xung hiện tại + % tải + progress bar)
                        LiveFreqRow(
                            title = title,
                            subtitle = I18n.t("cpus", "x", HardwareModel.cpuRange(c.cpus)),
                            freqText = if (curFreq != null) "${HardwareModel.mhz(curFreq)} ${I18n.mhz()}" else "– ${I18n.mhz()}",
                            loadPct = load,
                            fraction = if (curFreq != null && c.hwMax > 0) (curFreq.toFloat() / c.hwMax).coerceIn(0f, 1f) else 0f,
                            accent = colors.accent,
                            dark = dark,
                            systemName = "cpu",
                        )

                        // Tối đa: Pill mở Bottom Sheet + Liquid Glass Slider
                        FreqSliderRow(
                            label = I18n.t("max"),
                            valueText = "${HardwareModel.mhz(c.selMax)} ${I18n.mhz()}",
                            index = maxIdx,
                            maxIndex = (c.freqs.size - 1).coerceAtLeast(0),
                            onIndexChange = { ctrl.setClusterMax(i, it) },
                            onPillClick = {
                                onOpenPicker(
                                    PickerRequest(
                                        title = I18n.t("pick_max", "n", title),
                                        items = c.freqs.map { "${HardwareModel.mhz(it)} ${I18n.mhz()}" },
                                        selectedIndex = maxIdx,
                                        onPick = { ctrl.setClusterMax(i, it) },
                                    ),
                                )
                            },
                        )

                        // Tối thiểu: Pill mở Bottom Sheet + Liquid Glass Slider
                        FreqSliderRow(
                            label = I18n.t("min"),
                            valueText = "${HardwareModel.mhz(c.selMin)} ${I18n.mhz()}",
                            index = minIdx,
                            maxIndex = (c.freqs.size - 1).coerceAtLeast(0),
                            onIndexChange = { ctrl.setClusterMin(i, it) },
                            onPillClick = {
                                onOpenPicker(
                                    PickerRequest(
                                        title = I18n.t("pick_min", "n", title),
                                        items = c.freqs.map { "${HardwareModel.mhz(it)} ${I18n.mhz()}" },
                                        selectedIndex = minIdx,
                                        onPick = { ctrl.setClusterMin(i, it) },
                                    ),
                                )
                            },
                        )

                        // Governor
                        if (c.govs.isNotEmpty()) {
                            GlasmioListRow(
                                title = I18n.t("governor"),
                                detail = c.selGov,
                                onClick = {
                                    val curGovIdx = c.govs.indexOf(c.selGov).coerceAtLeast(0)
                                    onOpenPicker(
                                        PickerRequest(
                                            title = I18n.t("pick_gov", "n", title),
                                            items = c.govs.toList(),
                                            selectedIndex = curGovIdx,
                                            onPick = { ctrl.setClusterGov(i, c.govs[it]) },
                                        ),
                                    )
                                },
                            )
                        }
                    }

                    if (warn > 0) {
                        WarningFooter(warn, dark)
                    }
                }
            }
        }

        // 5. GPU Adreno
        if (model.hasGpu && model.gpuFreqs.isNotEmpty()) {
            item(key = "gpu-card") {
                val sub = model.gpuModel.ifEmpty { "Adreno" }
                val gCur = t?.gpuClkMhz ?: -1L
                val gLoad = t?.gpuLoadPct?.takeIf { it >= 0 }
                val gWarn = model.gpuWarning()
                val gMaxIdx = HardwareModel.idx(model.gpuFreqs, model.selGMax)
                val gMinIdx = HardwareModel.idx(model.gpuFreqs, model.selGMin)

                Column {
                    GlasmioPreferenceGroupTitle("GPU · $sub")
                    GlasmioGroupedList {
                        LiveFreqRow(
                            title = "GPU",
                            subtitle = sub,
                            freqText = if (gCur >= 0) "$gCur ${I18n.mhz()}" else "– ${I18n.mhz()}",
                            loadPct = gLoad,
                            fraction = if (gCur >= 0 && model.gpuHwMax > 0) (gCur.toFloat() / model.gpuHwMax).coerceIn(0f, 1f) else 0f,
                            accent = OriginPalette.purple(dark),
                            dark = dark,
                            systemName = "cube.transparent",
                        )
                        FreqSliderRow(
                            label = I18n.t("max"),
                            valueText = "${model.selGMax} ${I18n.mhz()}",
                            index = gMaxIdx,
                            maxIndex = (model.gpuFreqs.size - 1).coerceAtLeast(0),
                            onIndexChange = { ctrl.setGpuMax(it) },
                            onPillClick = {
                                onOpenPicker(
                                    PickerRequest(
                                        title = I18n.t("pick_max", "n", "GPU"),
                                        items = model.gpuFreqs.map { "$it ${I18n.mhz()}" },
                                        selectedIndex = gMaxIdx,
                                        onPick = { ctrl.setGpuMax(it) },
                                    ),
                                )
                            },
                        )
                        FreqSliderRow(
                            label = I18n.t("min"),
                            valueText = "${model.selGMin} ${I18n.mhz()}",
                            index = gMinIdx,
                            maxIndex = (model.gpuFreqs.size - 1).coerceAtLeast(0),
                            onIndexChange = { ctrl.setGpuMin(it) },
                            onPillClick = {
                                onOpenPicker(
                                    PickerRequest(
                                        title = I18n.t("pick_min", "n", "GPU"),
                                        items = model.gpuFreqs.map { "$it ${I18n.mhz()}" },
                                        selectedIndex = gMinIdx,
                                        onPick = { ctrl.setGpuMin(it) },
                                    ),
                                )
                            },
                        )
                    }
                    if (gWarn > 0) {
                        WarningFooter(gWarn, dark)
                    }
                }
            }
        }

        // 6. Bus bộ nhớ
        if (model.bus.isNotEmpty()) {
            item(key = "bus-card") {
                Column {
                    GlasmioPreferenceGroupTitle(I18n.t("bus_title"))
                    GlasmioGroupedList {
                        var first = true
                        for (name in HardwareModel.BUSES) {
                            val b = model.bus[name] ?: continue
                            val cur = t?.busCur?.get(name)
                            val frac = if (cur != null && b[1] > 0) (cur.toFloat() / b[1]).coerceIn(0f, 1f) else 0f
                            GlasmioListRow(
                                title = I18n.t("bus_$name"),
                                detail = if (cur != null) "${HardwareModel.mhz(cur)} / ${HardwareModel.mhz(b[1])} ${I18n.mhz()}"
                                else "– / ${HardwareModel.mhz(b[1])} ${I18n.mhz()}",
                                showTopSeparator = !first,
                                adjustment = {
                                    GlasmioProgressView(
                                        progress = frac,
                                        progressTintColor = colors.accent,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                },
                            )
                            first = false
                        }
                        val locked = if (model.modPresent) model.busLock else model.allBusBoosted()
                        GlasmioListRow(
                            title = I18n.t("bus_lock"),
                            subtitle = I18n.t(if (model.modPresent) "bus_lock_mod" else "bus_lock_nomod"),
                            enabled = !ctrl.togglingBus,
                            trailing = {
                                GlasmioSwitch(
                                    checked = locked,
                                    onCheckedChange = { ctrl.setBusLock(it) },
                                    enabled = !ctrl.togglingBus,
                                )
                            },
                        )
                    }
                }
            }
        }

        // 7. Hành động Mặc định / Áp dụng ở cuối trang + ghi chú module
        item(key = "bottom-actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlasmioButton(
                        onClick = { ctrl.apply(defaults = true) },
                        enabled = !ctrl.applying,
                        size = GlasmioButtonSize.Large,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(I18n.t("b_default"), fontWeight = FontWeight.SemiBold)
                    }
                    GlasmioButton(
                        onClick = { ctrl.apply(defaults = false) },
                        loading = ctrl.applying,
                        enabled = !ctrl.applying,
                        emphasis = GlassEmphasis.Prominent,
                        size = GlasmioButtonSize.Large,
                        modifier = Modifier.weight(1.35f),
                    ) {
                        Text(I18n.t(if (model.isDirty()) "b_apply_dirty" else "b_apply"), fontWeight = FontWeight.SemiBold)
                    }
                }
                val note = when {
                    model.modOld -> I18n.t("note_old", "v", model.modVer.ifEmpty { "?" })
                    model.modPresent && model.modKeep -> I18n.t("note_keep")
                    model.modPresent -> I18n.t("note_save")
                    else -> I18n.t("note_nomod")
                }
                GlasmioGroupedTableFooter(note)
            }
        }
    }
}

@Composable
private fun MiniTempPill(label: String, deg: Float, skinOrBat: Boolean, dark: Boolean, modifier: Modifier) {
    val colors = LocalGlassColors.current
    val col = OriginPalette.tempColor(deg, skinOrBat, dark, colors.secondaryContent)
    Column(
        modifier
            .clip(ContinuousRoundedRectangle(13.dp))
            .background(colors.content.copy(alpha = 0.06f))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = IosTypography.caption2, color = colors.secondaryContent, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (deg.isNaN()) "–°" else "${HardwareModel.fmt1(deg.toDouble())}°",
            style = IosTypography.subheadline,
            fontWeight = FontWeight.Bold,
            color = col,
            maxLines = 1,
        )
    }
}

@Composable
private fun PresetChip(label: String, symbol: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalGlassColors.current
    val cleanLabel = label.replace(Regex("^[^\\p{L}\\p{N}]+\\s*"), "")
    Box(
        modifier
            .clip(ContinuousRoundedRectangle(14.dp))
            .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SfIcon(symbol, null, size = 15.dp, tint = tint)
            Text(
                text = cleanLabel,
                style = IosTypography.subheadline,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveFreqRow(
    title: String,
    subtitle: String,
    freqText: String,
    loadPct: Int?,
    fraction: Float,
    accent: Color,
    dark: Boolean,
    systemName: String,
) {
    val colors = LocalGlassColors.current
    val barColor = if (fraction > 0.85f) OriginPalette.orange(dark) else accent
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SfIcon(systemName, null, size = 20.dp, tint = accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = IosTypography.headline, color = colors.content)
                Text(subtitle, style = IosTypography.caption1, color = colors.secondaryContent)
            }
            if (loadPct != null) {
                val lc = OriginPalette.loadColor(loadPct, dark, accent)
                Box(
                    Modifier
                        .clip(ContinuousRoundedRectangle(8.dp))
                        .background(lc.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text("$loadPct%", style = IosTypography.caption2, fontWeight = FontWeight.Bold, color = lc)
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(freqText, style = IosTypography.headline, fontWeight = FontWeight.Bold, color = accent)
        }
        Spacer(Modifier.height(10.dp))
        GlasmioProgressView(progress = fraction, progressTintColor = barColor)
    }
}

@Composable
private fun FreqSliderRow(
    label: String,
    valueText: String,
    index: Int,
    maxIndex: Int,
    onIndexChange: (Int) -> Unit,
    onPillClick: () -> Unit,
) {
    val colors = LocalGlassColors.current
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp)
                .height(0.5.dp)
                .background(colors.separator),
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = IosTypography.body, color = colors.content, modifier = Modifier.weight(1f))
                GlasmioListValuePill(text = valueText, onClick = onPillClick)
            }
            if (maxIndex > 0) {
                Spacer(Modifier.height(4.dp))
                GlasmioSlider(
                    value = index.toFloat(),
                    onValueChange = { onIndexChange(it.roundToInt().coerceIn(0, maxIndex)) },
                    valueRange = 0f..maxIndex.toFloat(),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$label $valueText" },
                )
            }
        }
    }
}

@Composable
private fun WarningFooter(level: Int, dark: Boolean) {
    val col = if (level == 2) OriginPalette.red(dark) else OriginPalette.orange(dark)
    val msg = I18n.t(if (level == 2) "warn_lock_max" else "warn_high_min")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(ContinuousRoundedRectangle(14.dp))
            .background(col.copy(alpha = if (dark) 0.18f else 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SfIcon("exclamationmark.triangle.fill", null, size = 16.dp, tint = col)
        Text(
            text = msg.replace("⚠️ ", ""),
            style = IosTypography.footnote,
            fontWeight = FontWeight.Medium,
            color = col,
        )
    }
}
