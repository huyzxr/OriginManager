package com.huyzxr.originmanager

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OriginTab { Clocks, Monitor, About }

data class PickerRequest(
    val title: String,
    val items: List<String>,
    val selectedIndex: Int,
    val onPick: (Int) -> Unit,
)

/** Trạng thái trung tâm cho giao diện Glasmio Compose: RootShell, HardwareModel, Biểu đồ 60s, HUD & GitHub. */
class OriginController(private val appCtx: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val uiPrefs = appCtx.getSharedPreferences("ui", 0)
    private val sh = RootShell.shared()
    val model = HardwareModel()
    val aboutRepo = AboutRepo(appCtx)

    // Trạng thái Root & Tải dữ liệu
    var rootState by mutableIntStateOf(0)       // 0 đang xin, 1 có root, 2 không có
    var loaded by mutableStateOf(false)
    var applying by mutableStateOf(false)
    var switchingTk by mutableStateOf(false)
    var togglingBus by mutableStateOf(false)
    var activeTab by mutableStateOf(OriginTab.Clocks)

    // Cờ buộc Compose recompose khi model thay đổi
    var modelVersion by mutableIntStateOf(0)
    var langVersion by mutableIntStateOf(0)
    var telemetry by mutableStateOf<HardwareModel.Telemetry?>(null)

    // Lịch sử biểu đồ 60 giây (giữ bền khi chuyển tab / đổi ngôn ngữ)
    val histTempCpu = mutableStateListOf<Float>()
    val histTempBat = mutableStateListOf<Float>()
    val histPower = mutableStateListOf<Float>()
    val histCpuLoad = mutableStateListOf<Float>()
    val histGpuLoad = mutableStateListOf<Float>()

    // Hồ sơ tự lưu
    var profiles by mutableStateOf<List<HardwareModel.UserProfile>>(emptyList())

    // Cài đặt giao diện Glasmio
    var themeMode by mutableIntStateOf(uiPrefs.getInt("theme_mode", 0)) // 0 System, 1 Light, 2 Dark
    var liquidGlassEnabled by mutableStateOf(uiPrefs.getBoolean("liquid_glass", true))
    var progressiveBlur by mutableStateOf(uiPrefs.getBoolean("progressive_blur", false))
    var reduceTransparency by mutableStateOf(uiPrefs.getBoolean("reduce_transparency", false))

    // HUD nổi
    var hudRunning by mutableStateOf(HudService.isRunning())
    var hudCompact by mutableStateOf(HudService.isCompactPref(appCtx))
    var pendingHudEnable by mutableStateOf(false)

    // GitHub About
    var aboutSnapshot by mutableStateOf(aboutRepo.loadCached())

    // Callback thông báo (hiển thị bằng GlasmioToastHost)
    var onToast: ((String, String?, String?) -> Unit)? = null

    private var pollCmd: String = ""
    private var pollJob: Job? = null
    private var aboutJob: Job? = null

    init {
        I18n.init(appCtx)
        profiles = HardwareModel.loadProfiles(appCtx)
        HudService.setListener { running ->
            scope.launch { hudRunning = running }
        }
    }

    fun emitToast(title: String, subtitle: String? = null, symbol: String? = null) {
        onToast?.invoke(title, subtitle, symbol)
    }

    fun setThemeModePref(mode: Int) {
        themeMode = mode
        uiPrefs.edit().putInt("theme_mode", mode).apply()
    }

    fun setLiquidGlassPref(enabled: Boolean) {
        liquidGlassEnabled = enabled
        uiPrefs.edit().putBoolean("liquid_glass", enabled).apply()
    }

    fun setProgressiveBlurPref(enabled: Boolean) {
        progressiveBlur = enabled
        uiPrefs.edit().putBoolean("progressive_blur", enabled).apply()
    }

    fun setReduceTransparencyPref(enabled: Boolean) {
        reduceTransparency = enabled
        uiPrefs.edit().putBoolean("reduce_transparency", enabled).apply()
    }

    fun setLanguage(code: String) {
        I18n.set(appCtx, code)
        langVersion++
        emitToast(I18n.t("lang_set"), symbol = "globe")
    }

    fun start() {
        loadIfNeeded()
        startPolling()
        startAboutSync()
    }

    fun stop() {
        pollJob?.cancel()
        pollJob = null
        aboutJob?.cancel()
        aboutJob = null
    }

    fun destroy() {
        stop()
        HudService.setListener(null)
        if (!HudService.isRunning()) {
            CoroutineScope(Dispatchers.IO).launch { sh.close() }
        }
        scope.cancel()
    }

    fun onResumeCheckHud() {
        if (pendingHudEnable) {
            pendingHudEnable = false
            if (Settings.canDrawOverlays(appCtx)) {
                startHud()
            } else {
                hudRunning = false
            }
        } else {
            hudRunning = HudService.isRunning()
            hudCompact = HudService.isCompactPref(appCtx)
        }
    }

    fun loadIfNeeded() {
        if (loaded && rootState == 1) return
        retryRoot()
    }

    fun retryRoot() {
        rootState = 0
        scope.launch {
            val out = withContext(Dispatchers.IO) {
                if (!sh.open()) null else sh.run(HardwareModel.READ_ALL)
            }
            if (out == null) {
                rootState = 2
                loaded = false
            } else {
                model.parseStatic(out)
                pollCmd = model.buildPollCmd()
                rootState = 1
                loaded = true
                modelVersion++
                startPolling()
            }
        }
    }

    private fun startPolling() {
        if (pollJob != null || !loaded || rootState != 1) return
        pollJob = scope.launch {
            while (isActive) {
                val cmd = pollCmd
                if (cmd.isNotEmpty()) {
                    val out = withContext(Dispatchers.IO) { sh.run(cmd) }
                    if (out == null) {
                        loaded = false
                        rootState = 2
                        pollJob = null
                        return@launch
                    }
                    val t = model.parseTelemetry(out)
                    telemetry = t
                    HudService.pushFromActivity(model, t)
                    pushHistory(histTempCpu, t.tCpu)
                    pushHistory(histTempBat, t.tBat)
                    if (!t.batWatts.isNaN()) pushHistory(histPower, t.batWatts)
                    if (t.totalCpuLoad >= 0) {
                        pushHistory(histCpuLoad, t.totalCpuLoad.toFloat())
                        pushHistory(histGpuLoad, if (t.gpuLoadPct >= 0) t.gpuLoadPct.toFloat() else Float.NaN)
                    }
                }
                delay(1000)
            }
        }
    }

    private fun startAboutSync() {
        if (aboutJob != null) return
        aboutJob = scope.launch {
            while (isActive) {
                aboutSnapshot = aboutRepo.refresh()
                delay(5 * 60 * 1000L)
            }
        }
    }

    private fun pushHistory(list: MutableList<Float>, value: Float) {
        if (list.size >= 60) list.removeAt(0)
        list.add(value)
    }

    // ---- Chỉnh chọn trên UI (staged, chưa ghi kernel)

    fun setClusterMax(clusterIdx: Int, freqIdx: Int) {
        val c = model.clusters.getOrNull(clusterIdx) ?: return
        if (freqIdx !in c.freqs.indices) return
        c.selMax = c.freqs[freqIdx]
        if (c.selMin > c.selMax) c.selMin = c.selMax
        modelVersion++
    }

    fun setClusterMin(clusterIdx: Int, freqIdx: Int) {
        val c = model.clusters.getOrNull(clusterIdx) ?: return
        if (freqIdx !in c.freqs.indices) return
        c.selMin = c.freqs[freqIdx]
        if (c.selMax < c.selMin) c.selMax = c.selMin
        modelVersion++
    }

    fun setClusterGov(clusterIdx: Int, gov: String) {
        val c = model.clusters.getOrNull(clusterIdx) ?: return
        c.selGov = gov
        modelVersion++
    }

    fun setGpuMax(freqIdx: Int) {
        if (freqIdx !in model.gpuFreqs.indices) return
        model.selGMax = model.gpuFreqs[freqIdx]
        if (model.selGMin > model.selGMax) model.selGMin = model.selGMax
        modelVersion++
    }

    fun setGpuMin(freqIdx: Int) {
        if (freqIdx !in model.gpuFreqs.indices) return
        model.selGMin = model.gpuFreqs[freqIdx]
        if (model.selGMax < model.selGMin) model.selGMax = model.selGMin
        modelVersion++
    }

    fun discardDraft() {
        for (c in model.clusters) {
            c.selMax = c.appliedMax
            c.selMin = c.appliedMin
            c.selGov = c.appliedGov
        }
        model.selGMax = model.appliedGMax
        model.selGMin = model.appliedGMin
        modelVersion++
    }

    fun stagePreset(id: String, label: String) {
        model.stagePreset(id)
        modelVersion++
        emitToast(I18n.t("p_staged", "n", label), symbol = "sparkles")
    }

    fun stageProfile(p: HardwareModel.UserProfile) {
        model.stageUserProfile(p)
        modelVersion++
        emitToast(I18n.t("p_staged", "n", p.name), symbol = "star.fill")
    }

    fun saveProfile(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            emitToast(I18n.t("p_empty_name"), symbol = "exclamationmark.triangle.fill")
            return
        }
        val next = profiles.filterNot { it.name.equals(name, ignoreCase = true) }.toMutableList()
        next.add(0, model.captureProfile(name))
        profiles = next
        HardwareModel.saveProfiles(appCtx, next)
        emitToast(I18n.t("p_saved", "n", name), symbol = "checkmark.circle.fill")
    }

    fun deleteProfile(name: String) {
        val next = profiles.filterNot { it.name == name }
        profiles = next
        HardwareModel.saveProfiles(appCtx, next)
        emitToast(I18n.t("p_deleted", "n", name), symbol = "trash.fill")
    }

    // ---- Ghi xuống kernel / module

    fun apply(defaults: Boolean) {
        if (!loaded || applying) return
        val cmd = StringBuilder()
        val save = StringBuilder()
        val want = HashMap<String, Long>()

        val n = model.clusters.size
        for (i in 0 until n) {
            val c = model.clusters[i]
            if (c.freqs.isEmpty()) continue
            val mx = if (defaults) c.freqs.last() else c.selMax
            val mn = if (defaults) c.freqs.first() else c.selMin
            if (mn > mx) {
                emitToast(I18n.t("min_gt_max", "n", HardwareModel.clusterName(i, n, c)), symbol = "exclamationmark.triangle.fill")
                return
            }
            val p = "${HardwareModel.CPUFREQ}/${c.policy}"
            if (!defaults && c.selGov.isNotEmpty() && c.selGov != c.gov) {
                cmd.append("echo ").append(c.selGov).append(" > ").append(p).append("/scaling_governor\n")
            }
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n")
            cmd.append("echo ").append(mn).append(" > ").append(p).append("/scaling_min_freq\n")
            cmd.append("echo ").append(mx).append(" > ").append(p).append("/scaling_max_freq\n")
            want["${c.policy}_max"] = mx
            want["${c.policy}_min"] = mn
            save.append(' ').append(c.policy).append('=').append(mx).append(' ').append(c.policy).append("_min=").append(mn)
        }

        if (model.hasGpu && model.gpuFreqs.isNotEmpty()) {
            val mx = if (defaults) model.gpuFreqs.last() else model.selGMax
            val mn = if (defaults) model.gpuFreqs.first() else model.selGMin
            if (mn > mx) {
                emitToast(I18n.t("min_gt_max", "n", "GPU"), symbol = "exclamationmark.triangle.fill")
                return
            }
            cmd.append("echo ").append(mx).append(" > ").append(HardwareModel.KGSL).append("/max_clock_mhz\n")
            cmd.append("echo ").append(mn).append(" > ").append(HardwareModel.KGSL).append("/min_clock_mhz\n")
            cmd.append("echo ").append(mx).append(" > ").append(HardwareModel.KGSL).append("/max_clock_mhz\n")
            want["gpu_max"] = mx
            want["gpu_min"] = mn
            save.append(" gpu_max_mhz=").append(mx).append(" gpu_min_mhz=").append(mn)
        }

        val viaModule = model.modPresent
        if (viaModule) {
            cmd.insert(0, "echo \"saveres=$(sh ${HardwareModel.MODDIR}/service.sh --save-clocks$save 2>&1 | tail -n1)\"\n")
        }
        cmd.append("sleep 0.3\n").append(HardwareModel.READ_ALL)
        val fullCmd = cmd.toString()

        applying = true
        scope.launch {
            val out = withContext(Dispatchers.IO) { sh.run(fullCmd) }
            applying = false
            if (out == null) {
                loaded = false
                rootState = 2
                return@launch
            }
            val saveRes = parseKv(out)["saveres"]
            model.parseStatic(out)
            pollCmd = model.buildPollCmd()

            val bad = ArrayList<String>()
            for (c in model.clusters) {
                val mx = want["${c.policy}_max"]
                val mn = want["${c.policy}_min"]
                if (mx != null && mx != c.max) bad.add("${c.policy} max ${HardwareModel.mhz(c.max)}")
                if (mn != null && c.min < mn) bad.add("${c.policy} min ${HardwareModel.mhz(c.min)}")
                if (mx != null) { c.appliedMax = mx; c.selMax = mx }
                if (mn != null) { c.appliedMin = mn; c.selMin = mn }
            }
            val gx = want["gpu_max"]
            val gn = want["gpu_min"]
            if (gx != null && gx != model.gpuMax) bad.add("GPU max ${model.gpuMax}")
            if (gn != null && model.gpuMin < gn) bad.add("GPU min ${model.gpuMin}")
            if (gx != null) { model.appliedGMax = gx; model.selGMax = gx }
            if (gn != null) { model.appliedGMin = gn; model.selGMin = gn }

            modelVersion++
            var msg = I18n.t(if (defaults) "defaulted" else "applied")
            if (viaModule) {
                msg = when (saveRes) {
                    "OK" -> I18n.t("saved_mod", "a", msg)
                    "OK_NODAEMON" -> I18n.t("saved_nodaemon", "a", msg)
                    else -> I18n.t("save_fail", "a", msg, "e", saveRes ?: "?")
                }
            }
            if (model.modOld) msg = I18n.t("old_short", "a", msg)
            if (bad.isEmpty()) {
                emitToast(msg, symbol = "checkmark.circle.fill")
            } else {
                emitToast(I18n.t("held", "a", msg, "e", bad.joinToString(", ")), symbol = "exclamationmark.triangle.fill")
            }
        }
    }

    fun switchThermalKiller(mode: String) {
        if (switchingTk) return
        switchingTk = true
        val cmd = "sh ${HardwareModel.MODDIR}/service.sh --profile $mode 2>&1 | tail -n1"
        scope.launch {
            val (res, fresh) = withContext(Dispatchers.IO) {
                val r = sh.run(cmd)?.trim()
                val f = if (r != null && r.startsWith("OK")) sh.run(HardwareModel.READ_ALL) else null
                r to f
            }
            switchingTk = false
            if (res != null && res.startsWith("OK")) {
                if (fresh != null) {
                    model.parseStatic(fresh)
                    pollCmd = model.buildPollCmd()
                } else {
                    model.modKeep = (mode == "game")
                }
                modelVersion++
                if (res == "OK_NODAEMON") emitToast(I18n.t("nodaemon"), symbol = "exclamationmark.triangle.fill")
                else emitToast(
                    I18n.t(if (mode == "game") "tk_switched_game" else "tk_switched_save"),
                    symbol = if (mode == "game") "gamecontroller.fill" else "leaf.fill",
                )
            } else {
                emitToast(I18n.t("change_fail", "e", res ?: I18n.t("root_lost")), symbol = "xmark.circle.fill")
            }
        }
    }

    fun setBusLock(on: Boolean) {
        if (togglingBus) return
        togglingBus = true
        val cmd = if (model.modPresent) {
            "sh ${HardwareModel.MODDIR}/service.sh --bus-lock ${if (on) 1 else 0} 2>&1 | tail -n1"
        } else {
            val sb = StringBuilder()
            for (b in HardwareModel.BUSES) {
                if (model.bus.containsKey(b)) {
                    sb.append("cat ${HardwareModel.BUS}/$b/${if (on) "hw_max_freq" else "hw_min_freq"} > ${HardwareModel.BUS}/$b/boost_freq\n")
                }
            }
            sb.append("echo OK").toString()
        }
        scope.launch {
            val res = withContext(Dispatchers.IO) { sh.run(cmd)?.trim() }
            togglingBus = false
            if (res != null && res.startsWith("OK")) {
                model.busLock = on
                modelVersion++
                val msg = when {
                    res == "OK_NODAEMON" -> I18n.t("nodaemon")
                    on && model.modPresent && !model.modKeep -> I18n.t("bus_on_save")
                    else -> I18n.t(if (on) "bus_on" else "bus_off")
                }
                emitToast(msg, symbol = if (on) "bolt.fill" else "checkmark.circle.fill")
            } else {
                modelVersion++
                emitToast(
                    I18n.t("change_fail", "e", res?.ifEmpty { I18n.t("no_reply") } ?: I18n.t("root_lost")),
                    symbol = "xmark.circle.fill",
                )
            }
        }
    }

    // ---- HUD nổi

    fun startHud() {
        runCatching {
            appCtx.startService(Intent(appCtx, HudService::class.java))
            hudRunning = true
            emitToast(I18n.t("hud_on"), symbol = "rectangle.on.rectangle")
        }.onFailure {
            hudRunning = false
            emitToast(I18n.t("change_fail", "e", it.message ?: "?"), symbol = "xmark.circle.fill")
        }
    }

    fun stopHud() {
        appCtx.stopService(Intent(appCtx, HudService::class.java))
        hudRunning = false
        emitToast(I18n.t("hud_off"), symbol = "xmark.circle.fill")
    }

    fun setHudCompactMode(compact: Boolean) {
        HudService.setCompactPref(appCtx, compact)
        hudCompact = compact
    }

    private fun parseKv(out: String): Map<String, String> {
        val m = HashMap<String, String>()
        for (line in out.split('\n')) {
            val i = line.indexOf('=')
            if (i > 0) m[line.substring(0, i)] = line.substring(i + 1).trim()
        }
        return m
    }
}

// Bảng màu ngữ nghĩa đồng bộ iOS Light / Dark
object OriginPalette {
    fun green(dark: Boolean) = if (dark) Color(0xFF30D158) else Color(0xFF28B84E)
    fun orange(dark: Boolean) = if (dark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
    fun red(dark: Boolean) = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    fun purple(dark: Boolean) = if (dark) Color(0xFFBF5AF2) else Color(0xFF8E5CFF)
    fun blue(dark: Boolean) = if (dark) Color(0xFF0A84FF) else Color(0xFF007AFF)

    fun tempColor(deg: Float, skinOrBat: Boolean, dark: Boolean, fallback: Color): Color {
        if (deg.isNaN()) return fallback
        return if (skinOrBat) {
            when {
                deg < 38f -> green(dark)
                deg < 43f -> orange(dark)
                else -> red(dark)
            }
        } else {
            when {
                deg < 52f -> green(dark)
                deg < 68f -> orange(dark)
                else -> red(dark)
            }
        }
    }

    fun powerColor(watts: Float, dark: Boolean, fallback: Color): Color {
        if (watts.isNaN()) return fallback
        if (watts >= 0.2f) return green(dark)
        val drain = kotlin.math.abs(watts)
        return when {
            drain <= 3.0f -> green(dark)
            drain <= 5.5f -> orange(dark)
            else -> red(dark)
        }
    }

    fun loadColor(pct: Int, dark: Boolean, normal: Color): Color = when {
        pct < 60 -> normal
        pct < 85 -> orange(dark)
        else -> red(dark)
    }
}
