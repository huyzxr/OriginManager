package com.huyzxr.originmanager;

import android.app.Activity;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String CPUFREQ = "/sys/devices/system/cpu/cpufreq";
    private static final String KGSL = "/sys/class/kgsl/kgsl-3d0";
    private static final String MODDIR = "/data/adb/modules/vivo_iqoo_thermal_killer";
    private static final String CONF = "/data/adb/.vivo_thermal_killer.conf";
    private static final String SAVED = "/data/adb/.vivo_thermal_killer_clocks";
    private static final String BUS = "/sys/devices/system/cpu/bus_dcvs";
    private static final String BUS_FILE = "/data/adb/.vivo_thermal_killer_bus";
    private static final String[] BUSES = {"DDR", "LLCC", "L3"};

    /** Đọc thông tin tĩnh + mức đang áp dụng (chạy lúc mở app và sau mỗi lần áp dụng). */
    private static final String READ_ALL =
            "for p in " + CPUFREQ + "/policy*; do\n" +
            " [ -d \"$p\" ] || continue\n" +
            " echo \"P=${p##*/}\"\n" +
            " echo \"cpus=$(cat $p/related_cpus)\"\n" +
            " echo \"avail=$(cat $p/scaling_available_frequencies 2>/dev/null) $(cat $p/scaling_boost_frequencies 2>/dev/null)\"\n" +
            " echo \"govs=$(cat $p/scaling_available_governors 2>/dev/null)\"\n" +
            " echo \"gov=$(cat $p/scaling_governor)\"\n" +
            " echo \"hwmin=$(cat $p/cpuinfo_min_freq)\"\n" +
            " echo \"hwmax=$(cat $p/cpuinfo_max_freq)\"\n" +
            " echo \"max=$(cat $p/scaling_max_freq)\"\n" +
            " echo \"min=$(cat $p/scaling_min_freq)\"\n" +
            "done\n" +
            "K=" + KGSL + "\n" +
            "if [ -r $K/max_clock_mhz ]; then\n" +
            " echo \"G=1\"\n" +
            " echo \"gfreqs=$(cat $K/freq_table_mhz 2>/dev/null)\"\n" +
            " echo \"gmax=$(cat $K/max_clock_mhz)\"\n" +
            " echo \"gmin=$(cat $K/min_clock_mhz)\"\n" +
            " echo \"gmodel=$(cat $K/gpu_model 2>/dev/null)\"\n" +
            "fi\n" +
            "for z in /sys/class/thermal/thermal_zone*; do\n" +
            " read t < $z/type 2>/dev/null\n" +
            " case \"$t\" in cpuss-0|cpuss-1|gpuss-0|msm-skin-therm) echo \"tz_$t=$z/temp\" ;; esac\n" +
            "done\n" +
            "[ -d " + MODDIR + " ] && [ ! -f " + MODDIR + "/disable ] && echo \"mod=1\" && " +
            "echo \"modver=$(grep -m1 '^versionCode=' " + MODDIR + "/module.prop | cut -d= -f2) " +
            "$(grep -m1 '^version=' " + MODDIR + "/module.prop | cut -d= -f2)\"\n" +
            "echo \"conf=$(tr '\\n' ' ' < " + CONF + " 2>/dev/null)\"\n" +
            "echo \"saved=$(tr '\\n' ' ' < " + SAVED + " 2>/dev/null)\"\n" +
            "for b in DDR LLCC L3; do [ -r " + BUS + "/$b/hw_max_freq ] && " +
            "echo \"bus_$b=$(cat " + BUS + "/$b/hw_min_freq) $(cat " + BUS + "/$b/hw_max_freq) $(cat " + BUS + "/$b/boost_freq)\"; done\n" +
            "echo \"buslock=$(cat " + BUS_FILE + " 2>/dev/null)\"\n";

    private final RootShell sh = new RootShell();
    private About about;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private static final class Cluster {
        String policy, cpus, gov;
        long[] freqs = new long[0];
        String[] govs = new String[0];
        long hwMin, hwMax, max, min;
        long selMax, selMin;   // giá trị hiển thị trong ô chọn (mức đã lưu, không phải mức bị boost tạm)
        TextView cur;
        Spinner sMax, sMin, sGov;
    }

    private final List<Cluster> clusters = new ArrayList<>();
    private boolean hasGpu;
    private long[] gpuFreqs = new long[0];
    private long gpuMax, gpuMin, selGMax, selGMin;
    private final Map<String, String> saved = new HashMap<>();
    private final Map<String, long[]> bus = new HashMap<>();   // tên → {hw_min, hw_max, boost} (kHz)
    private final Map<String, TextView> busCur = new HashMap<>();
    private boolean busLock;
    private String gpuModel = "";
    private TextView gpuCur;
    private Spinner gMax, gMin;
    private final Map<String, String> tz = new HashMap<>();
    private boolean modPresent, modKeep;
    // module cũ (< v2.9.14, versionCode 43) chưa có --save-clocks / --bus-lock:
    // gọi vào sẽ không trả lời mà còn khởi động lại tiến trình nền → coi như không có module
    private static final int MOD_MIN_CODE = 43;
    private boolean modOld;
    private String modOldVer = "";
    private String refreshCmd = "";

    private float dp;
    int cBg, cCard, cT1, cT2, cAccent, cOk, cWarn, cBad, cField;
    private LinearLayout content;
    private TextView status, temps, note, langBtn;
    private int rootState;   // 0 đang xin, 1 có root, 2 không có
    private boolean resumed, loaded, busy, ticking;

    // ------------------------------------------------------------------ vòng đời

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        I18n.init(this);
        cBg = getColor(R.color.bg); cCard = getColor(R.color.card);
        cT1 = getColor(R.color.t1); cT2 = getColor(R.color.t2);
        cAccent = getColor(R.color.accent); cOk = getColor(R.color.ok);
        cWarn = getColor(R.color.warn); cBad = getColor(R.color.bad); cField = getColor(R.color.field);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(cBg);
        scroll.setClipToPadding(true);   // không cho nội dung chạy dưới thanh trạng thái
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = px(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("OriginManager", 28, cT1, true), new LinearLayout.LayoutParams(0, -2, 1));
        langBtn = text("", 14, cAccent, true);
        langBtn.setBackground(roundRect(cCard, 18));
        langBtn.setPadding(px(12), px(7), px(12), px(7));
        langBtn.setOnClickListener(v -> pickLang());
        top.addView(langBtn);
        root.addView(top);
        status = text(I18n.t("root_wait"), 13, cT2, false);
        status.setPadding(0, px(2), 0, px(4));
        root.addView(status);
        temps = text("", 14, cT1, false);
        temps.setPadding(0, 0, 0, px(12));
        root.addView(temps);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content);

        scroll.setOnApplyWindowInsetsListener((v, ins) -> {
            Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(scroll);
        about = new About(this);
        langBtn.setText("🌐 " + I18n.SHORT[I18n.idx()]);
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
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
        about.destroy();
        bg.execute(sh::close);
        bg.shutdown();
    }

    // ------------------------------------------------------------------ đọc dữ liệu

    private void load() {
        bg.execute(() -> {
            if (!sh.open()) {
                ui.post(this::showNoRoot);
                return;
            }
            String out = sh.run(READ_ALL);
            ui.post(() -> {
                if (out == null) { showNoRoot(); return; }
                parse(out);
                buildUi();
                loaded = true;
                startTick();
            });
        });
    }

    private void parse(String out) {
        clusters.clear();
        tz.clear();
        saved.clear();
        bus.clear();
        busLock = false;
        hasGpu = false;
        modPresent = false;
        modKeep = false;
        modOld = false;
        long modCode = 0;
        Cluster c = null;
        for (String line : out.split("\n")) {
            int i = line.indexOf('=');
            if (i <= 0) continue;
            String k = line.substring(0, i), v = line.substring(i + 1).trim();
            switch (k) {
                case "P": c = new Cluster(); c.policy = v; clusters.add(c); break;
                case "cpus": if (c != null) c.cpus = v; break;
                case "avail": if (c != null) c.freqs = nums(v); break;
                case "govs": if (c != null) c.govs = v.isEmpty() ? new String[0] : v.split("\\s+"); break;
                case "gov": if (c != null) c.gov = v; break;
                case "hwmin": if (c != null) c.hwMin = num(v); break;
                case "hwmax": if (c != null) c.hwMax = num(v); break;
                case "max": if (c != null) c.max = num(v); break;
                case "min": if (c != null) c.min = num(v); break;
                case "G": hasGpu = true; break;
                case "gfreqs": gpuFreqs = nums(v); break;
                case "gmax": gpuMax = num(v); break;
                case "gmin": gpuMin = num(v); break;
                case "gmodel": gpuModel = v; break;
                case "mod": modPresent = true; break;
                case "modver": {
                    String[] a = v.split("\\s+", 2);
                    modCode = num(a[0]);
                    modOldVer = a.length > 1 ? a[1] : "";
                    break;
                }
                case "conf": modKeep = !v.contains("clock_keep=0"); break;
                case "buslock": busLock = v.equals("1"); break;
                case "saved":
                    saved.clear();
                    for (String kv2 : v.split("\\s+")) {
                        int j = kv2.indexOf('=');
                        if (j > 0) saved.put(kv2.substring(0, j), kv2.substring(j + 1));
                    }
                    break;
                default:
                    if (k.startsWith("tz_")) tz.put(k.substring(3), v);
                    else if (k.startsWith("bus_")) {
                        long[] b = nums3(v);
                        if (b != null) bus.put(k.substring(4), b);
                    }
            }
        }
        if (modPresent && modCode < MOD_MIN_CODE) { modPresent = false; modOld = true; }
        // Danh sách xung = có sẵn ∪ boost ∪ min/max phần cứng (mức cao nhất thường không nằm trong "available")
        for (Cluster x : clusters) {
            TreeSet<Long> set = new TreeSet<>();
            for (long f : x.freqs) set.add(f);
            if (x.hwMin > 0) set.add(x.hwMin);
            if (x.hwMax > 0) set.add(x.hwMax);
            if (x.max > 0) set.add(x.max);
            if (x.min > 0) set.add(x.min);
            x.freqs = toArray(set);
            // vivo hay nâng tạm sàn min khi chạm màn hình → ưu tiên mức module đã lưu
            long sm = modPresent ? num(nz(saved.get(x.policy))) : 0, sn = modPresent ? num(nz(saved.get(x.policy + "_min"))) : 0;
            x.selMax = sm > 0 ? sm : x.max;
            x.selMin = sn > 0 ? sn : x.min;
        }
        TreeSet<Long> g = new TreeSet<>();
        for (long f : gpuFreqs) g.add(f);
        if (gpuMax > 0) g.add(gpuMax);
        if (gpuMin > 0) g.add(gpuMin);
        gpuFreqs = toArray(g);
        long gs = modPresent ? num(nz(saved.get("gpu_max_mhz"))) : 0, gn = modPresent ? num(nz(saved.get("gpu_min_mhz"))) : 0;
        selGMax = gs > 0 ? gs : gpuMax;
        selGMin = gn > 0 ? gn : gpuMin;

        StringBuilder r = new StringBuilder();
        r.append("for p in ").append(CPUFREQ).append("/policy*; do read v < $p/scaling_cur_freq; echo \"${p##*/}=$v\"; done\n");
        if (hasGpu) r.append("read v < ").append(KGSL).append("/gpuclk && echo \"gpu=$v\"\n");
        String cpuT = tz.containsKey("cpuss-1") ? tz.get("cpuss-1") : tz.get("cpuss-0");
        if (cpuT != null) r.append("read v < ").append(cpuT).append(" && echo \"tcpu=$v\"\n");
        if (tz.get("gpuss-0") != null) r.append("read v < ").append(tz.get("gpuss-0")).append(" && echo \"tgpu=$v\"\n");
        if (tz.get("msm-skin-therm") != null) r.append("read v < ").append(tz.get("msm-skin-therm")).append(" && echo \"tskin=$v\"\n");
        r.append("read v < /sys/class/power_supply/battery/temp && echo \"tbat=$v\"\n");
        for (String b : BUSES)
            if (bus.containsKey(b)) r.append("read v < ").append(BUS).append('/').append(b).append("/cur_freq && echo \"bcur_").append(b).append("=$v\"\n");
        refreshCmd = r.toString();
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
                    String out = sh.run(refreshCmd);
                    ui.post(() -> {
                        busy = false;
                        if (out == null) { loaded = false; showNoRoot(); return; }
                        updateLive(out);
                    });
                });
            }
            ui.postDelayed(this, 1000);
        }
    };

    private void updateLive(String out) {
        Map<String, String> m = kv(out);
        for (Cluster c : clusters) {
            String v = m.get(c.policy);
            if (v != null && c.cur != null) c.cur.setText(mhz(num(v)) + " " + I18n.mhz());
        }
        if (gpuCur != null && m.get("gpu") != null) gpuCur.setText((num(m.get("gpu")) / 1000000) + " " + I18n.mhz());
        for (Map.Entry<String, TextView> e : busCur.entrySet()) {
            String v = m.get("bcur_" + e.getKey());
            if (v != null) e.getValue().setText(mhz(num(v)) + " " + I18n.mhz());
        }
        StringBuilder t = new StringBuilder();
        appendTemp(t, I18n.t("t_cpu"), m.get("tcpu"), 1000);
        appendTemp(t, I18n.t("t_gpu"), m.get("tgpu"), 1000);
        appendTemp(t, I18n.t("t_skin"), m.get("tskin"), 1000);
        appendTemp(t, I18n.t("t_bat"), m.get("tbat"), 10);
        temps.setText(t.toString());
    }

    private void appendTemp(StringBuilder sb, String name, String raw, int div) {
        if (raw == null) return;
        long n = num(raw);
        if (n == 0) return;
        if (sb.length() > 0) sb.append("   ·   ");
        sb.append(name).append(' ').append(fmt1(n / (double) div)).append("°C");
    }

    // ------------------------------------------------------------------ giao diện

    private void showNoRoot() {
        rootState = 2;
        status.setText(I18n.t("no_root"));
        status.setTextColor(cBad);
        temps.setText("");
        content.removeAllViews();
        LinearLayout card = card();
        TextView t = text(I18n.t("no_root_msg"), 15, cT1, false);
        card.addView(t);
        Button retry = button(I18n.t("retry"), true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, px(48));
        lp.topMargin = px(14);
        card.addView(retry, lp);
        retry.setOnClickListener(v -> { rootState = 0; status.setText(I18n.t("root_wait")); status.setTextColor(cT2); load(); });
        content.addView(card);
        about.addTo(content);
    }

    private void buildUi() {
        rootState = 1;
        status.setText(I18n.t("root_ok"));
        status.setTextColor(cOk);
        content.removeAllViews();
        int n = clusters.size();
        for (int i = 0; i < n; i++) {
            Cluster c = clusters.get(i);
            LinearLayout card = card();
            c.cur = header(card, clusterName(i, n, c), I18n.t("cpus", "x", cpuRange(c.cpus)));
            String[] labels = new String[c.freqs.length];
            for (int j = 0; j < labels.length; j++) labels[j] = mhz(c.freqs[j]) + " " + I18n.mhz();
            c.sMax = row(card, I18n.t("max"), labels, idx(c.freqs, c.selMax));
            c.sMin = row(card, I18n.t("min"), labels, idx(c.freqs, c.selMin));
            if (c.govs.length > 0) c.sGov = row(card, I18n.t("governor"), c.govs, pos(c.govs, c.gov));
            content.addView(card);
        }
        if (hasGpu && gpuFreqs.length > 0) {
            LinearLayout card = card();
            gpuCur = header(card, "GPU", gpuModel.isEmpty() ? "Adreno" : gpuModel);
            String[] labels = new String[gpuFreqs.length];
            for (int j = 0; j < labels.length; j++) labels[j] = gpuFreqs[j] + " " + I18n.mhz();
            gMax = row(card, I18n.t("max"), labels, idx(gpuFreqs, selGMax));
            gMin = row(card, I18n.t("min"), labels, idx(gpuFreqs, selGMin));
            content.addView(card);
        }

        busCur.clear();
        if (!bus.isEmpty()) content.addView(busCard());

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        Button bDef = button(I18n.t("b_default"), false);
        Button bApply = button(I18n.t("b_apply"), true);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, px(50), 1);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, px(50), 1);
        l2.leftMargin = px(10);
        btns.addView(bDef, l1);
        btns.addView(bApply, l2);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = px(4);
        content.addView(btns, bl);
        bApply.setOnClickListener(v -> apply(false));
        bDef.setOnClickListener(v -> apply(true));

        note = text(noteText(), 13, cT2, false);
        note.setPadding(px(4), px(14), px(4), px(8));
        content.addView(note);
        about.addTo(content);
    }

    private String noteText() {
        if (modOld)
            return I18n.t("note_old", "v", modOldVer.isEmpty() ? "?" : modOldVer);
        if (modPresent && modKeep)
            return I18n.t("note_keep");
        if (modPresent)
            return I18n.t("note_save");
        return I18n.t("note_nomod");
    }

    private String clusterName(int i, int n, Cluster c) {
        if (n == 1) return "CPU";
        int cores = c.cpus == null ? 0 : c.cpus.trim().split("\\s+").length;
        if (i == 0) return I18n.t("c_eff");
        if (i == n - 1 && cores == 1) return I18n.t("c_prime");
        return I18n.t("c_perf");
    }

    private static String cpuRange(String cpus) {
        if (cpus == null || cpus.trim().isEmpty()) return "?";
        String[] a = cpus.trim().split("\\s+");
        return a.length == 1 ? a[0] : a[0] + "–" + a[a.length - 1];
    }

    private TextView header(LinearLayout card, String name, String sub) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(text(name, 17, cT1, true));
        tx.addView(text(sub, 13, cT2, false));
        h.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        TextView cur = text("– " + I18n.mhz(), 20, cAccent, true);
        h.addView(cur);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = px(6);
        card.addView(h, lp);
        return cur;
    }

    private LinearLayout busCard() {
        LinearLayout card = card();
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(text(I18n.t("bus_title"), 17, cT1, true));
        tx.addView(text(I18n.t("bus_sub"), 13, cT2, false));
        card.addView(tx);
        for (int i = 0; i < BUSES.length; i++) {
            long[] b = bus.get(BUSES[i]);
            if (b == null) continue;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(text(I18n.t("bus_" + BUSES[i]), 15, cT1, false), new LinearLayout.LayoutParams(0, -2, 1));
            TextView cur = text("– " + I18n.mhz(), 15, cAccent, true);
            r.addView(cur);
            r.addView(text("  / " + mhz(b[1]), 14, cT2, false));
            busCur.put(BUSES[i], cur);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = px(8);
            card.addView(r, lp);
        }
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout t2 = new LinearLayout(this);
        t2.setOrientation(LinearLayout.VERTICAL);
        t2.addView(text(I18n.t("bus_lock"), 15, cT1, true));
        t2.addView(text(I18n.t(modPresent ? "bus_lock_mod" : "bus_lock_nomod"), 12, cT2, false));
        r.addView(t2, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        boolean on = modPresent ? busLock : allBoosted();
        sw.setChecked(on);
        sw.setOnCheckedChangeListener((v, checked) -> setBusLock(checked, sw));
        r.addView(sw);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(14);
        card.addView(r, lp);
        return card;
    }

    private boolean allBoosted() {
        for (long[] b : bus.values()) if (b[2] != b[1]) return false;
        return !bus.isEmpty();
    }

    private void setBusLock(boolean on, Switch sw) {
        sw.setEnabled(false);
        final String cmd;
        if (modPresent) {
            cmd = "sh " + MODDIR + "/service.sh --bus-lock " + (on ? 1 : 0) + " 2>&1 | tail -n1";
        } else {
            StringBuilder c = new StringBuilder();
            for (String b : BUSES)
                if (bus.containsKey(b))
                    c.append("cat ").append(BUS).append('/').append(b).append(on ? "/hw_max_freq" : "/hw_min_freq")
                     .append(" > ").append(BUS).append('/').append(b).append("/boost_freq\n");
            cmd = c.append("echo OK").toString();
        }
        bg.execute(() -> {
            String out = sh.run(cmd);
            ui.post(() -> {
                sw.setEnabled(true);
                String res = out == null ? null : out.trim();
                if (res != null && res.startsWith("OK")) {
                    busLock = on;
                    if ("OK_NODAEMON".equals(res)) toast(I18n.t("nodaemon"));
                    else if (on && modPresent && !modKeep) toast(I18n.t("bus_on_save"));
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

    private static long[] nums3(String s) {
        String[] a = s.trim().split("\\s+");
        if (a.length < 3) return null;
        return new long[]{num(a[0]), num(a[1]), num(a[2])};
    }

    private Spinner row(LinearLayout card, String label, String[] items, int sel) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(label, 15, cT1, false), new LinearLayout.LayoutParams(0, -2, 1));
        Spinner s = new Spinner(this, Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        if (sel >= 0) s.setSelection(sel);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(cField);
        bgd.setCornerRadius(px(10));
        s.setBackground(bgd);
        s.setPopupBackgroundDrawable(roundRect(cCard, 12));
        s.setPadding(px(10), 0, px(10), 0);
        r.addView(s, new LinearLayout.LayoutParams(px(170), px(40)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = px(8);
        card.addView(r, lp);
        return s;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundRect(cCard, 18));
        c.setPadding(px(16), px(14), px(16), px(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = px(12);
        c.setLayoutParams(lp);
        return c;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? 0xFFFFFFFF : cAccent);
        b.setBackground(roundRect(primary ? cAccent : cCard, 14));
        b.setStateListAnimator(null);
        return b;
    }

    GradientDrawable roundRect(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(px(radiusDp));
        return d;
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    // ------------------------------------------------------------------ áp dụng

    private void apply(boolean defaults) {
        if (!loaded) return;
        StringBuilder cmd = new StringBuilder();
        StringBuilder save = new StringBuilder();
        final Map<String, Long> want = new HashMap<>();
        for (Cluster c : clusters) {
            long mx = defaults ? c.freqs[c.freqs.length - 1] : c.freqs[c.sMax.getSelectedItemPosition()];
            long mn = defaults ? c.freqs[0] : c.freqs[c.sMin.getSelectedItemPosition()];
            if (mn > mx) {
                toast(I18n.t("min_gt_max", "n", clusterName(clusters.indexOf(c), clusters.size(), c)));
                return;
            }
            String p = CPUFREQ + "/" + c.policy;
            if (!defaults && c.sGov != null) {
                String g = c.govs[c.sGov.getSelectedItemPosition()];
                if (!g.equals(c.gov)) cmd.append("echo ").append(g).append(" > ").append(p).append("/scaling_governor\n");
            }
            // max → min → max: đúng thứ tự trong mọi trường hợp tăng/giảm
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n");
            cmd.append("echo ").append(mn).append(" > ").append(p).append("/scaling_min_freq\n");
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n");
            want.put(c.policy + "_max", mx);
            want.put(c.policy + "_min", mn);
            save.append(' ').append(c.policy).append('=').append(mx).append(' ').append(c.policy).append("_min=").append(mn);
        }
        if (gMax != null) {
            long mx = defaults ? gpuFreqs[gpuFreqs.length - 1] : gpuFreqs[gMax.getSelectedItemPosition()];
            long mn = defaults ? gpuFreqs[0] : gpuFreqs[gMin.getSelectedItemPosition()];
            if (mn > mx) { toast(I18n.t("min_gt_max", "n", "GPU")); return; }
            cmd.append("echo ").append(mx).append(" > ").append(KGSL).append("/max_clock_mhz\n");
            cmd.append("echo ").append(mn).append(" > ").append(KGSL).append("/min_clock_mhz\n");
            cmd.append("echo ").append(mx).append(" > ").append(KGSL).append("/max_clock_mhz\n");
            want.put("gpu_max", mx);
            want.put("gpu_min", mn);
            save.append(" gpu_max_mhz=").append(mx).append(" gpu_min_mhz=").append(mn);
        }
        // Lưu vào module TRƯỚC khi ghi: module giữ đúng mức người dùng chọn,
        // không tự chụp lại (tránh lưu nhầm sàn min bị vivo nâng tạm khi chạm màn hình)
        final boolean viaModule = modPresent;
        if (viaModule)
            cmd.insert(0, "echo \"saveres=$(sh " + MODDIR + "/service.sh --save-clocks" + save + " 2>&1 | tail -n1)\"\n");
        cmd.append("sleep 0.3\n").append(READ_ALL);
        final String full = cmd.toString();
        bg.execute(() -> {
            String out = sh.run(full);
            ui.post(() -> {
                if (out == null) { loaded = false; showNoRoot(); return; }
                String saveRes = kv(out).get("saveres");
                parse(out);
                List<String> bad = new ArrayList<>();
                for (Cluster c : clusters) {
                    Long mx = want.get(c.policy + "_max"), mn = want.get(c.policy + "_min");
                    if (mx != null && mx != c.max) bad.add(c.policy + " max " + mhz(c.max));
                    // min cao hơn yêu cầu = vivo boost tạm khi chạm, module sẽ tự kéo về → không báo
                    if (mn != null && c.min < mn) bad.add(c.policy + " min " + mhz(c.min));
                    if (mx != null) c.selMax = mx;
                    if (mn != null) c.selMin = mn;
                }
                Long gx = want.get("gpu_max"), gn = want.get("gpu_min");
                if (gx != null && gx != gpuMax) bad.add("GPU max " + gpuMax);
                if (gn != null && gpuMin < gn) bad.add("GPU min " + gpuMin);
                if (gx != null) selGMax = gx;
                if (gn != null) selGMin = gn;
                buildUi();
                String what = I18n.t(defaults ? "defaulted" : "applied");
                if (viaModule) {
                    if ("OK".equals(saveRes)) what = I18n.t("saved_mod", "a", what);
                    else if ("OK_NODAEMON".equals(saveRes)) what = I18n.t("saved_nodaemon", "a", what);
                    else what = I18n.t("save_fail", "a", what, "e", saveRes == null ? "?" : saveRes);
                }
                if (modOld) what = I18n.t("old_short", "a", what);
                if (bad.isEmpty()) toast(what);
                else toast(I18n.t("held", "a", what, "e", String.join(", ", bad)));
            });
        });
    }

    // ------------------------------------------------------------------ ngôn ngữ

    private void pickLang() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("🌐 " + I18n.t("lang_title"))
                .setSingleChoiceItems(I18n.NAMES, I18n.idx(), (d, which) -> {
                    d.dismiss();
                    if (!I18n.LANGS[which].equals(I18n.lang)) applyLang(I18n.LANGS[which]);
                })
                .show();
    }

    /** Đổi ngôn ngữ tại chỗ: dựng lại giao diện, không mở lại app / phiên root. */
    private void applyLang(String l) {
        I18n.set(this, l);
        langBtn.setText("🌐 " + I18n.SHORT[I18n.idx()]);
        if (rootState == 1 && loaded) buildUi();
        else if (rootState == 2) showNoRoot();
        else status.setText(I18n.t("root_wait"));
        toast(I18n.t("lang_set"));
    }

    // ------------------------------------------------------------------ tiện ích

    static String fmt1(double v) {
        String s = String.format(Locale.US, "%.1f", v);
        return I18n.comma() ? s.replace('.', ',') : s;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    int px(int v) {
        return Math.round(v * dp);
    }

    private static String mhz(long khz) {
        return String.valueOf(Math.round(khz / 1000.0));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static long num(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    private static long[] nums(String s) {
        TreeSet<Long> set = new TreeSet<>();
        for (String p : s.trim().split("\\s+")) {
            long n = num(p);
            if (n > 0) set.add(n);
        }
        return toArray(set);
    }

    private static long[] toArray(TreeSet<Long> set) {
        long[] a = new long[set.size()];
        int i = 0;
        for (long v : set) a[i++] = v;
        return a;
    }

    private static int idx(long[] a, long v) {
        int best = 0;
        for (int i = 0; i < a.length; i++) if (Math.abs(a[i] - v) < Math.abs(a[best] - v)) best = i;
        return best;
    }

    private static int pos(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    private static Map<String, String> kv(String out) {
        Map<String, String> m = new HashMap<>();
        for (String line : out.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1).trim());
        }
        return m;
    }
}
