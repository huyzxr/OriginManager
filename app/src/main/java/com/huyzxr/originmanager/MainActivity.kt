package com.huyzxr.originmanager

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.LocalGlasmioTopBarEffect
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.glassBackdropSource
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioAlertFieldGroup
import io.github.neoruaa.glasmio.ui.GlasmioAlertTextField
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioNavigationIcon
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioToastHost
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.neoruaa.glasmio.ui.rememberGlasmioSheetState
import io.github.neoruaa.glasmio.ui.rememberGlasmioToastHostState

class MainActivity : ComponentActivity() {
    private lateinit var ctrl: OriginController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ctrl = OriginController(applicationContext)

        val sysDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (ctrl.themeMode) {
            1 -> false
            2 -> true
            else -> sysDark
        }
        val barStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { initialDark }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (ctrl.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemDark
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
            OriginGlasmioApp(
                ctrl = ctrl,
                isDark = isDark,
                onToggleHud = ::handleHudToggle,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        ctrl.onResumeCheckHud()
        ctrl.start()
    }

    override fun onPause() {
        super.onPause()
        ctrl.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        ctrl.destroy()
    }

    private fun handleHudToggle(enable: Boolean) {
        if (enable) {
            if (!Settings.canDrawOverlays(this)) {
                ctrl.pendingHudEnable = true
                ctrl.emitToast(I18n.t("hud_perm_need"), symbol = "exclamationmark.triangle.fill")
                runCatching {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                    )
                }.onFailure {
                    ctrl.pendingHudEnable = false
                    ctrl.hudRunning = false
                }
                return
            }
            ctrl.startHud()
        } else {
            ctrl.stopHud()
        }
    }
}

@Composable
private fun OriginGlasmioApp(
    ctrl: OriginController,
    isDark: Boolean,
    onToggleHud: (Boolean) -> Unit,
) {
    val toastHost = rememberGlasmioToastHostState()
    LaunchedEffect(ctrl, toastHost) {
        ctrl.onToast = { title, sub, symbol ->
            if (symbol != null) {
                toastHost.show(title, sub) {
                    SfIcon(symbol, null, size = 22.dp, tint = LocalGlassColors.current.accent)
                }
            } else {
                toastHost.show(title, sub)
            }
        }
    }

    GlasmioTheme(
        isDark = isDark,
        appearance = GlassAppearance(
            liquidGlassEnabled = ctrl.liquidGlassEnabled,
            reduceTransparency = ctrl.reduceTransparency,
        ),
    ) {
        val colors = LocalGlassColors.current
        CompositionLocalProvider(
            LocalGlasmioTopBarEffect provides if (ctrl.progressiveBlur) {
                GlasmioTopBarEffect.ProgressiveBlur
            } else GlasmioTopBarEffect.UIKit,
        ) {
            GlasmioBackdropHost(
                sampledColor = colors.groupedBackground,
                modifier = Modifier.fillMaxSize(),
            ) {
                OriginRootShell(ctrl = ctrl, toastHost = toastHost, onToggleHud = onToggleHud)
            }
        }
    }
}

@Composable
private fun OriginRootShell(
    ctrl: OriginController,
    toastHost: io.github.neoruaa.glasmio.ui.GlasmioToastHostState,
    onToggleHud: (Boolean) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val mv = ctrl.modelVersion
    @Suppress("UNUSED_VARIABLE")
    val lv = ctrl.langVersion
    val colors = LocalGlassColors.current

    val clocksListState = rememberLazyListState()
    val monitorListState = rememberLazyListState()
    val aboutListState = rememberLazyListState()
    val activeListState = when (ctrl.activeTab) {
        OriginTab.Clocks -> clocksListState
        OriginTab.Monitor -> monitorListState
        OriginTab.About -> aboutListState
    }

    val navScrollState = rememberGlasmioNavigationScrollState(activeListState)
    val navBackdrop = rememberLayerBackdrop()

    val barStyle = glasmioNavigationBarStyle()
    val safeBottomInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
    val barMargin = glasmioNavigationBarBottomMargin(safeBottomInsets)
    val navBarHeight = safeBottomInsets.asPaddingValues().calculateBottomPadding() + barStyle.surfaceHeight + barMargin
    val showFloatingApply = ctrl.activeTab == OriginTab.Clocks && ctrl.rootState == 1 && ctrl.loaded && ctrl.model.isDirty()
    val pageBottomPadding = navBarHeight + if (showFloatingApply) 92.dp else 20.dp

    // Modal state
    var picker by remember { mutableStateOf<PickerRequest?>(null) }
    var showSaveProfile by remember { mutableStateOf(false) }
    var profileNameField by remember { mutableStateOf(TextFieldValue()) }
    var deleteProfileTarget by remember { mutableStateOf<String?>(null) }
    var langMenuOpen by remember { mutableStateOf(false) }

    val topActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        GlasmioMenu(
            expanded = langMenuOpen,
            onExpandedChange = { langMenuOpen = it },
            itemCount = I18n.LANGS.size,
            reserveCheckmarkSpace = true,
            anchor = { open ->
                GlasmioIconButton(onClick = open) {
                    SfIcon("globe", I18n.t("lang_title"), size = 19.dp)
                }
            },
        ) { backdrop, close ->
            I18n.LANGS.forEachIndexed { idx, code ->
                GlasmioMenuItem(
                    title = I18n.NAMES[idx],
                    onClick = {
                        ctrl.setLanguage(code)
                        close()
                    },
                    checked = I18n.lang == code,
                    backdrop = backdrop,
                )
            }
        }
    }

    CompositionLocalProvider(LocalBlurBackdrop provides navBackdrop) {
        Box(Modifier.fillMaxSize()) {
            // Nội dung trang (được ghi vào navBackdrop để bottom bar & modals khúc xạ thực tế)
            Box(
                Modifier
                    .fillMaxSize()
                    .nestedScroll(navScrollState.nestedScrollConnection)
                    .glassBackdropSource(navBackdrop)
                    .trackBackdropPosition(navBackdrop),
            ) {
                when (ctrl.activeTab) {
                    OriginTab.Clocks -> ClocksTab(
                        ctrl = ctrl,
                        listState = clocksListState,
                        bottomPadding = pageBottomPadding,
                        topActions = topActions,
                        onOpenMonitor = { ctrl.activeTab = OriginTab.Monitor },
                        onOpenPicker = { picker = it },
                        onRequestSaveProfile = {
                            profileNameField = TextFieldValue("")
                            showSaveProfile = true
                        },
                        onRequestDeleteProfile = { deleteProfileTarget = it },
                    )
                    OriginTab.Monitor -> MonitorTab(
                        ctrl = ctrl,
                        listState = monitorListState,
                        bottomPadding = pageBottomPadding,
                        topActions = topActions,
                        onToggleHud = onToggleHud,
                    )
                    OriginTab.About -> AboutTab(
                        ctrl = ctrl,
                        listState = aboutListState,
                        bottomPadding = pageBottomPadding,
                        topActions = topActions,
                    )
                }
            }

            // Lớp kính nổi phía dưới: Thanh Áp dụng nhanh (khi có thay đổi) + GlasmioNavigationBar
            GlasmioBackdropProvider(navBackdrop) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = showFloatingApply,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut(),
                    ) {
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 10.dp),
                            material = NavigationGlassMaterial.RegularMedium,
                            shape = ContinuousRoundedRectangle(24.dp),
                            backdrop = navBackdrop,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SfIcon("sparkles", null, size = 16.dp, tint = colors.accent)
                                Text(
                                    text = I18n.t("unsaved_hint"),
                                    style = IosTypography.footnote,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.content,
                                    modifier = Modifier.weight(1f),
                                )
                                GlasmioButton(
                                    onClick = { ctrl.discardDraft() },
                                    size = GlasmioButtonSize.Small,
                                    backdrop = navBackdrop,
                                ) {
                                    Text(I18n.t("discard"), style = IosTypography.footnote)
                                }
                                GlasmioButton(
                                    onClick = { ctrl.apply(defaults = false) },
                                    loading = ctrl.applying,
                                    emphasis = GlassEmphasis.Prominent,
                                    size = GlasmioButtonSize.Small,
                                    backdrop = navBackdrop,
                                ) {
                                    Text(I18n.t("b_apply"), style = IosTypography.footnote, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    val tabs = listOf(
                        GlasmioTabItem(OriginTab.Clocks, I18n.t("tab_clocks"), SfSymbol.ClockFilled, badge = null),
                        GlasmioTabItem(OriginTab.Monitor, I18n.t("tab_monitor"), SfSymbol.Waveform, badge = null),
                        GlasmioTabItem(OriginTab.About, I18n.t("tab_about"), SfSymbol.InfoCircle, badge = null),
                    )
                    val iconOverrides = remember {
                        mapOf<OriginTab, GlasmioNavigationIcon>(
                            OriginTab.Clocks to { m, sz, tint -> SfIcon("cpu", null, modifier = m, size = sz, tint = tint) },
                            OriginTab.Monitor to { m, sz, tint -> SfIcon("chart.xyaxis.line", null, modifier = m, size = sz, tint = tint) },
                            OriginTab.About to { m, sz, tint -> SfIcon("info.circle.fill", null, modifier = m, size = sz, tint = tint) },
                        )
                    }
                    GlasmioNavigationBar(
                        items = tabs,
                        selectedKey = ctrl.activeTab,
                        onSelected = { ctrl.activeTab = it },
                        onExpand = navScrollState::expand,
                        compactProgress = navScrollState.compactProgress,
                        compactSize = 56.dp,
                        backdrop = navBackdrop,
                        style = barStyle,
                        iconOverrides = iconOverrides,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin)
                            .padding(bottom = barMargin)
                            .glasmioNavigationScrollHint(navScrollState.scrollHintProgress)
                            .windowInsetsPadding(safeBottomInsets),
                    )
                }
            }

            // Bottom Sheet chọn nấc xung / Governor kiểu iOS 27
            val activePicker = picker
            val sheetListState = rememberLazyListState()
            LaunchedEffect(activePicker) {
                if (activePicker != null) {
                    sheetListState.scrollToItem((activePicker.selectedIndex - 2).coerceAtLeast(0))
                }
            }
            GlasmioBottomSheet(
                visible = activePicker != null,
                onDismissRequest = { picker = null },
                skipPartiallyExpanded = false,
                sheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 420.dp),
                title = activePicker?.title ?: "",
                topBarBlurProgress = rememberGlasmioHeaderScrollEdge(sheetListState, distance = 8.dp),
                topBar = {
                    GlasmioSheetTopToolbar(
                        title = activePicker?.title ?: "",
                        actions = {
                            GlasmioSheetToolbarButton(onClick = { picker = null }) {
                                SfIcon("xmark", I18n.t("cancel"))
                            }
                        },
                    )
                },
            ) {
                if (activePicker != null) {
                    val safePad = LocalGlasmioSheetContentPadding.current
                    GlasmioSheetCardList(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        state = sheetListState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = safePad.calculateTopPadding() + 8.dp,
                            bottom = safePad.calculateBottomPadding() + 20.dp,
                        ),
                    ) {
                        item {
                            GlasmioGroupedList {
                                activePicker.items.forEachIndexed { idx, label ->
                                    val selected = idx == activePicker.selectedIndex
                                    GlasmioListRow(
                                        title = label,
                                        showTopSeparator = idx > 0,
                                        showDisclosure = false,
                                        trailing = if (selected) {
                                            { SfIcon("checkmark", null, size = 16.dp, tint = colors.accent) }
                                        } else null,
                                        onClick = {
                                            activePicker.onPick(idx)
                                            picker = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AlertDialog lưu hồ sơ mới
            GlasmioAlertDialog(
                visible = showSaveProfile,
                onDismissRequest = { showSaveProfile = false },
                title = I18n.t("p_dialog_title"),
                buttons = listOf(
                    GlasmioAlertButtonSpec(I18n.t("cancel"), { showSaveProfile = false }, role = GlasmioAlertButtonRole.Cancel),
                    GlasmioAlertButtonSpec(I18n.t("save"), {
                        ctrl.saveProfile(profileNameField.text)
                        showSaveProfile = false
                    }),
                ),
            ) {
                GlasmioAlertFieldGroup {
                    GlasmioAlertTextField(
                        value = profileNameField,
                        onValueChange = { profileNameField = it },
                        placeholder = I18n.t("p_dialog_hint"),
                    )
                }
            }

            // AlertDialog xác nhận xóa hồ sơ
            val delTarget = deleteProfileTarget
            GlasmioAlertDialog(
                visible = delTarget != null,
                onDismissRequest = { deleteProfileTarget = null },
                title = I18n.t("p_delete_title", "n", delTarget ?: ""),
                message = I18n.t("p_delete_msg"),
                buttons = listOf(
                    GlasmioAlertButtonSpec(I18n.t("cancel"), { deleteProfileTarget = null }, role = GlasmioAlertButtonRole.Cancel),
                    GlasmioAlertButtonSpec(I18n.t("delete"), {
                        if (delTarget != null) ctrl.deleteProfile(delTarget)
                        deleteProfileTarget = null
                    }, role = GlasmioAlertButtonRole.Destructive),
                ),
            )

            // Toast Liquid Glass kiểu iOS
            GlasmioToastHost(toastHost)
        }
    }
}
