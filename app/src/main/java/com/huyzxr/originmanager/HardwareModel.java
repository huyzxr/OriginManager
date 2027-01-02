package com.huyzxr.originmanager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/** Quản lý cấu trúc phần cứng (CPU/GPU/Bus/Thermal/Battery), tính % tải CPU, Presets & Hồ sơ tự lưu. */
public final class HardwareModel {
    static final String CPUFREQ = "/sys/devices/system/cpu/cpufreq";
    static final String KGSL = "/sys/class/kgsl/kgsl-3d0";
    static final String MODDIR = "/data/adb/modules/vivo_iqoo_thermal_killer";
    static final String CONF = "/data/adb/.vivo_thermal_killer.conf";
    static final String SAVED = "/data/adb/.vivo_thermal_killer_clocks";
    static final String BUS = "/sys/devices/system/cpu/bus_dcvs";
    static final String BUS_FILE = "/data/adb/.vivo_thermal_killer_bus";
    static final String[] BUSES = {"DDR", "LLCC", "L3"};
    static final int MOD_MIN_CODE = 43;

    /** Lệnh đọc thông tin tĩnh + mức đang áp dụng (lúc mở app / sau khi áp dụng). */
    static final String READ_ALL =
            "for p in " + CPUFREQ + "/policy*; do\n" +
            " [ -d \"$p\" ] || continue\n" +
            " echo \"P=${p##*/}\"\n" +
            " echo \"cpus=$(cat $p/related_cpus 2>/dev/null)\"\n" +
            " echo \"avail=$(cat $p/scaling_available_frequencies 2>/dev/null) $(cat $p/scaling_boost_frequencies 2>/dev/null)\"\n" +
            " echo \"govs=$(cat $p/scaling_available_governors 2>/dev/null)\"\n" +
            " echo \"gov=$(cat $p/scaling_governor 2>/dev/null)\"\n" +
            " echo \"hwmin=$(cat $p/cpuinfo_min_freq 2>/dev/null)\"\n" +
            " echo \"hwmax=$(cat $p/cpuinfo_max_freq 2>/dev/null)\"\n" +
            " echo \"max=$(cat $p/scaling_max_freq 2>/dev/null)\"\n" +
            " echo \"min=$(cat $p/scaling_min_freq 2>/dev/null)\"\n" +
            "done\n" +
            "K=" + KGSL + "\n" +
            "if [ -r $K/max_clock_mhz ]; then\n" +
            " echo \"G=1\"\n" +
            " echo \"gfreqs=$(cat $K/freq_table_mhz 2>/dev/null)\"\n" +
            " echo \"gmax=$(cat $K/max_clock_mhz 2>/dev/null)\"\n" +
            " echo \"gmin=$(cat $K/min_clock_mhz 2>/dev/null)\"\n" +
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
            "echo \"bus_$b=$(cat " + BUS + "/$b/hw_min_freq 2>/dev/null) $(cat " + BUS + "/$b/hw_max_freq 2>/dev/null) $(cat " + BUS + "/$b/boost_freq 2>/dev/null)\"; done\n" +
            "echo \"buslock=$(cat " + BUS_FILE + " 2>/dev/null)\"\n" +
            "echo \"soc=$(getprop ro.soc.model 2>/dev/null) $(cat /sys/devices/soc0/machine 2>/dev/null)\"\n" +
            "echo \"kern=$(uname -r 2>/dev/null)\"\n" +
            "while read a b; do case \"$a\" in cpu*) echo \"stat_$a $b\" ;; *) break ;; esac; done < /proc/stat 2>/dev/null\n";

    public static final class Cluster {
        String policy, cpus, gov;
        int[] cpuIds = new int[0];
        long[] freqs = new long[0];
        String[] govs = new String[0];
        long hwMin, hwMax, max, min;
        // mức đang áp dụng (dùng để biết người dùng đã chỉnh gì chưa)
        long appliedMax, appliedMin;
        String appliedGov = "";
        // mức người dùng đang chọn trên giao diện
        long selMax, selMin;
        String selGov = "";
    }

    public static final class Telemetry {
        final Map<String, Long> curFreqs = new HashMap<>();      // policy -> kHz
        final Map<String, Integer> clusterLoad = new HashMap<>();// policy -> 0..100
        int totalCpuLoad = -1;
        long gpuClkMhz = -1;
        int gpuLoadPct = -1;
        final Map<String, Long> busCur = new HashMap<>();        // DDR/LLCC/L3 -> kHz
        float tCpu = Float.NaN, tGpu = Float.NaN, tSkin = Float.NaN, tBat = Float.NaN;
        int batCap = -1;
        String batStatus = "";
        float batWatts = Float.NaN;
        int batMa = 0;
        float batVolts = Float.NaN;
        long memTotalKb = 0, memAvailKb = 0;
        long uptimeSec = 0;
    }

    public static final class UserProfile {
        String name;
        final Map<String, long[]> cpu = new HashMap<>();   // policy -> {max, min}
        final Map<String, String> gov = new HashMap<>();
        long gpuMax, gpuMin;
    }

    final List<Cluster> clusters = new ArrayList<>();
    boolean hasGpu;
    long[] gpuFreqs = new long[0];
    long gpuHwMin, gpuHwMax, gpuMax, gpuMin;
    long appliedGMax, appliedGMin;
    long selGMax, selGMin;
    String gpuModel = "";

    final Map<String, String> saved = new HashMap<>();
    final Map<String, long[]> bus = new HashMap<>();
    boolean busLock;
    final Map<String, String> tz = new HashMap<>();

    boolean modPresent, modKeep, modOld;
    String modVer = "";
    String socName = "";
    String kernelVer = "";

    // Trạng thái /proc/stat lần trước để tính delta % tải CPU
    private final Map<String, long[]> prevCpuStat = new HashMap<>();

    void parseStatic(String out) {
        clusters.clear();
        tz.clear();
        saved.clear();
        bus.clear();
        busLock = false;
        hasGpu = false;
        modPresent = false;
        modKeep = false;
        modOld = false;
        modVer = "";
        long modCode = 0;
        Cluster c = null;

        for (String line : out.split("\n")) {
            if (line.startsWith("stat_")) {
                seedCpuStatLine(line.substring(5).trim());
                continue;
            }
            int i = line.indexOf('=');
            if (i <= 0) continue;
            String k = line.substring(0, i), v = line.substring(i + 1).trim();
            switch (k) {
                case "P": c = new Cluster(); c.policy = v; clusters.add(c); break;
                case "cpus":
                    if (c != null) {
                        c.cpus = v;
                        c.cpuIds = intList(v);
                    }
                    break;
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
                    modVer = a.length > 1 ? a[1] : "";
                    break;
                }
                case "conf": modKeep = !v.contains("clock_keep=0"); break;
                case "buslock": busLock = v.equals("1"); break;
                case "soc": socName = v; break;
                case "kern": kernelVer = v; break;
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

        for (Cluster x : clusters) {
            TreeSet<Long> set = new TreeSet<>();
            for (long f : x.freqs) set.add(f);
            if (x.hwMin > 0) set.add(x.hwMin);
            if (x.hwMax > 0) set.add(x.hwMax);
            if (x.max > 0) set.add(x.max);
            if (x.min > 0) set.add(x.min);
            x.freqs = toArray(set);
            if (x.freqs.length > 0) {
                if (x.hwMin <= 0) x.hwMin = x.freqs[0];
                if (x.hwMax <= 0) x.hwMax = x.freqs[x.freqs.length - 1];
            }
            long sm = modPresent ? num(nz(saved.get(x.policy))) : 0;
            long sn = modPresent ? num(nz(saved.get(x.policy + "_min"))) : 0;
            x.appliedMax = nearest(x.freqs, sm > 0 ? sm : x.max);
            x.appliedMin = nearest(x.freqs, sn > 0 ? sn : x.min);
            if (x.appliedMin > x.appliedMax) x.appliedMin = x.appliedMax;
            x.appliedGov = x.gov == null ? "" : x.gov;
            x.selMax = x.appliedMax;
            x.selMin = x.appliedMin;
            x.selGov = x.appliedGov;
        }

        TreeSet<Long> g = new TreeSet<>();
        for (long f : gpuFreqs) g.add(f);
        if (gpuMax > 0) g.add(gpuMax);
        if (gpuMin > 0) g.add(gpuMin);
        gpuFreqs = toArray(g);
        if (gpuFreqs.length > 0) {
            gpuHwMin = gpuFreqs[0];
            gpuHwMax = gpuFreqs[gpuFreqs.length - 1];
        }
        long gs = modPresent ? num(nz(saved.get("gpu_max_mhz"))) : 0;
        long gn = modPresent ? num(nz(saved.get("gpu_min_mhz"))) : 0;
        appliedGMax = nearest(gpuFreqs, gs > 0 ? gs : gpuMax);
        appliedGMin = nearest(gpuFreqs, gn > 0 ? gn : gpuMin);
        if (appliedGMin > appliedGMax) appliedGMin = appliedGMax;
        selGMax = appliedGMax;
        selGMin = appliedGMin;

        if (socName.isEmpty() && Build.VERSION.SDK_INT >= 31) {
            try { socName = Build.SOC_MODEL; } catch (Throwable ignored) { }
        }
    }

    String buildPollCmd() {
        StringBuilder r = new StringBuilder();
        r.append("for p in ").append(CPUFREQ).append("/policy*; do [ -r $p/scaling_cur_freq ] && read v < $p/scaling_cur_freq && echo \"cf_${p##*/}=$v\"; done\n");
        if (hasGpu) {
            r.append("[ -r ").append(KGSL).append("/gpuclk ] && read v < ").append(KGSL).append("/gpuclk && echo \"gpu=$v\"\n");
            r.append("[ -r ").append(KGSL).append("/gpu_busy_percentage ] && read v < ").append(KGSL).append("/gpu_busy_percentage && echo \"gpul=$v\"\n");
        }
        String cpuT = tz.containsKey("cpuss-1") ? tz.get("cpuss-1") : tz.get("cpuss-0");
        if (cpuT != null) r.append("[ -r ").append(cpuT).append(" ] && read v < ").append(cpuT).append(" && echo \"tcpu=$v\"\n");
        if (tz.get("gpuss-0") != null) r.append("[ -r ").append(tz.get("gpuss-0")).append(" ] && read v < ").append(tz.get("gpuss-0")).append(" && echo \"tgpu=$v\"\n");
        if (tz.get("msm-skin-therm") != null) r.append("[ -r ").append(tz.get("msm-skin-therm")).append(" ] && read v < ").append(tz.get("msm-skin-therm")).append(" && echo \"tskin=$v\"\n");
        r.append("B=/sys/class/power_supply/battery\n");
        r.append("[ -r $B/temp ] && read v < $B/temp && echo \"tbat=$v\"\n");
        r.append("[ -r $B/capacity ] && read v < $B/capacity && echo \"bcap=$v\"\n");
        r.append("[ -r $B/status ] && read v < $B/status && echo \"bstat=$v\"\n");
        r.append("[ -r $B/current_now ] && read v < $B/current_now && echo \"bcur=$v\"\n");
        r.append("[ -r $B/voltage_now ] && read v < $B/voltage_now && echo \"bvol=$v\"\n");
        for (String b : BUSES) {
            if (bus.containsKey(b))
                r.append("[ -r ").append(BUS).append('/').append(b).append("/cur_freq ] && read v < ").append(BUS).append('/').append(b).append("/cur_freq && echo \"bcur_").append(b).append("=$v\"\n");
        }
        r.append("while read a b; do case \"$a\" in cpu*) echo \"stat_$a $b\" ;; *) break ;; esac; done < /proc/stat 2>/dev/null\n");
        r.append("while read a b c; do case \"$a\" in MemTotal:) echo \"MemTotal=$b\" ;; MemAvailable:) echo \"MemAvailable=$b\"; break ;; esac; done < /proc/meminfo 2>/dev/null\n");
        r.append("read u _ < /proc/uptime 2>/dev/null && echo \"up=$u\"\n");
        return r.toString();
    }

    Telemetry parseTelemetry(String out) {
        Telemetry t = new Telemetry();
        Map<String, Integer> perCoreLoad = new HashMap<>();
        long rawCurr = Long.MIN_VALUE, rawVolt = Long.MIN_VALUE;

        for (String line : out.split("\n")) {
            if (line.startsWith("stat_")) {
                parseCpuStatLine(line.substring(5).trim(), perCoreLoad, t);
                continue;
            }
            int i = line.indexOf('=');
            if (i <= 0) continue;
            String k = line.substring(0, i).trim();
            String v = line.substring(i + 1).trim();
            if (k.startsWith("cf_")) {
                t.curFreqs.put(k.substring(3), num(v));
            } else if (k.startsWith("bcur_")) {
                t.busCur.put(k.substring(5), num(v));
            } else {
                switch (k) {
                    case "gpu": t.gpuClkMhz = num(v) / 1000000L; break;
                    case "gpul": t.gpuLoadPct = clampPct((int) num(v.replace("%", "").trim())); break;
                    case "tcpu": t.tCpu = parseTemp(v, false); break;
                    case "tgpu": t.tGpu = parseTemp(v, false); break;
                    case "tskin": t.tSkin = parseTemp(v, false); break;
                    case "tbat": t.tBat = parseTemp(v, true); break;
                    case "bcap": t.batCap = (int) num(v); break;
                    case "bstat": t.batStatus = v; break;
                    case "bcur": rawCurr = signedNum(v); break;
                    case "bvol": rawVolt = signedNum(v); break;
                    case "MemTotal": t.memTotalKb = num(v.replace("kB", "").trim()); break;
                    case "MemAvailable": t.memAvailKb = num(v.replace("kB", "").trim()); break;
                    case "up": {
                        int dot = v.indexOf('.');
                        t.uptimeSec = num(dot > 0 ? v.substring(0, dot) : v);
                        break;
                    }
                }
            }
        }

        // Tính tải từng cụm từ danh sách core thuộc cụm
        for (Cluster c : clusters) {
            if (c.cpuIds.length == 0) continue;
            int sum = 0, cnt = 0;
            for (int id : c.cpuIds) {
                Integer ld = perCoreLoad.get("cpu" + id);
                if (ld != null) { sum += ld; cnt++; }
            }
            if (cnt > 0) t.clusterLoad.put(c.policy, clampPct(Math.round(sum / (float) cnt)));
        }

        // Tính công suất pin (W) & dòng (mA) & áp (V)
        if (rawVolt > 0) {
            double volts = rawVolt > 100_000 ? rawVolt / 1_000_000.0 : (rawVolt > 1_000 ? rawVolt / 1_000.0 : rawVolt);
            t.batVolts = (float) volts;
            if (rawCurr != Long.MIN_VALUE) {
                double amps = Math.abs(rawCurr) > 25_000 ? Math.abs(rawCurr) / 1_000_000.0 : Math.abs(rawCurr) / 1_000.0;
                double watts = volts * amps;
                int ma = (int) Math.round(amps * 1000.0);
                if ("Full".equalsIgnoreCase(t.batStatus)) {
                    t.batWatts = 0f;
                    t.batMa = 0;
                } else if ("Charging".equalsIgnoreCase(t.batStatus)) {
                    t.batWatts = (float) watts;
                    t.batMa = ma;
                } else {
                    t.batWatts = (float) (-watts);
                    t.batMa = -ma;
                }
            }
        }
        return t;
    }

    private void seedCpuStatLine(String line) {
        String[] parts = line.split("\\s+");
        if (parts.length < 5) return;
        long user = num(parts[1]), nice = num(parts[2]), sys = num(parts[3]), idle = num(parts[4]);
        long iowait = parts.length > 5 ? num(parts[5]) : 0;
        long irq = parts.length > 6 ? num(parts[6]) : 0;
        long softirq = parts.length > 7 ? num(parts[7]) : 0;
        long steal = parts.length > 8 ? num(parts[8]) : 0;
        long idleAll = idle + iowait;
        long total = user + nice + sys + idleAll + irq + softirq + steal;
        prevCpuStat.put(parts[0], new long[]{total, idleAll});
    }

    private void parseCpuStatLine(String line, Map<String, Integer> perCore, Telemetry t) {
        String[] parts = line.split("\\s+");
        if (parts.length < 5) return;
        String name = parts[0];
        long user = num(parts[1]), nice = num(parts[2]), sys = num(parts[3]), idle = num(parts[4]);
        long iowait = parts.length > 5 ? num(parts[5]) : 0;
        long irq = parts.length > 6 ? num(parts[6]) : 0;
        long softirq = parts.length > 7 ? num(parts[7]) : 0;
        long steal = parts.length > 8 ? num(parts[8]) : 0;
        long idleAll = idle + iowait;
        long total = user + nice + sys + idleAll + irq + softirq + steal;

        long[] prev = prevCpuStat.get(name);
        prevCpuStat.put(name, new long[]{total, idleAll});
        if (prev != null) {
            long dt = total - prev[0];
            long di = idleAll - prev[1];
            if (dt > 0) {
                int pct = clampPct((int) Math.round(100.0 * (dt - di) / dt));
                if ("cpu".equals(name)) t.totalCpuLoad = pct;
                else perCore.put(name, pct);
            }
        }
    }

    boolean isDirty() {
        for (Cluster c : clusters) {
            if (c.selMax != c.appliedMax || c.selMin != c.appliedMin) return true;
            if (!nz(c.selGov).equals(nz(c.appliedGov))) return true;
        }
        if (hasGpu && gpuFreqs.length > 0) {
            if (selGMax != appliedGMax || selGMin != appliedGMin) return true;
        }
        return false;
    }

    boolean allBusBoosted() {
        for (long[] b : bus.values()) if (b[2] != b[1]) return false;
        return !bus.isEmpty();
    }

    /** Nạp preset tích hợp vào selMax/selMin (chưa ghi kernel, chờ user bấm Áp dụng). */
    void stagePreset(String id) {
        int n = clusters.size();
        for (int i = 0; i < n; i++) {
            Cluster c = clusters.get(i);
            if (c.freqs.length == 0) continue;
            long lo = c.freqs[0], hi = c.freqs[c.freqs.length - 1];
            boolean isLittle = (i == 0 && n > 1);
            boolean isPrime = (i == n - 1 && c.cpuIds.length == 1 && n > 1);

            switch (id) {
                case "save":
                    c.selMin = lo;
                    c.selMax = nearest(c.freqs, Math.round(hi * 0.76));
                    break;
                case "smooth":
                    c.selMax = hi;
                    if (isLittle) c.selMin = nearest(c.freqs, Math.min(787_200L, Math.round(hi * 0.42)));
                    else if (isPrime) c.selMin = lo;
                    else c.selMin = nearest(c.freqs, Math.min(633_600L, Math.round(hi * 0.25)));
                    break;
                case "game":
                    c.selMax = hi;
                    if (isLittle) c.selMin = nearest(c.freqs, Math.round(hi * 0.50));
                    else if (isPrime) c.selMin = nearest(c.freqs, Math.round(hi * 0.21));
                    else c.selMin = nearest(c.freqs, Math.round(hi * 0.34));
                    break;
                case "max":
                    c.selMax = hi;
                    c.selMin = hi;
                    break;
            }
            if (c.selMin > c.selMax) c.selMin = c.selMax;
        }
        if (hasGpu && gpuFreqs.length > 0) {
            long lo = gpuFreqs[0], hi = gpuFreqs[gpuFreqs.length - 1];
            switch (id) {
                case "save":
                    selGMin = lo;
                    selGMax = nearest(gpuFreqs, Math.round(hi * 0.62));
                    break;
                case "smooth":
                    selGMax = hi;
                    selGMin = gpuFreqs.length > 1 ? gpuFreqs[1] : lo;
                    break;
                case "game":
                    selGMax = hi;
                    selGMin = nearest(gpuFreqs, Math.round(hi * 0.45));
                    break;
                case "max":
                    selGMax = hi;
                    selGMin = hi;
                    break;
            }
            if (selGMin > selGMax) selGMin = selGMax;
        }
    }

    /** 0 = ổn, 1 = sàn khá cao, 2 = đang khóa full max. */
    int clusterWarning(Cluster c, int idx) {
        if (c.freqs.length <= 1 || c.hwMax <= 0) return 0;
        if (c.selMin == c.selMax && c.selMin >= c.hwMax) return 2;
        int n = clusters.size();
        boolean isLittle = (idx == 0 && n > 1);
        boolean isPrime = (idx == n - 1 && c.cpuIds.length == 1 && n > 1);
        double threshold = isLittle ? 0.80 : (isPrime ? 0.45 : 0.60);
        if (c.selMin >= Math.round(c.hwMax * threshold)) return 1;
        return 0;
    }

    int gpuWarning() {
        if (!hasGpu || gpuFreqs.length <= 1 || gpuHwMax <= 0) return 0;
        if (selGMin == selGMax && selGMin >= gpuHwMax) return 2;
        if (selGMin >= Math.round(gpuHwMax * 0.55)) return 1;
        return 0;
    }

    // --------------------------------------------------------- Hồ sơ tự lưu (JSON)

    static List<UserProfile> loadProfiles(Context ctx) {
        List<UserProfile> list = new ArrayList<>();
        String raw = ctx.getSharedPreferences("profiles", 0).getString("list", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                UserProfile p = new UserProfile();
                p.name = o.optString("name", "");
                if (p.name.isEmpty()) continue;
                JSONObject cpu = o.optJSONObject("cpu");
                if (cpu != null) {
                    Iterator<String> it = cpu.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        JSONObject item = cpu.optJSONObject(k);
                        if (item != null) {
                            p.cpu.put(k, new long[]{item.optLong("max"), item.optLong("min")});
                            String g = item.optString("gov", "");
                            if (!g.isEmpty()) p.gov.put(k, g);
                        }
                    }
                }
                p.gpuMax = o.optLong("gpuMax", 0);
                p.gpuMin = o.optLong("gpuMin", 0);
                list.add(p);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    static void saveProfiles(Context ctx, List<UserProfile> list) {
        JSONArray arr = new JSONArray();
        try {
            for (UserProfile p : list) {
                JSONObject o = new JSONObject();
                o.put("name", p.name);
                JSONObject cpu = new JSONObject();
                for (Map.Entry<String, long[]> e : p.cpu.entrySet()) {
                    JSONObject item = new JSONObject();
                    item.put("max", e.getValue()[0]);
                    item.put("min", e.getValue()[1]);
                    String g = p.gov.get(e.getKey());
                    if (g != null) item.put("gov", g);
                    cpu.put(e.getKey(), item);
                }
                o.put("cpu", cpu);
                o.put("gpuMax", p.gpuMax);
                o.put("gpuMin", p.gpuMin);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        ctx.getSharedPreferences("profiles", 0).edit().putString("list", arr.toString()).apply();
    }

    UserProfile captureProfile(String name) {
        UserProfile p = new UserProfile();
        p.name = name;
        for (Cluster c : clusters) {
            p.cpu.put(c.policy, new long[]{c.selMax, c.selMin});
            if (c.selGov != null && !c.selGov.isEmpty()) p.gov.put(c.policy, c.selGov);
        }
        p.gpuMax = selGMax;
        p.gpuMin = selGMin;
        return p;
    }

    void stageUserProfile(UserProfile p) {
        for (Cluster c : clusters) {
            long[] mm = p.cpu.get(c.policy);
            if (mm != null && c.freqs.length > 0) {
                c.selMax = nearest(c.freqs, mm[0]);
                c.selMin = nearest(c.freqs, mm[1]);
                if (c.selMin > c.selMax) c.selMin = c.selMax;
            }
            String g = p.gov.get(c.policy);
            if (g != null && hasGov(c, g)) c.selGov = g;
        }
        if (hasGpu && gpuFreqs.length > 0 && p.gpuMax > 0) {
            selGMax = nearest(gpuFreqs, p.gpuMax);
            selGMin = nearest(gpuFreqs, p.gpuMin > 0 ? p.gpuMin : gpuFreqs[0]);
            if (selGMin > selGMax) selGMin = selGMax;
        }
    }

    private static boolean hasGov(Cluster c, String g) {
        for (String x : c.govs) if (x.equals(g)) return true;
        return false;
    }

    // --------------------------------------------------------- Tiện ích

    static String clusterName(int i, int n, Cluster c) {
        if (n == 1) return "CPU";
        if (i == 0) return I18n.t("c_eff");
        if (i == n - 1 && c.cpuIds.length == 1) return I18n.t("c_prime");
        return I18n.t("c_perf");
    }

    static String cpuRange(String cpus) {
        if (cpus == null || cpus.trim().isEmpty()) return "?";
        String[] a = cpus.trim().split("\\s+");
        return a.length == 1 ? a[0] : a[0] + "–" + a[a.length - 1];
    }

    static String mhz(long khz) {
        return String.valueOf(Math.round(khz / 1000.0));
    }

    static String fmt1(double v) {
        String s = String.format(Locale.US, "%.1f", v);
        return I18n.comma() ? s.replace('.', ',') : s;
    }

    static String fmtUptime(long sec) {
        if (sec <= 0) return "–";
        long d = sec / 86400;
        long h = (sec % 86400) / 3600;
        long m = (sec % 3600) / 60;
        if (d > 0) return d + "d " + h + "h " + m + "m";
        if (h > 0) return h + "h " + m + "m";
        return m + "m " + (sec % 60) + "s";
    }

    static String nz(String s) {
        return s == null ? "" : s;
    }

    static long num(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    static long signedNum(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return Long.MIN_VALUE; }
    }

    static float parseTemp(String raw, boolean battery) {
        long n = signedNum(raw);
        if (n == Long.MIN_VALUE || n == 0) return Float.NaN;
        if (Math.abs(n) > 1000) return n / 1000f;
        if (battery || Math.abs(n) > 150) return n / 10f;
        return (float) n;
    }

    static int clampPct(int p) {
        return Math.max(0, Math.min(100, p));
    }

    static long[] nums(String s) {
        TreeSet<Long> set = new TreeSet<>();
        for (String p : s.trim().split("\\s+")) {
            long n = num(p);
            if (n > 0) set.add(n);
        }
        return toArray(set);
    }

    static int[] intList(String s) {
        if (s == null || s.trim().isEmpty()) return new int[0];
        String[] a = s.trim().split("\\s+");
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = (int) num(a[i]);
        return r;
    }

    static long[] nums3(String s) {
        String[] a = s.trim().split("\\s+");
        if (a.length < 3) return null;
        return new long[]{num(a[0]), num(a[1]), num(a[2])};
    }

    static long[] toArray(TreeSet<Long> set) {
        long[] a = new long[set.size()];
        int i = 0;
        for (long v : set) a[i++] = v;
        return a;
    }

    static int idx(long[] a, long v) {
        if (a.length == 0) return 0;
        int best = 0;
        for (int i = 1; i < a.length; i++) {
            if (Math.abs(a[i] - v) < Math.abs(a[best] - v)) best = i;
        }
        return best;
    }

    static long nearest(long[] a, long v) {
        return a.length == 0 ? v : a[idx(a, v)];
    }
}
