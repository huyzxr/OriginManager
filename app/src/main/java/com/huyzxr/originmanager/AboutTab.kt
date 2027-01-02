package com.huyzxr.originmanager

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioPinnedListPage
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl

private val BrandGradient = listOf(Color(0xFF2D6BFF), Color(0xFF6A45FF), Color(0xFFB43CF0))

@Composable
fun AboutTab(
    ctrl: OriginController,
    listState: LazyListState,
    bottomPadding: Dp,
    topActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val langTick = ctrl.langVersion
    val colors = LocalGlassColors.current
    val uriHandler = LocalUriHandler.current
    val snap = ctrl.aboutSnapshot

    fun openUrl(url: String) {
        runCatching { uriHandler.openUri(url) }.onFailure {
            ctrl.emitToast(I18n.t("browser_fail"), symbol = "exclamationmark.triangle.fill")
        }
    }

    GlasmioPinnedListPage(
        title = I18n.t("tab_about"),
        listState = listState,
        bottomPadding = bottomPadding,
        verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing),
        actions = topActions,
    ) {
        // 1. Thẻ Tác giả GitHub kiểu hồ sơ cao cấp
        item(key = "author-card") {
            GlasmioCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { openUrl("https://github.com/${AboutRepo.OWNER}") },
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .background(Brush.linearGradient(BrandGradient)),
                    ) {
                        Text(
                            text = I18n.t("author").uppercase(I18n.locale()),
                            style = IosTypography.caption2,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 16.dp),
                        )
                    }

                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(colors.elevatedBackground)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(BrandGradient)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (snap.avatar != null) {
                                    Image(
                                        bitmap = snap.avatar,
                                        contentDescription = snap.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        AboutRepo.OWNER.first().uppercase(),
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(snap.name, style = IosTypography.title3, fontWeight = FontWeight.Bold, color = colors.content)
                                Text("@${snap.login}", style = IosTypography.subheadline, color = colors.secondaryContent)
                            }
                            GlasmioButton(
                                onClick = { openUrl("https://github.com/${AboutRepo.OWNER}") },
                                size = GlasmioButtonSize.Small,
                            ) {
                                Text(I18n.t("view_gh") + " ↗", style = IosTypography.footnote, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (snap.bio.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(snap.bio, style = IosTypography.subheadline, color = colors.content)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (snap.repos >= 0) {
                                AuthorChip("folder.fill", I18n.t("repos", "n", snap.repos))
                                AuthorChip("person.2.fill", I18n.t("followers", "n", snap.followers))
                                AuthorChip("person.badge.plus", I18n.t("following", "n", snap.following))
                            } else {
                                AuthorChip("arrow.triangle.2.circlepath", I18n.t("gh_loading"))
                            }
                        }
                    }
                }
            }
        }

        // 2. Nguồn GitHub & Cập nhật
        item(key = "source-group") {
            Column {
                GlasmioPreferenceGroupTitle(I18n.t("source"))
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = I18n.t("src_app"),
                        subtitle = snap.repoSummary,
                        systemName = "shippingbox.fill",
                        showTopSeparator = false,
                        onClick = { openUrl("https://github.com/${AboutRepo.OWNER}/${AboutRepo.REPO}") },
                    )
                    val relSub = if (snap.releaseTag != null) {
                        I18n.t("rel_line", "tag", snap.releaseTag, "date", snap.releaseDate, "v", snap.installedVersion)
                            .replace(" ·  · ", " · ")
                    } else {
                        I18n.t("rel_none", "v", snap.installedVersion)
                    }
                    GlasmioListRow(
                        title = I18n.t("src_release"),
                        subtitle = relSub,
                        detail = if (snap.hasUpdate) I18n.t("new_badge") else null,
                        systemName = "tag.fill",
                        onClick = { openUrl("https://github.com/${AboutRepo.OWNER}/${AboutRepo.REPO}/releases") },
                    )
                    GlasmioListRow(
                        title = I18n.t("src_module"),
                        subtitle = snap.moduleSummary,
                        systemName = "puzzlepiece.extension.fill",
                        onClick = { openUrl("https://github.com/${AboutRepo.OWNER}/${AboutRepo.MODULE_REPO}") },
                    )
                }
                if (snap.hasUpdate && snap.releaseTag != null && snap.releaseApkUrl != null) {
                    Spacer(Modifier.height(12.dp))
                    GlasmioButton(
                        onClick = { openUrl(snap.releaseApkUrl) },
                        emphasis = GlassEmphasis.Prominent,
                        size = GlasmioButtonSize.Large,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SfIcon("arrow.down.circle.fill", null, size = 18.dp, tint = Color.White)
                        Spacer(Modifier.size(8.dp))
                        Text(I18n.t("dl_update", "tag", snap.releaseTag), fontWeight = FontWeight.SemiBold)
                    }
                }
                val syncText = if (snap.syncedAt == 0L) I18n.t("sync_never")
                else "● " + I18n.t("sync_at", "t", ctrl.aboutRepo.formatSyncTime(snap.syncedAt))
                GlasmioGroupedTableFooter(syncText)
            }
        }

        // 3. Tùy chỉnh giao diện Glasmio Liquid Glass
        item(key = "glasmio-appearance") {
            Column {
                GlasmioPreferenceGroupTitle(I18n.t("ui_section"))
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = I18n.t("ui_theme"),
                        systemName = "circle.lefthalf.filled",
                        showTopSeparator = false,
                        adjustment = {
                            GlasmioSegmentedControl(
                                items = listOf(
                                    0 to I18n.t("ui_theme_sys"),
                                    1 to I18n.t("ui_theme_light"),
                                    2 to I18n.t("ui_theme_dark"),
                                ),
                                selected = ctrl.themeMode,
                                onSelected = { ctrl.setThemeModePref(it) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                    )
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText(I18n.t("ui_liquid"), Modifier.fillMaxWidth()) },
                        checked = ctrl.liquidGlassEnabled,
                        onCheckedChange = { ctrl.setLiquidGlassPref(it) },
                        switchContentDescription = I18n.t("ui_liquid"),
                    )
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText(I18n.t("ui_blur_bar"), Modifier.fillMaxWidth()) },
                        checked = ctrl.progressiveBlur,
                        onCheckedChange = { ctrl.setProgressiveBlurPref(it) },
                        switchContentDescription = I18n.t("ui_blur_bar"),
                    )
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText(I18n.t("ui_reduce_t"), Modifier.fillMaxWidth()) },
                        checked = ctrl.reduceTransparency,
                        onCheckedChange = { ctrl.setReduceTransparencyPref(it) },
                        switchContentDescription = I18n.t("ui_reduce_t"),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorChip(symbol: String, text: String) {
    val colors = LocalGlassColors.current
    Row(
        Modifier
            .clip(ContinuousRoundedRectangle(12.dp))
            .background(colors.content.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SfIcon(symbol, null, size = 12.dp, tint = colors.accent)
        Text(text, style = IosTypography.caption1, color = colors.content)
    }
}
