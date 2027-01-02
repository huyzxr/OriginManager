package com.huyzxr.originmanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final RootShell sh = RootShell.shared();
    private final HardwareModel model = new HardwareModel();
    private About about;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private List<HardwareModel.UserProfile> profiles = new ArrayList<>();
    private String pollCmd = "";

    private float dp;
    int cBg, cCard, cT1, cT2, cAccent, cOk, cWarn, cBad, cField, cPurple, cDivider, cNavBg;
    private int uiNightMode;

    // Khung chính
    private LinearLayout header, stickyBar, bottomNav;
    private ScrollView pageClocks, pageMonitor, pageAbout;
    private LinearLayout clocksContent, monitorContent, aboutContent;
    private TextView statusBadge, langBtn, unsavedHint;
    private Button btnDefault, btnApply;
    private final TextView[] navIcons = new TextView[3];
    private final TextView[] navLabels = new TextView[3];
    private final LinearLayout[] navItems = new LinearLayout[3];

    // View trên Tab Xung nhịp (cập nhật trực tiếp không cần rebuild UI)
    private TextView miniTCpu, miniTGpu, miniTSkin, miniTBat, miniPower, miniLoads;
    private TextView tkSub, tkBtnGame, tkBtnSave;
    private LinearLayout customProfilesRow;

    private static final class ClusterViews {
        TextView curFreq, loadBadge, maxPill, minPill, govPill, warnBanner;
        UiKit.MiniBarView bar;
        SeekBar maxBar, minBar;
    }

    private final List<ClusterViews> clusterViews = new ArrayList<>();
    private ClusterViews gpuViews;
    private final Map<String, TextView> busCurText = new HashMap<>();
    private final Map<String, UiKit.MiniBarView> busBars = new HashMap<>();
    private Switch busSwitch;

    // View trên Tab Theo dõi
    private TextView monTCpu, monTGpu, monTSkin, monTBat;
    private TextView monPowerBig, monPowerStatus, monBatCap, monBatMa, monBatVolts;
    private TextView chartTempVal, chartPowerVal, chartLoadVal;
    private SparklineView chartTemp, chartPower, chartLoad;
    private Switch hudSwitch;
    private TextView hudStyleCompact, hudStyleFull;
    private TextView sysRamVal, sysUptimeVal, sysModVal;
    private UiKit.MiniBarView sysRamBar;

    private int activeTab;       // 0 Xung nhịp, 1 Theo dõi, 2 Giới thiệu
    private int rootState;       // 0 đang xin, 1 có root, 2 không có
    private boolean resumed, loaded, busy, ticking;
    private boolean suppressSlider;
    private boolean pendingHudEnable;

    // ------------------------------------------------------------------ vòng đời

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        uiNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        I18n.init(this);
        loadColors();
        profiles = HardwareModel.loadProfiles(this);
        about = new About(this);

        buildShell();
        HudService.setListener(running -> ui.post(() -> {
            if (hudSwitch != null) {
                hudSwitch.setOnCheckedChangeListener(null);
                hudSwitch.setChecked(running);
                hudSwitch.setOnCheckedChangeListener((v, c) -> onHudToggle(c));
            }
        }));
        load();
    }

    private void loadColors() {
        cBg = getColor(R.color.bg);
        cCard = getColor(R.color.card);
        cT1 = getColor(R.color.t1);
        cT2 = getColor(R.color.t2);
        cAccent = getColor(R.color.accent);
        cOk = getColor(R.color.ok);
        cWarn = getColor(R.color.warn);
        cBad = getColor(R.color.bad);
        cField = getColor(R.color.field);
        cPurple = getColor(R.color.purple);
        cDivider = getColor(R.color.divider);
        cNavBg = getColor(R.color.nav_bg);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        int nextNight = newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (nextNight != uiNightMode) {
            recreate();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (pendingHudEnable) {
            pendingHudEnable = false;
            if (Settings.canDrawOverlays(this)) {
                startHud();
            } else if (hudSwitch != null) {
                hudSwitch.setChecked(false);
            }
        } else if (hudSwitch != null) {
            hudSwitch.setOnCheckedChangeListener(null);
            hudSwitch.setChecked(HudService.isRunning());
            hudSwitch.setOnCheckedChangeListener((v, c) -> onHudToggle(c));
        }
        startTick();
        about.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        about.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        HudService.setListener(null);
        about.destroy();
        if (!HudService.isRunning()) {
            bg.execute(sh::close);
        }
        bg.shutdown();
    }

    // ------------------------------------------------------------------ khung giao diện 3 tab

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(cBg);

        // Thanh tiêu đề cố định trên cùng
        header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(px(16), px(10), px(16), px(8));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.HORIZONTAL);
        titleBox.setGravity(Gravity.CENTER_VERTICAL);
        titleBox.addView(text("OriginManager", 23, cT1, true));

        statusBadge = text(I18n.t("root_wait"), 11, cT2, true);
        statusBadge.setBackground(roundRect(cField, 10));
        statusBadge.setPadding(px(8), px(3), px(8), px(3));
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(-2, -2);
        sbp.leftMargin = px(8);
        titleBox.addView(statusBadge, sbp);

        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

        langBtn = text("🌐 " + I18n.SHORT[I18n.idx()], 13, cAccent, true);
        langBtn.setBackground(roundRect(cCard, 16));
        langBtn.setPadding(px(12), px(7), px(12), px(7));
        langBtn.setOnClickListener(v -> pickLang());
        header.addView(langBtn);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // 3 trang cuộn độc lập
        FrameLayout pages = new FrameLayout(this);
        pageClocks = makePage();
        clocksContent = (LinearLayout) pageClocks.getChildAt(0);
        pageMonitor = makePage();
        monitorContent = (LinearLayout) pageMonitor.getChildAt(0);
        pageAbout = makePage();
        aboutContent = (LinearLayout) pageAbout.getChildAt(0);

        pages.addView(pageClocks, new FrameLayout.LayoutParams(-1, -1));
        pages.addView(pageMonitor, new FrameLayout.LayoutParams(-1, -1));
        pages.addView(pageAbout, new FrameLayout.LayoutParams(-1, -1));
        root.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));

        // Thanh Sticky Action Bar (chỉ hiện trên Tab Xung nhịp khi đã có root)
        stickyBar = new LinearLayout(this);
        stickyBar.setOrientation(LinearLayout.VERTICAL);
        stickyBar.setBackgroundColor(cNavBg);
        stickyBar.setVisibility(View.GONE);
        View topDiv = new View(this);
        topDiv.setBackgroundColor(cDivider);
        stickyBar.addView(topDiv, new LinearLayout.LayoutParams(-1, Math.max(1, px(1) / 2)));

        LinearLayout barInner = new LinearLayout(this);
        barInner.setOrientation(LinearLayout.VERTICAL);
        barInner.setPadding(px(14), px(8), px(14), px(8));

        unsavedHint = text("● " + I18n.t("unsaved_hint"), 12, cWarn, true);
        unsavedHint.setPadding(px(2), 0, 0, px(6));
        unsavedHint.setVisibility(View.GONE);
        barInner.addView(unsavedHint);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btnDefault = button(I18n.t("b_default"), false);
        btnApply = button(I18n.t("b_apply"), true);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, px(44), 1f);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, px(44), 1.35f);
        l2.leftMargin = px(10);
        btns.addView(btnDefault, l1);
        btns.addView(btnApply, l2);
        btnDefault.setOnClickListener(v -> apply(true));
        btnApply.setOnClickListener(v -> apply(false));
        barInner.addView(btns);
        stickyBar.addView(barInner);
        root.addView(stickyBar, new LinearLayout.LayoutParams(-1, -2));

        // Bottom Navigation Bar (3 Tab)
        LinearLayout navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        navWrap.setBackgroundColor(cNavBg);
        View navDiv = new View(this);
        navDiv.setBackgroundColor(cDivider);
        navWrap.addView(navDiv, new LinearLayout.LayoutParams(-1, Math.max(1, px(1) / 2)));

        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setPadding(px(10), px(6), px(10), px(6));

        String[] icons = {"⚡", "📊", "ℹ️"};
        String[] keys = {"tab_clocks", "tab_monitor", "tab_about"};
        for (int i = 0; i < 3; i++) {
            final int tabIdx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(px(6), px(5), px(6), px(5));

            TextView ic = text(icons[i], 17, cT2, false);
            TextView lb = text(I18n.t(keys[i]), 11, cT2, true);
            lb.setPadding(0, px(2), 0, 0);
            item.addView(ic);
            item.addView(lb);
            item.setOnClickListener(v -> switchTab(tabIdx));

            navIcons[i] = ic;
            navLabels[i] = lb;
            navItems[i] = item;
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
            nlp.leftMargin = px(4);
            nlp.rightMargin = px(4);
            bottomNav.addView(item, nlp);
        }
        navWrap.addView(bottomNav, new LinearLayout.LayoutParams(-1, -2));
        root.addView(navWrap, new LinearLayout.LayoutParams(-1, -2));

        // Xử lý Edge-to-edge WindowInsets chuẩn xác
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            header.setPadding(s.left + px(16), s.top + px(10), s.right + px(16), px(8));
            bottomNav.setPadding(s.left + px(10), px(6), s.right + px(10), s.bottom + px(6));
            return WindowInsets.CONSUMED;
        });

        setContentView(root);
        buildAboutTab();
        switchTab(activeTab);
    }

    private ScrollView makePage() {
        ScrollView sv = new ScrollView(this);
        sv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(px(14), px(4), px(14), px(14));
        sv.addView(ll, new FrameLayout.LayoutParams(-1, -2));
        return sv;
    }

    private void switchTab(int idx) {
        activeTab = idx;
        pageClocks.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        pageMonitor.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        pageAbout.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == idx);
            navItems[i].setBackground(sel ? roundRect(UiKit.soft(cAccent), 14) : null);
            navLabels[i].setTextColor(sel ? cAccent : cT2);
            navIcons[i].setAlpha(sel ? 1f : 0.65f);
        }
        updateStickyBar();
    }

    private void updateStickyBar() {
        boolean show = (activeTab == 0 && rootState == 1 && loaded);
        stickyBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        boolean dirty = model.isDirty();
        unsavedHint.setVisibility(dirty ? View.VISIBLE : View.GONE);
        btnApply.setText(I18n.t(dirty ? "b_apply_dirty" : "b_apply"));
        btnApply.setBackground(roundRect(dirty ? cAccent : UiKit.softStrong(cAccent), 13));
        btnApply.setTextColor(dirty ? 0xFFFFFFFF : cAccent);
    }

    // ------------------------------------------------------------------ đọc dữ liệu & vòng lặp 1s

    private void load() {
        bg.execute(() -> {
            if (!sh.open()) {
                ui.post(this::showNoRoot);
                return;
            }
            String out = sh.run(HardwareModel.READ_ALL);
            ui.post(() -> {
                if (out == null) { showNoRoot(); return; }
                model.parseStatic(out);
                pollCmd = model.buildPollCmd();
                rootState = 1;
                loaded = true;
                rebuildAllTabs();
                startTick();
            });
        });
    }

    private void startTick() {
        if (ticking || !resumed || !loaded) return;
        ticking = true;
        ui.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!resumed || !loaded) { ticking = false; return; }
            if (!busy) {
                busy = true;
                bg.execute(() -> {
                    String out = sh.run(pollCmd);
                    if (out == null) {
                        ui.post(() -> { busy = false; loaded = false; showNoRoot(); });
                        return;
                    }
                    HardwareModel.Telemetry t = model.parseTelemetry(out);
                    HudService.pushFromActivity(model, t);
                    ui.post(() -> {
                        busy = false;
                        updateLive(t);
                    });
                });
            }
            ui.postDelayed(this, 1000);
        }
    };

    // ------------------------------------------------------------------ dựng UI các tab

    private void showNoRoot() {
        rootState = 2;
        statusBadge.setText(I18n.t("no_root"));
        statusBadge.setTextColor(cBad);
        statusBadge.setBackground(roundRect(UiKit.soft(cBad), 10));
        clocksContent.removeAllViews();
        monitorContent.removeAllViews();
        updateStickyBar();

        LinearLayout card = card();
        card.addView(text(I18n.t("no_root_msg"), 15, cT1, false));
        Button retry = button(I18n.t("retry"), true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, px(46));
        lp.topMargin = px(14);
        card.addView(retry, lp);
        retry.setOnClickListener(v -> {
            rootState = 0;
            statusBadge.setText(I18n.t("root_wait"));
            statusBadge.setTextColor(cT2);
            statusBadge.setBackground(roundRect(cField, 10));
            load();
        });
        clocksContent.addView(card);
        monitorContent.addView(text(I18n.t("no_root_msg"), 14, cT2, false));
    }

    private void rebuildAllTabs() {
        statusBadge.setText(I18n.t("root_ok"));
        statusBadge.setTextColor(cOk);
        statusBadge.setBackground(roundRect(UiKit.soft(cOk), 10));

        navLabels[0].setText(I18n.t("tab_clocks"));
        navLabels[1].setText(I18n.t("tab_monitor"));
        navLabels[2].setText(I18n.t("tab_about"));
        btnDefault.setText(I18n.t("b_default"));
        unsavedHint.setText("● " + I18n.t("unsaved_hint"));

        buildClocksTab();
        buildMonitorTab();
        buildAboutTab();
        updateStickyBar();
    }

    private void buildAboutTab() {
        aboutContent.removeAllViews();
        about.addTo(aboutContent);
    }

    // ------------------------------------------------------------------ Tab 0: Xung nhịp

    private void buildClocksTab() {
        clocksContent.removeAllViews();
        clusterViews.clear();
        gpuViews = null;
        busCurText.clear();
        busBars.clear();

        // 1. Mini Dashboard Card (4 nhiệt độ + công suất W + tải CPU/GPU)
        clocksContent.addView(buildMiniDashCard());

        // 2. Thermal Killer Quick Mode Card (nếu có module v2.9.14+)
        if (model.modPresent) {
            clocksContent.addView(buildThermalKillerCard());
        }

        // 3. Presets 1 chạm + Hồ sơ tự lưu
        clocksContent.addView(buildPresetsCard());

        // 4. Các thẻ Cụm CPU
        int n = model.clusters.size();
        for (int i = 0; i < n; i++) {
            clocksContent.addView(buildClusterCard(model.clusters.get(i), i, n));
        }

        // 5. Thẻ GPU Adreno
        if (model.hasGpu && model.gpuFreqs.length > 0) {
            clocksContent.addView(buildGpuCard());
        }

        // 6. Thẻ Bus bộ nhớ
        if (!model.bus.isEmpty()) {
            clocksContent.addView(buildBusCard());
        }

        // 7. Ghi chú module
        TextView note = text(noteText(), 12, cT2, false);
        note.setPadding(px(4), px(2), px(4), px(10));
        note.setLineSpacing(0, 1.2f);
        clocksContent.addView(note);
    }

    private View buildMiniDashCard() {
        LinearLayout card = card();
        card.setPadding(px(12), px(12), px(12), px(10));
        card.setOnClickListener(v -> switchTab(1));

        LinearLayout tempRow = new LinearLayout(this);
        tempRow.setOrientation(LinearLayout.HORIZONTAL);
        miniTCpu = addMiniMetric(tempRow, I18n.t("t_cpu"));
        miniTGpu = addMiniMetric(tempRow, I18n.t("t_gpu"));
        miniTSkin = addMiniMetric(tempRow, I18n.t("t_skin"));
        miniTBat = addMiniMetric(tempRow, I18n.t("t_bat"));
        card.addView(tempRow);

        View div = new View(this);
        div.setBackgroundColor(cDivider);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, Math.max(1, px(1) / 2));
        dlp.topMargin = px(10);
        dlp.bottomMargin = px(8);
        card.addView(div, dlp);

        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setGravity(Gravity.CENTER_VERTICAL);
        miniPower = text("⚡ –", 13, cT1, true);
        bot.addView(miniPower);
        miniLoads = text("  ·  " + I18n.t("dash_hint"), 12, cT2, false);
        miniLoads.setSingleLine(true);
        bot.addView(miniLoads, new LinearLayout.LayoutParams(0, -2, 1));
        bot.addView(text("›", 18, cT2, false));
        card.addView(bot);
        return card;
    }

    private TextView addMiniMetric(LinearLayout row, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(roundRect(cField, 11));
        box.setPadding(px(4), px(6), px(4), px(6));

        TextView lb = text(label, 11, cT2, false);
        TextView val = text("–°", 15, cT1, true);
        val.setPadding(0, px(2), 0, 0);
        box.addView(lb);
        box.addView(val);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = px(3);
        lp.rightMargin = px(3);
        row.addView(box, lp);
        return val;
    }

    private View buildThermalKillerCard() {
        LinearLayout card = card();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.addView(text("🧩 " + I18n.t("tk_title"), 16, cT1, true));
        tkSub = text("", 12, cT2, false);
        tkSub.setPadding(0, px(2), 0, 0);
        top.addView(tkSub);
        card.addView(top);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(roundRect(cField, 12));
        seg.setPadding(px(4), px(4), px(4), px(4));

        tkBtnGame = segButton(I18n.t("tk_game"), v -> switchThermalKillerMode("game"));
        tkBtnSave = segButton(I18n.t("tk_save"), v -> switchThermalKillerMode("save"));
        seg.addView(tkBtnGame, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1f);
        p2.leftMargin = px(4);
        seg.addView(tkBtnSave, p2);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = px(10);
        card.addView(seg, slp);
        renderThermalKillerCard();
        return card;
    }

    private void renderThermalKillerCard() {
        if (tkSub == null) return;
        String ver = model.modVer.isEmpty() ? "" : model.modVer;
        tkSub.setText(I18n.t(model.modKeep ? "tk_sub_game" : "tk_sub_save", "v", ver));
        styleSeg(tkBtnGame, model.modKeep, cAccent);
        styleSeg(tkBtnSave, !model.modKeep, cOk);
    }

    private void switchThermalKillerMode(String mode) {
        if (tkBtnGame != null) { tkBtnGame.setEnabled(false); tkBtnSave.setEnabled(false); }
        String cmd = "sh " + HardwareModel.MODDIR + "/service.sh --profile " + mode + " 2>&1 | tail -n1";
        bg.execute(() -> {
            String out = sh.run(cmd);
            String res = out == null ? null : out.trim();
            String fresh = (res != null && res.startsWith("OK")) ? sh.run(HardwareModel.READ_ALL) : null;
            ui.post(() -> {
                if (tkBtnGame != null) { tkBtnGame.setEnabled(true); tkBtnSave.setEnabled(true); }
                if (res != null && res.startsWith("OK")) {
                    if (fresh != null) {
                        model.parseStatic(fresh);
                        pollCmd = model.buildPollCmd();
                        rebuildAllTabs();
                    } else {
                        model.modKeep = "game".equals(mode);
                        renderThermalKillerCard();
                    }
                    if ("OK_NODAEMON".equals(res)) toast(I18n.t("nodaemon"));
                    else toast(I18n.t("game".equals(mode) ? "tk_switched_game" : "tk_switched_save"));
                } else {
                    toast(I18n.t("change_fail", "e", res == null ? I18n.t("root_lost") : res));
                }
            });
        });
    }

    private View buildPresetsCard() {
        LinearLayout card = card();
        card.addView(text(I18n.t("preset_title"), 16, cT1, true));
        TextView sub = text(I18n.t("preset_sub"), 12, cT2, false);
        sub.setPadding(0, px(2), 0, px(10));
        card.addView(sub);

        // Lưới 2x2 cho 4 preset tích hợp
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(presetTile(I18n.t("p_save"), cOk, () -> applyPreset("save", I18n.t("p_save"))), tileLp(false));
        r1.addView(presetTile(I18n.t("p_smooth"), cAccent, () -> applyPreset("smooth", I18n.t("p_smooth"))), tileLp(true));
        card.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(presetTile(I18n.t("p_game"), cPurple, () -> applyPreset("game", I18n.t("p_game"))), tileLp(false));
        r2.addView(presetTile(I18n.t("p_max"), cBad, () -> applyPreset("max", I18n.t("p_max"))), tileLp(true));
        LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
        r2p.topMargin = px(8);
        card.addView(r2, r2p);

        // Thanh cuộn ngang cho Hồ sơ tự lưu + nút Lưu mới
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        customProfilesRow = new LinearLayout(this);
        customProfilesRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(customProfilesRow);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = px(10);
        card.addView(hs, hlp);
        renderCustomProfilesRow();
        return card;
    }

    private LinearLayout.LayoutParams tileLp(boolean right) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        if (right) lp.leftMargin = px(8);
        return lp;
    }

    private TextView presetTile(String label, int tint, Runnable onClick) {
        TextView tv = text(label, 14, tint, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(UiKit.strokeRect(UiKit.soft(tint), (tint & 0x00FFFFFF) | 0x44000000, Math.max(1, px(1)), px(12)));
        tv.setPadding(px(10), px(11), px(10), px(11));
        tv.setSingleLine(true);
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private void renderCustomProfilesRow() {
        if (customProfilesRow == null) return;
        customProfilesRow.removeAllViews();

        TextView addBtn = text(I18n.t("p_save_new"), 12, cAccent, true);
        addBtn.setBackground(UiKit.strokeRect(cField, (cAccent & 0x00FFFFFF) | 0x55000000, Math.max(1, px(1)), px(12)));
        addBtn.setPadding(px(11), px(7), px(11), px(7));
        addBtn.setOnClickListener(v -> promptSaveProfile());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.rightMargin = px(6);
        customProfilesRow.addView(addBtn, alp);

        for (int i = 0; i < profiles.size(); i++) {
            final int idx = i;
            HardwareModel.UserProfile p = profiles.get(i);
            TextView chip = text("⭐ " + p.name, 12, cT1, true);
            chip.setBackground(roundRect(cField, 12));
            chip.setPadding(px(11), px(7), px(11), px(7));
            chip.setOnClickListener(v -> {
                model.stageUserProfile(p);
                syncAllSlidersFromModel();
                toast(I18n.t("p_staged", "n", p.name));
            });
            chip.setOnLongClickListener(v -> {
                promptDeleteProfile(idx);
                return true;
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
            clp.rightMargin = px(6);
            customProfilesRow.addView(chip, clp);
        }
    }

    private void applyPreset(String id, String displayName) {
        model.stagePreset(id);
        syncAllSlidersFromModel();
        toast(I18n.t("p_staged", "n", displayName));
    }

    private void promptSaveProfile() {
        EditText et = new EditText(this);
        et.setHint(I18n.t("p_dialog_hint"));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setSingleLine(true);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(px(20), px(10), px(20), px(4));
        box.addView(et, new LinearLayout.LayoutParams(-1, -2));

        new AlertDialog.Builder(this)
                .setTitle(I18n.t("p_dialog_title"))
                .setView(box)
                .setNegativeButton(I18n.t("cancel"), null)
                .setPositiveButton(I18n.t("save"), (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) { toast(I18n.t("p_empty_name")); return; }
                    // Nếu trùng tên thì ghi đè
                    profiles.removeIf(p -> p.name.equalsIgnoreCase(name));
                    profiles.add(0, model.captureProfile(name));
                    HardwareModel.saveProfiles(this, profiles);
                    renderCustomProfilesRow();
                    toast(I18n.t("p_saved", "n", name));
                })
                .show();
    }

    private void promptDeleteProfile(int idx) {
        if (idx < 0 || idx >= profiles.size()) return;
        String name = profiles.get(idx).name;
        new AlertDialog.Builder(this)
                .setTitle(I18n.t("p_delete_title", "n", name))
                .setMessage(I18n.t("p_delete_msg"))
                .setNegativeButton(I18n.t("cancel"), null)
                .setPositiveButton(I18n.t("delete"), (d, w) -> {
                    profiles.remove(idx);
                    HardwareModel.saveProfiles(this, profiles);
                    renderCustomProfilesRow();
                    toast(I18n.t("p_deleted", "n", name));
                })
                .show();
    }

    private View buildClusterCard(HardwareModel.Cluster c, int idx, int total) {
        LinearLayout card = card();
        ClusterViews cv = new ClusterViews();
        clusterViews.add(cv);

        String title = HardwareModel.clusterName(idx, total, c);
        addFreqCardHeader(card, title, I18n.t("cpus", "x", HardwareModel.cpuRange(c.cpus)), cv);

        int maxIdx = Math.max(0, c.freqs.length - 1);
        int curMaxIdx = HardwareModel.idx(c.freqs, c.selMax);
        int curMinIdx = HardwareModel.idx(c.freqs, c.selMin);

        // Tối đa: Pill + Slider
        cv.maxPill = addControlHeader(card, I18n.t("max"), HardwareModel.mhz(c.selMax) + " " + I18n.mhz(), () -> {
            String[] labels = freqLabelsKhz(c.freqs);
            UiKit.showBottomSheet(this, I18n.t("pick_max", "n", title), labels, HardwareModel.idx(c.freqs, c.selMax), picked -> {
                c.selMax = c.freqs[picked];
                if (c.selMin > c.selMax) c.selMin = c.selMax;
                syncClusterViews(c, cv, idx);
                updateStickyBar();
            });
        });
        cv.maxBar = UiKit.makeSlider(this, cAccent, cField);
        cv.maxBar.setMax(maxIdx);
        cv.maxBar.setProgress(curMaxIdx);
        cv.maxBar.setOnSeekBarChangeListener(new SimpleSeek(p -> {
            if (suppressSlider || c.freqs.length == 0) return;
            c.selMax = c.freqs[p];
            if (c.selMin > c.selMax) c.selMin = c.selMax;
            syncClusterViews(c, cv, idx);
            updateStickyBar();
        }));
        card.addView(cv.maxBar, new LinearLayout.LayoutParams(-1, -2));

        // Tối thiểu: Pill + Slider
        cv.minPill = addControlHeader(card, I18n.t("min"), HardwareModel.mhz(c.selMin) + " " + I18n.mhz(), () -> {
            String[] labels = freqLabelsKhz(c.freqs);
            UiKit.showBottomSheet(this, I18n.t("pick_min", "n", title), labels, HardwareModel.idx(c.freqs, c.selMin), picked -> {
                c.selMin = c.freqs[picked];
                if (c.selMax < c.selMin) c.selMax = c.selMin;
                syncClusterViews(c, cv, idx);
                updateStickyBar();
            });
        });
        cv.minBar = UiKit.makeSlider(this, cOk, cField);
        cv.minBar.setMax(maxIdx);
        cv.minBar.setProgress(curMinIdx);
        cv.minBar.setOnSeekBarChangeListener(new SimpleSeek(p -> {
            if (suppressSlider || c.freqs.length == 0) return;
            c.selMin = c.freqs[p];
            if (c.selMax < c.selMin) c.selMax = c.selMin;
            syncClusterViews(c, cv, idx);
            updateStickyBar();
        }));
        card.addView(cv.minBar, new LinearLayout.LayoutParams(-1, -2));

        // Governor (Bottom Sheet)
        if (c.govs.length > 0) {
            cv.govPill = addControlHeader(card, I18n.t("governor"), c.selGov, () -> {
                int sel = 0;
                for (int i = 0; i < c.govs.length; i++) if (c.govs[i].equals(c.selGov)) sel = i;
                UiKit.showBottomSheet(this, I18n.t("pick_gov", "n", title), c.govs, sel, picked -> {
                    c.selGov = c.govs[picked];
                    cv.govPill.setText(c.selGov + " ▾");
                    updateStickyBar();
                });
            });
        }

        cv.warnBanner = addWarningBanner(card);
        updateWarningBanner(cv.warnBanner, model.clusterWarning(c, idx));
        return card;
    }

    private View buildGpuCard() {
        LinearLayout card = card();
        gpuViews = new ClusterViews();
        String sub = model.gpuModel.isEmpty() ? "Adreno" : model.gpuModel;
        addFreqCardHeader(card, "GPU", sub, gpuViews);

        int maxIdx = Math.max(0, model.gpuFreqs.length - 1);
        gpuViews.maxPill = addControlHeader(card, I18n.t("max"), model.selGMax + " " + I18n.mhz(), () -> {
            String[] labels = freqLabelsMhz(model.gpuFreqs);
            UiKit.showBottomSheet(this, I18n.t("pick_max", "n", "GPU"), labels, HardwareModel.idx(model.gpuFreqs, model.selGMax), picked -> {
                model.selGMax = model.gpuFreqs[picked];
                if (model.selGMin > model.selGMax) model.selGMin = model.selGMax;
                syncGpuViews();
                updateStickyBar();
            });
        });
        gpuViews.maxBar = UiKit.makeSlider(this, cPurple, cField);
        gpuViews.maxBar.setMax(maxIdx);
        gpuViews.maxBar.setProgress(HardwareModel.idx(model.gpuFreqs, model.selGMax));
        gpuViews.maxBar.setOnSeekBarChangeListener(new SimpleSeek(p -> {
            if (suppressSlider || model.gpuFreqs.length == 0) return;
            model.selGMax = model.gpuFreqs[p];
            if (model.selGMin > model.selGMax) model.selGMin = model.selGMax;
            syncGpuViews();
            updateStickyBar();
        }));
        card.addView(gpuViews.maxBar, new LinearLayout.LayoutParams(-1, -2));

        gpuViews.minPill = addControlHeader(card, I18n.t("min"), model.selGMin + " " + I18n.mhz(), () -> {
            String[] labels = freqLabelsMhz(model.gpuFreqs);
            UiKit.showBottomSheet(this, I18n.t("pick_min", "n", "GPU"), labels, HardwareModel.idx(model.gpuFreqs, model.selGMin), picked -> {
                model.selGMin = model.gpuFreqs[picked];
                if (model.selGMax < model.selGMin) model.selGMax = model.selGMin;
                syncGpuViews();
                updateStickyBar();
            });
        });
        gpuViews.minBar = UiKit.makeSlider(this, cOk, cField);
        gpuViews.minBar.setMax(maxIdx);
        gpuViews.minBar.setProgress(HardwareModel.idx(model.gpuFreqs, model.selGMin));
        gpuViews.minBar.setOnSeekBarChangeListener(new SimpleSeek(p -> {
            if (suppressSlider || model.gpuFreqs.length == 0) return;
            model.selGMin = model.gpuFreqs[p];
            if (model.selGMax < model.selGMin) model.selGMax = model.selGMin;
            syncGpuViews();
            updateStickyBar();
        }));
        card.addView(gpuViews.minBar, new LinearLayout.LayoutParams(-1, -2));

        gpuViews.warnBanner = addWarningBanner(card);
        updateWarningBanner(gpuViews.warnBanner, model.gpuWarning());
        return card;
    }

    private void addFreqCardHeader(LinearLayout card, String name, String sub, ClusterViews cv) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(text(name, 17, cT1, true));
        left.addView(text(sub, 12, cT2, false));
        h.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

        cv.loadBadge = text("–%", 11, cAccent, true);
        cv.loadBadge.setBackground(roundRect(UiKit.soft(cAccent), 8));
        cv.loadBadge.setPadding(px(7), px(3), px(7), px(3));
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-2, -2);
        lbp.rightMargin = px(8);
        h.addView(cv.loadBadge, lbp);

        cv.curFreq = text("– " + I18n.mhz(), 18, cAccent, true);
        h.addView(cv.curFreq);
        card.addView(h);

        cv.bar = new UiKit.MiniBarView(this);
        cv.bar.setColors(cField, cAccent);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, px(5));
        blp.topMargin = px(8);
        blp.bottomMargin = px(4);
        card.addView(cv.bar, blp);
    }

    private TextView addControlHeader(LinearLayout card, String label, String value, Runnable onTap) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(label, 14, cT2, false), new LinearLayout.LayoutParams(0, -2, 1));

        TextView pill = text(value + " ▾", 13, cT1, true);
        pill.setBackground(roundRect(cField, 10));
        pill.setPadding(px(12), px(6), px(12), px(6));
        pill.setOnClickListener(v -> onTap.run());
        r.addView(pill);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(8);
        card.addView(r, lp);
        return pill;
    }

    private TextView addWarningBanner(LinearLayout card) {
        TextView tv = text("", 12, cWarn, true);
        tv.setPadding(px(10), px(8), px(10), px(8));
        tv.setLineSpacing(0, 1.15f);
        tv.setVisibility(View.GONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(8);
        card.addView(tv, lp);
        return tv;
    }

    private void updateWarningBanner(TextView tv, int level) {
        if (tv == null) return;
        if (level == 0) {
            tv.setVisibility(View.GONE);
        } else if (level == 2) {
            tv.setText(I18n.t("warn_lock_max"));
            tv.setTextColor(cBad);
            tv.setBackground(roundRect(UiKit.soft(cBad), 10));
            tv.setVisibility(View.VISIBLE);
        } else {
            tv.setText(I18n.t("warn_high_min"));
            tv.setTextColor(cWarn);
            tv.setBackground(roundRect(UiKit.soft(cWarn), 10));
            tv.setVisibility(View.VISIBLE);
        }
    }

    private void syncAllSlidersFromModel() {
        for (int i = 0; i < model.clusters.size() && i < clusterViews.size(); i++) {
            syncClusterViews(model.clusters.get(i), clusterViews.get(i), i);
        }
        if (gpuViews != null) syncGpuViews();
        updateStickyBar();
    }

    private void syncClusterViews(HardwareModel.Cluster c, ClusterViews cv, int idx) {
        suppressSlider = true;
        cv.maxPill.setText(HardwareModel.mhz(c.selMax) + " " + I18n.mhz() + " ▾");
        cv.minPill.setText(HardwareModel.mhz(c.selMin) + " " + I18n.mhz() + " ▾");
        cv.maxBar.setProgress(HardwareModel.idx(c.freqs, c.selMax));
        cv.minBar.setProgress(HardwareModel.idx(c.freqs, c.selMin));
        if (cv.govPill != null) cv.govPill.setText(c.selGov + " ▾");
        updateWarningBanner(cv.warnBanner, model.clusterWarning(c, idx));
        suppressSlider = false;
    }

    private void syncGpuViews() {
        if (gpuViews == null || model.gpuFreqs.length == 0) return;
        suppressSlider = true;
        gpuViews.maxPill.setText(model.selGMax + " " + I18n.mhz() + " ▾");
        gpuViews.minPill.setText(model.selGMin + " " + I18n.mhz() + " ▾");
        gpuViews.maxBar.setProgress(HardwareModel.idx(model.gpuFreqs, model.selGMax));
        gpuViews.minBar.setProgress(HardwareModel.idx(model.gpuFreqs, model.selGMin));
        updateWarningBanner(gpuViews.warnBanner, model.gpuWarning());
        suppressSlider = false;
    }

    private View buildBusCard() {
        LinearLayout card = card();
        card.addView(text(I18n.t("bus_title"), 17, cT1, true));
        TextView sub = text(I18n.t("bus_sub"), 12, cT2, false);
        sub.setPadding(0, px(2), 0, px(4));
        card.addView(sub);

        for (String name : HardwareModel.BUSES) {
            long[] b = model.bus.get(name);
            if (b == null) continue;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(text(I18n.t("bus_" + name), 14, cT1, false), new LinearLayout.LayoutParams(0, -2, 1));
            TextView cur = text("– " + I18n.mhz(), 14, cAccent, true);
            r.addView(cur);
            r.addView(text(" / " + HardwareModel.mhz(b[1]), 13, cT2, false));
            busCurText.put(name, cur);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = px(8);
            card.addView(r, lp);

            UiKit.MiniBarView bar = new UiKit.MiniBarView(this);
            bar.setColors(cField, cAccent);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, px(4));
            blp.topMargin = px(4);
            card.addView(bar, blp);
            busBars.put(name, bar);
        }

        LinearLayout lockRow = new LinearLayout(this);
        lockRow.setOrientation(LinearLayout.HORIZONTAL);
        lockRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout t2 = new LinearLayout(this);
        t2.setOrientation(LinearLayout.VERTICAL);
        t2.addView(text(I18n.t("bus_lock"), 15, cT1, true));
        t2.addView(text(I18n.t(model.modPresent ? "bus_lock_mod" : "bus_lock_nomod"), 12, cT2, false));
        lockRow.addView(t2, new LinearLayout.LayoutParams(0, -2, 1));

        busSwitch = new Switch(this);
        boolean on = model.modPresent ? model.busLock : model.allBusBoosted();
        busSwitch.setChecked(on);
        busSwitch.setOnCheckedChangeListener((v, checked) -> setBusLock(checked, busSwitch));
        lockRow.addView(busSwitch);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = px(14);
        card.addView(lockRow, llp);
        return card;
    }

    private void setBusLock(boolean on, Switch sw) {
        sw.setEnabled(false);
        final String cmd;
        if (model.modPresent) {
            cmd = "sh " + HardwareModel.MODDIR + "/service.sh --bus-lock " + (on ? 1 : 0) + " 2>&1 | tail -n1";
        } else {
            StringBuilder c = new StringBuilder();
            for (String b : HardwareModel.BUSES)
                if (model.bus.containsKey(b))
                    c.append("cat ").append(HardwareModel.BUS).append('/').append(b).append(on ? "/hw_max_freq" : "/hw_min_freq")
                     .append(" > ").append(HardwareModel.BUS).append('/').append(b).append("/boost_freq\n");
            cmd = c.append("echo OK").toString();
        }
        bg.execute(() -> {
            String out = sh.run(cmd);
            ui.post(() -> {
                sw.setEnabled(true);
                String res = out == null ? null : out.trim();
                if (res != null && res.startsWith("OK")) {
                    model.busLock = on;
                    if ("OK_NODAEMON".equals(res)) toast(I18n.t("nodaemon"));
                    else if (on && model.modPresent && !model.modKeep) toast(I18n.t("bus_on_save"));
                    else toast(I18n.t(on ? "bus_on" : "bus_off"));
                } else {
                    sw.setOnCheckedChangeListener(null);
                    sw.setChecked(!on);
                    sw.setOnCheckedChangeListener((v, c) -> setBusLock(c, sw));
                    toast(I18n.t("change_fail", "e", res == null ? I18n.t("root_lost") : res.isEmpty() ? I18n.t("no_reply") : res));
                }
            });
        });
    }

    // ------------------------------------------------------------------ Tab 1: Theo dõi

    private void buildMonitorTab() {
        monitorContent.removeAllViews();

        // 1. Thẻ Nhiệt độ 2x2
        LinearLayout tempCard = card();
        tempCard.addView(text("🌡️ " + I18n.t("temp_card"), 16, cT1, true));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        monTCpu = addTempTile(r1, I18n.t("t_cpu"), false);
        monTGpu = addTempTile(r1, I18n.t("t_gpu"), true);
        LinearLayout.LayoutParams r1p = new LinearLayout.LayoutParams(-1, -2);
        r1p.topMargin = px(10);
        tempCard.addView(r1, r1p);

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        monTSkin = addTempTile(r2, I18n.t("t_skin"), false);
        monTBat = addTempTile(r2, I18n.t("t_bat"), true);
        LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(-1, -2);
        r2p.topMargin = px(8);
        tempCard.addView(r2, r2p);
        monitorContent.addView(tempCard);

        // 2. Thẻ Pin & Công suất
        LinearLayout batCard = card();
        LinearLayout bh = new LinearLayout(this);
        bh.setOrientation(LinearLayout.HORIZONTAL);
        bh.setGravity(Gravity.CENTER_VERTICAL);
        bh.addView(text("⚡ " + I18n.t("bat_card"), 16, cT1, true), new LinearLayout.LayoutParams(0, -2, 1));
        monPowerStatus = text("–", 12, cT2, true);
        monPowerStatus.setBackground(roundRect(cField, 10));
        monPowerStatus.setPadding(px(9), px(4), px(9), px(4));
        bh.addView(monPowerStatus);
        batCard.addView(bh);

        monPowerBig = text("– " + I18n.watt(), 28, cT1, true);
        monPowerBig.setPadding(0, px(8), 0, px(6));
        batCard.addView(monPowerBig);

        LinearLayout bSub = new LinearLayout(this);
        bSub.setOrientation(LinearLayout.HORIZONTAL);
        monBatCap = addMiniStat(bSub, "🔋 –%");
        monBatMa = addMiniStat(bSub, "⚡ – mA");
        monBatVolts = addMiniStat(bSub, "🔌 – V");
        batCard.addView(bSub);
        monitorContent.addView(batCard);

        // 3. Biểu đồ 60 giây (giữ lại dữ liệu cũ khi rebuild tab / đổi ngôn ngữ)
        LinearLayout cTempCard = card();
        chartTempVal = addChartHeader(cTempCard, I18n.t("chart_temp"),
                "● " + I18n.t("legend_cpu"), cWarn, "● " + I18n.t("legend_bat"), cPurple);
        if (chartTemp == null) chartTemp = new SparklineView(this);
        detachParent(chartTemp);
        chartTemp.configure(cWarn, cPurple, cDivider, cT2, true, "°");
        cTempCard.addView(chartTemp, chartLp());
        monitorContent.addView(cTempCard);

        LinearLayout cPowerCard = card();
        chartPowerVal = addChartHeader(cPowerCard, I18n.t("chart_power"), null, 0, null, 0);
        if (chartPower == null) chartPower = new SparklineView(this);
        detachParent(chartPower);
        chartPower.configure(cOk, cAccent, cDivider, cT2, false, I18n.watt());
        cPowerCard.addView(chartPower, chartLp());
        monitorContent.addView(cPowerCard);

        LinearLayout cLoadCard = card();
        chartLoadVal = addChartHeader(cLoadCard, I18n.t("chart_load"),
                "● " + I18n.t("legend_cpu"), cAccent, "● " + I18n.t("legend_gpu"), cPurple);
        if (chartLoad == null) chartLoad = new SparklineView(this);
        detachParent(chartLoad);
        chartLoad.configure(cAccent, cPurple, cDivider, cT2, true, "%");
        chartLoad.setFixedBounds(0f, 100f);
        cLoadCard.addView(chartLoad, chartLp());
        monitorContent.addView(cLoadCard);

        // 4. Thẻ HUD nổi trên màn hình
        monitorContent.addView(buildHudCard());

        // 5. Thẻ Thông tin thiết bị & hệ thống
        monitorContent.addView(buildSystemCard());
    }

    private TextView addTempTile(LinearLayout row, String label, boolean rightMarginLeft) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(roundRect(cField, 14));
        box.setPadding(px(14), px(10), px(14), px(10));
        box.addView(text(label, 12, cT2, false));
        TextView val = text("–°C", 22, cT1, true);
        val.setPadding(0, px(2), 0, 0);
        box.addView(val);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        if (rightMarginLeft) lp.leftMargin = px(8);
        row.addView(box, lp);
        return val;
    }

    private TextView addMiniStat(LinearLayout row, String init) {
        TextView tv = text(init, 12, cT1, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(roundRect(cField, 10));
        tv.setPadding(px(8), px(6), px(8), px(6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.rightMargin = px(6);
        row.addView(tv, lp);
        return tv;
    }

    private TextView addChartHeader(LinearLayout card, String title, String l1, int col1, String l2, int col2) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(text(title, 15, cT1, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView val = text("–", 13, cAccent, true);
        h.addView(val);
        card.addView(h);

        if (l1 != null) {
            LinearLayout leg = new LinearLayout(this);
            leg.setOrientation(LinearLayout.HORIZONTAL);
            leg.setPadding(0, px(3), 0, 0);
            leg.addView(text(l1, 11, col1, true));
            if (l2 != null) {
                TextView t2 = text("   " + l2, 11, col2, true);
                leg.addView(t2);
            }
            card.addView(leg);
        }
        return val;
    }

    private static void detachParent(View v) {
        if (v != null && v.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) v.getParent()).removeView(v);
        }
    }

    private LinearLayout.LayoutParams chartLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, px(96));
        lp.topMargin = px(8);
        return lp;
    }

    private View buildHudCard() {
        LinearLayout card = card();
        card.addView(text("🎮 " + I18n.t("hud_title"), 16, cT1, true));
        TextView sub = text(I18n.t("hud_sub"), 12, cT2, false);
        sub.setPadding(0, px(3), 0, px(10));
        sub.setLineSpacing(0, 1.15f);
        card.addView(sub);

        LinearLayout toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        toggleRow.addView(text(I18n.t("hud_toggle"), 15, cT1, true), new LinearLayout.LayoutParams(0, -2, 1));
        hudSwitch = new Switch(this);
        hudSwitch.setChecked(HudService.isRunning());
        hudSwitch.setOnCheckedChangeListener((v, checked) -> onHudToggle(checked));
        toggleRow.addView(hudSwitch);
        card.addView(toggleRow);

        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setGravity(Gravity.CENTER_VERTICAL);
        styleRow.addView(text(I18n.t("hud_style"), 14, cT2, false), new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(roundRect(cField, 10));
        seg.setPadding(px(3), px(3), px(3), px(3));
        hudStyleCompact = segButton(I18n.t("hud_compact"), v -> setHudCompact(true));
        hudStyleFull = segButton(I18n.t("hud_full"), v -> setHudCompact(false));
        seg.addView(hudStyleCompact);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.leftMargin = px(3);
        seg.addView(hudStyleFull, sp);
        styleRow.addView(seg);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = px(10);
        card.addView(styleRow, slp);
        renderHudStyleButtons();
        return card;
    }

    private void renderHudStyleButtons() {
        if (hudStyleCompact == null) return;
        boolean compact = HudService.isCompactPref(this);
        styleSeg(hudStyleCompact, compact, cAccent);
        styleSeg(hudStyleFull, !compact, cAccent);
    }

    private void setHudCompact(boolean compact) {
        HudService.setCompactPref(this, compact);
        renderHudStyleButtons();
    }

    private void onHudToggle(boolean enable) {
        if (enable) {
            if (!Settings.canDrawOverlays(this)) {
                pendingHudEnable = true;
                toast(I18n.t("hud_perm_need"));
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    pendingHudEnable = false;
                    hudSwitch.setChecked(false);
                }
                return;
            }
            startHud();
        } else {
            stopService(new Intent(this, HudService.class));
            toast(I18n.t("hud_off"));
        }
    }

    private void startHud() {
        try {
            startService(new Intent(this, HudService.class));
            toast(I18n.t("hud_on"));
        } catch (Exception e) {
            toast(I18n.t("change_fail", "e", e.getMessage()));
            if (hudSwitch != null) hudSwitch.setChecked(false);
        }
    }

    private View buildSystemCard() {
        LinearLayout card = card();
        card.addView(text("📱 " + I18n.t("sys_title"), 16, cT1, true));
        String dev = (Build.BRAND != null ? Build.BRAND.toUpperCase(Locale.US) + " " : "") + Build.MODEL;
        addSysRow(card, I18n.t("sys_device"), dev);
        addSysRow(card, I18n.t("sys_soc"), model.socName.isEmpty() ? Build.HARDWARE : model.socName);
        if (!model.kernelVer.isEmpty()) addSysRow(card, I18n.t("sys_kernel"), model.kernelVer);

        sysRamVal = addSysRow(card, I18n.t("sys_ram"), "–");
        sysRamBar = new UiKit.MiniBarView(this);
        sysRamBar.setColors(cField, cAccent);
        LinearLayout.LayoutParams rbp = new LinearLayout.LayoutParams(-1, px(5));
        rbp.topMargin = px(4);
        card.addView(sysRamBar, rbp);

        sysUptimeVal = addSysRow(card, I18n.t("sys_uptime"), "–");
        String modStr = model.modPresent
                ? (model.modVer + " · " + I18n.t(model.modKeep ? "tk_game" : "tk_save"))
                : (model.modOld ? (model.modVer + " (old)") : I18n.t("sys_mod_none"));
        sysModVal = addSysRow(card, I18n.t("sys_module"), modStr);
        return card;
    }

    private TextView addSysRow(LinearLayout card, String label, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(label, 13, cT2, false), new LinearLayout.LayoutParams(0, -2, 0.9f));
        TextView val = text(value, 13, cT1, true);
        val.setGravity(Gravity.END);
        r.addView(val, new LinearLayout.LayoutParams(0, -2, 1.3f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(8);
        card.addView(r, lp);
        return val;
    }

    // ------------------------------------------------------------------ cập nhật dữ liệu mỗi giây

    private void updateLive(HardwareModel.Telemetry t) {
        // Mini Dashboard + Monitor Temp Tiles
        setTempText(miniTCpu, t.tCpu, false, false);
        setTempText(miniTGpu, t.tGpu, false, false);
        setTempText(miniTSkin, t.tSkin, true, false);
        setTempText(miniTBat, t.tBat, true, false);

        setTempText(monTCpu, t.tCpu, false, true);
        setTempText(monTGpu, t.tGpu, false, true);
        setTempText(monTSkin, t.tSkin, true, true);
        setTempText(monTBat, t.tBat, true, true);

        // Công suất & Pin
        String wText;
        int wColor = UiKit.powerColor(t.batWatts, cOk, cWarn, cBad, cT2);
        if (Float.isNaN(t.batWatts)) {
            wText = "– " + I18n.watt();
        } else {
            String sign = t.batWatts > 0.05f ? "+" : (t.batWatts < -0.05f ? "−" : "");
            wText = sign + HardwareModel.fmt1(Math.abs(t.batWatts)) + " " + I18n.watt();
        }
        if (miniPower != null) {
            miniPower.setText("⚡ " + wText + (t.batCap >= 0 ? " (" + t.batCap + "%)" : ""));
            miniPower.setTextColor(wColor);
        }
        if (miniLoads != null) {
            StringBuilder lb = new StringBuilder();
            if (t.totalCpuLoad >= 0) lb.append("  ·  CPU ").append(t.totalCpuLoad).append('%');
            if (model.hasGpu && t.gpuLoadPct >= 0) lb.append(" · GPU ").append(t.gpuLoadPct).append('%');
            miniLoads.setText(lb.length() > 0 ? lb.toString() : "  ·  " + I18n.t("dash_hint"));
        }

        if (monPowerBig != null) {
            monPowerBig.setText(wText);
            monPowerBig.setTextColor(wColor);
        }
        if (monPowerStatus != null) {
            String stKey = "Charging".equalsIgnoreCase(t.batStatus) ? "bat_charging"
                    : ("Full".equalsIgnoreCase(t.batStatus) ? "bat_full" : "bat_discharging");
            monPowerStatus.setText(I18n.t(stKey));
            monPowerStatus.setTextColor(wColor);
            monPowerStatus.setBackground(roundRect(UiKit.soft(wColor), 10));
        }
        if (monBatCap != null) monBatCap.setText("🔋 " + (t.batCap >= 0 ? t.batCap + "%" : "–"));
        if (monBatMa != null) monBatMa.setText("⚡ " + (t.batMa > 0 ? "+" : "") + t.batMa + " mA");
        if (monBatVolts != null) monBatVolts.setText("🔌 " + (Float.isNaN(t.batVolts) ? "–" : HardwareModel.fmt1(t.batVolts) + " V"));

        // Cụm CPU: xung, % tải & thanh tiến trình
        for (int i = 0; i < model.clusters.size() && i < clusterViews.size(); i++) {
            HardwareModel.Cluster c = model.clusters.get(i);
            ClusterViews cv = clusterViews.get(i);
            Long cur = t.curFreqs.get(c.policy);
            if (cur != null) {
                cv.curFreq.setText(HardwareModel.mhz(cur) + " " + I18n.mhz());
                float frac = c.hwMax > 0 ? (float) cur / c.hwMax : 0f;
                int barCol = frac > 0.85f ? cWarn : cAccent;
                cv.bar.setProgress(frac, barCol);
            }
            Integer ld = t.clusterLoad.get(c.policy);
            if (ld != null) {
                int lc = UiKit.loadColor(ld, cAccent, cWarn, cBad);
                cv.loadBadge.setText(ld + "%");
                cv.loadBadge.setTextColor(lc);
                cv.loadBadge.setBackground(roundRect(UiKit.soft(lc), 8));
            }
        }

        // GPU
        if (gpuViews != null) {
            if (t.gpuClkMhz >= 0) {
                gpuViews.curFreq.setText(t.gpuClkMhz + " " + I18n.mhz());
                float frac = model.gpuHwMax > 0 ? (float) t.gpuClkMhz / model.gpuHwMax : 0f;
                gpuViews.bar.setProgress(frac, frac > 0.85f ? cWarn : cPurple);
            }
            if (t.gpuLoadPct >= 0) {
                int lc = UiKit.loadColor(t.gpuLoadPct, cPurple, cWarn, cBad);
                gpuViews.loadBadge.setText(t.gpuLoadPct + "%");
                gpuViews.loadBadge.setTextColor(lc);
                gpuViews.loadBadge.setBackground(roundRect(UiKit.soft(lc), 8));
            }
        }

        // Bus bộ nhớ
        for (Map.Entry<String, TextView> e : busCurText.entrySet()) {
            Long cur = t.busCur.get(e.getKey());
            if (cur != null) {
                e.getValue().setText(HardwareModel.mhz(cur) + " " + I18n.mhz());
                UiKit.MiniBarView bar = busBars.get(e.getKey());
                long[] b = model.bus.get(e.getKey());
                if (bar != null && b != null && b[1] > 0) {
                    bar.setProgress((float) cur / b[1], cAccent);
                }
            }
        }

        // Biểu đồ Sparkline 60 giây
        if (chartTemp != null) {
            chartTemp.push(t.tCpu, t.tBat);
            String tv = (Float.isNaN(t.tCpu) ? "–" : HardwareModel.fmt1(t.tCpu) + "°")
                    + " / " + (Float.isNaN(t.tBat) ? "–" : HardwareModel.fmt1(t.tBat) + "°");
            chartTempVal.setText(tv);
        }
        if (chartPower != null && !Float.isNaN(t.batWatts)) {
            chartPower.configure(wColor, cAccent, cDivider, cT2, false, I18n.watt());
            chartPower.push(t.batWatts, Float.NaN);
            chartPowerVal.setText(wText);
            chartPowerVal.setTextColor(wColor);
        }
        if (chartLoad != null && t.totalCpuLoad >= 0) {
            chartLoad.push(t.totalCpuLoad, t.gpuLoadPct >= 0 ? t.gpuLoadPct : Float.NaN);
            chartLoadVal.setText(t.totalCpuLoad + "%" + (t.gpuLoadPct >= 0 ? " / " + t.gpuLoadPct + "%" : ""));
        }

        // RAM & Uptime
        if (sysRamVal != null && t.memTotalKb > 0) {
            long usedKb = Math.max(0, t.memTotalKb - t.memAvailKb);
            double usedGb = usedKb / (1024.0 * 1024.0);
            double totGb = t.memTotalKb / (1024.0 * 1024.0);
            int pct = (int) Math.round(100.0 * usedKb / t.memTotalKb);
            sysRamVal.setText(HardwareModel.fmt1(usedGb) + " / " + HardwareModel.fmt1(totGb) + " GB (" + pct + "%)");
            if (sysRamBar != null) sysRamBar.setProgress(pct / 100f, pct > 85 ? cWarn : cAccent);
        }
        if (sysUptimeVal != null && t.uptimeSec > 0) {
            sysUptimeVal.setText(HardwareModel.fmtUptime(t.uptimeSec));
        }
    }

    private void setTempText(TextView tv, float deg, boolean skinOrBat, boolean showC) {
        if (tv == null) return;
        if (Float.isNaN(deg)) {
            tv.setText(showC ? "–°C" : "–°");
            tv.setTextColor(cT2);
        } else {
            tv.setText(HardwareModel.fmt1(deg) + (showC ? "°C" : "°"));
            tv.setTextColor(UiKit.tempColor(deg, skinOrBat, cOk, cWarn, cBad, cT2));
        }
    }

    // ------------------------------------------------------------------ Áp dụng xung

    private void apply(boolean defaults) {
        if (!loaded) return;
        StringBuilder cmd = new StringBuilder();
        StringBuilder save = new StringBuilder();
        final Map<String, Long> want = new HashMap<>();

        int n = model.clusters.size();
        for (int i = 0; i < n; i++) {
            HardwareModel.Cluster c = model.clusters.get(i);
            if (c.freqs.length == 0) continue;
            long mx = defaults ? c.freqs[c.freqs.length - 1] : c.selMax;
            long mn = defaults ? c.freqs[0] : c.selMin;
            if (mn > mx) {
                toast(I18n.t("min_gt_max", "n", HardwareModel.clusterName(i, n, c)));
                return;
            }
            String p = HardwareModel.CPUFREQ + "/" + c.policy;
            if (!defaults && !c.selGov.isEmpty() && !c.selGov.equals(c.gov)) {
                cmd.append("echo ").append(c.selGov).append(" > ").append(p).append("/scaling_governor\n");
            }
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n");
            cmd.append("echo ").append(mn).append(" > ").append(p).append("/scaling_min_freq\n");
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n");
            want.put(c.policy + "_max", mx);
            want.put(c.policy + "_min", mn);
            save.append(' ').append(c.policy).append('=').append(mx).append(' ').append(c.policy).append("_min=").append(mn);
        }

        if (model.hasGpu && model.gpuFreqs.length > 0) {
            long mx = defaults ? model.gpuFreqs[model.gpuFreqs.length - 1] : model.selGMax;
            long mn = defaults ? model.gpuFreqs[0] : model.selGMin;
            if (mn > mx) { toast(I18n.t("min_gt_max", "n", "GPU")); return; }
            cmd.append("echo ").append(mx).append(" > ").append(HardwareModel.KGSL).append("/max_clock_mhz\n");
            cmd.append("echo ").append(mn).append(" > ").append(HardwareModel.KGSL).append("/min_clock_mhz\n");
            cmd.append("echo ").append(mx).append(" > ").append(HardwareModel.KGSL).append("/max_clock_mhz\n");
            want.put("gpu_max", mx);
            want.put("gpu_min", mn);
            save.append(" gpu_max_mhz=").append(mx).append(" gpu_min_mhz=").append(mn);
        }

        final boolean viaModule = model.modPresent;
        if (viaModule) {
            cmd.insert(0, "echo \"saveres=$(sh " + HardwareModel.MODDIR + "/service.sh --save-clocks" + save + " 2>&1 | tail -n1)\"\n");
        }
        cmd.append("sleep 0.3\n").append(HardwareModel.READ_ALL);
        final String full = cmd.toString();

        btnApply.setEnabled(false);
        btnDefault.setEnabled(false);
        bg.execute(() -> {
            String out = sh.run(full);
            ui.post(() -> {
                btnApply.setEnabled(true);
                btnDefault.setEnabled(true);
                if (out == null) { loaded = false; showNoRoot(); return; }
                String saveRes = kv(out).get("saveres");
                model.parseStatic(out);
                pollCmd = model.buildPollCmd();

                List<String> bad = new ArrayList<>();
                for (HardwareModel.Cluster c : model.clusters) {
                    Long mx = want.get(c.policy + "_max"), mn = want.get(c.policy + "_min");
                    if (mx != null && mx != c.max) bad.add(c.policy + " max " + HardwareModel.mhz(c.max));
                    if (mn != null && c.min < mn) bad.add(c.policy + " min " + HardwareModel.mhz(c.min));
                    if (mx != null) { c.appliedMax = mx; c.selMax = mx; }
                    if (mn != null) { c.appliedMin = mn; c.selMin = mn; }
                }
                Long gx = want.get("gpu_max"), gn = want.get("gpu_min");
                if (gx != null && gx != model.gpuMax) bad.add("GPU max " + model.gpuMax);
                if (gn != null && model.gpuMin < gn) bad.add("GPU min " + model.gpuMin);
                if (gx != null) { model.appliedGMax = gx; model.selGMax = gx; }
                if (gn != null) { model.appliedGMin = gn; model.selGMin = gn; }

                rebuildAllTabs();
                String what = I18n.t(defaults ? "defaulted" : "applied");
                if (viaModule) {
                    if ("OK".equals(saveRes)) what = I18n.t("saved_mod", "a", what);
                    else if ("OK_NODAEMON".equals(saveRes)) what = I18n.t("saved_nodaemon", "a", what);
                    else what = I18n.t("save_fail", "a", what, "e", saveRes == null ? "?" : saveRes);
                }
                if (model.modOld) what = I18n.t("old_short", "a", what);
                if (bad.isEmpty()) toast(what);
                else toast(I18n.t("held", "a", what, "e", String.join(", ", bad)));
            });
        });
    }

    // ------------------------------------------------------------------ ngôn ngữ & tiện ích UI

    private void pickLang() {
        UiKit.showBottomSheet(this, "🌐 " + I18n.t("lang_title"), I18n.NAMES, I18n.idx(), which -> {
            if (!I18n.LANGS[which].equals(I18n.lang)) {
                I18n.set(this, I18n.LANGS[which]);
                langBtn.setText("🌐 " + I18n.SHORT[I18n.idx()]);
                if (rootState == 1 && loaded) rebuildAllTabs();
                else if (rootState == 2) { showNoRoot(); buildAboutTab(); }
                else { statusBadge.setText(I18n.t("root_wait")); buildAboutTab(); }
                toast(I18n.t("lang_set"));
            }
        });
    }

    private String noteText() {
        if (model.modOld)
            return I18n.t("note_old", "v", model.modVer.isEmpty() ? "?" : model.modVer);
        if (model.modPresent && model.modKeep)
            return I18n.t("note_keep");
        if (model.modPresent)
            return I18n.t("note_save");
        return I18n.t("note_nomod");
    }

    private TextView segButton(String label, View.OnClickListener l) {
        TextView tv = text(label, 13, cT2, true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(px(12), px(8), px(12), px(8));
        tv.setOnClickListener(l);
        return tv;
    }

    private void styleSeg(TextView tv, boolean active, int accent) {
        tv.setBackground(active ? roundRect(accent, 9) : null);
        tv.setTextColor(active ? 0xFFFFFFFF : cT2);
    }

    private static String[] freqLabelsKhz(long[] freqs) {
        String[] r = new String[freqs.length];
        for (int i = 0; i < freqs.length; i++) r[i] = HardwareModel.mhz(freqs[i]) + " " + I18n.mhz();
        return r;
    }

    private static String[] freqLabelsMhz(long[] freqs) {
        String[] r = new String[freqs.length];
        for (int i = 0; i < freqs.length; i++) r[i] = freqs[i] + " " + I18n.mhz();
        return r;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundRect(cCard, 18));
        c.setPadding(px(16), px(14), px(16), px(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = px(12);
        c.setLayoutParams(lp);
        return c;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? 0xFFFFFFFF : cAccent);
        b.setBackground(roundRect(primary ? cAccent : cField, 13));
        b.setStateListAnimator(null);
        return b;
    }

    GradientDrawable roundRect(int color, int radiusDp) {
        return UiKit.roundRect(color, px(radiusDp));
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    int px(int v) {
        return Math.round(v * dp);
    }

    private static Map<String, String> kv(String out) {
        Map<String, String> m = new HashMap<>();
        for (String line : out.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1).trim());
        }
        return m;
    }

    private static final class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        interface OnChange { void onProgress(int p); }
        private final OnChange cb;
        SimpleSeek(OnChange c) { cb = c; }
        @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) { cb.onProgress(p); }
        @Override public void onStartTrackingTouch(SeekBar s) { }
        @Override public void onStopTrackingTouch(SeekBar s) { }
    }
}
