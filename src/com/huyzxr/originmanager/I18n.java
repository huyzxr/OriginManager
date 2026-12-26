package com.huyzxr.originmanager;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Từ điển 4 ngôn ngữ: Tiếng Việt, English, 中文（简体）, Русский. Đổi ngay trong app, nhớ lựa chọn. */
final class I18n {
    static final String[] LANGS = {"vi", "en", "zh", "ru"};
    static final String[] NAMES = {"Tiếng Việt", "English", "中文（简体）", "Русский"};
    static final String[] SHORT = {"VI", "EN", "中", "RU"};

    static String lang = "vi";
    private static final Map<String, String[]> D = new HashMap<>();

    private static void p(String k, String vi, String en, String zh, String ru) {
        D.put(k, new String[]{vi, en, zh, ru});
    }

    static {
        // ---- trạng thái / root
        p("root_wait", "Đang xin quyền root…", "Requesting root access…", "正在请求 root 权限…", "Запрос root-доступа…");
        p("root_ok", "● Root: đã cấp", "● Root: granted", "● Root：已授权", "● Root: предоставлен");
        p("no_root", "● Chưa có quyền root", "● No root access", "● 未获得 root 权限", "● Нет root-доступа");
        p("no_root_msg",
                "Mở SukiSU → Siêu người dùng → bật quyền root cho OriginManager, rồi bấm Thử lại.",
                "Open SukiSU → Superuser → grant root to OriginManager, then tap Retry.",
                "打开 SukiSU → 超级用户 → 为 OriginManager 授予 root 权限，然后点击“重试”。",
                "Откройте SukiSU → Суперпользователь → выдайте root для OriginManager и нажмите «Повторить».");
        p("retry", "Thử lại", "Retry", "重试", "Повторить");
        p("root_lost", "mất quyền root", "root access lost", "root 权限丢失", "root-доступ потерян");

        // ---- nhiệt độ
        p("t_cpu", "CPU", "CPU", "CPU", "CPU");
        p("t_gpu", "GPU", "GPU", "GPU", "GPU");
        p("t_skin", "Vỏ máy", "Skin", "机身", "Корпус");
        p("t_bat", "Pin", "Battery", "电池", "Батарея");

        // ---- CPU / GPU
        p("c_eff", "Cụm tiết kiệm", "Little cluster", "小核簇", "Малый кластер");
        p("c_perf", "Cụm hiệu năng", "Big cluster", "大核簇", "Большой кластер");
        p("c_prime", "Cụm Prime", "Prime cluster", "超大核", "Prime-кластер");
        p("cpus", "CPU {x}", "CPU {x}", "CPU {x}", "CPU {x}");
        p("max", "Tối đa", "Maximum", "最高", "Максимум");
        p("min", "Tối thiểu", "Minimum", "最低", "Минимум");
        p("governor", "Governor", "Governor", "调速器", "Регулятор");
        p("b_default", "Mặc định", "Default", "默认", "По умолчанию");
        p("b_apply", "Áp dụng", "Apply", "应用", "Применить");

        // ---- ghi chú module
        p("note_keep",
                "Bấm Áp dụng để lưu vào module Thermal Killer: module giữ đúng mức bạn chọn (cả sau khi root lại).",
                "Tap Apply to save to the Thermal Killer module: it keeps exactly the clocks you choose (even after re-rooting).",
                "点击“应用”即可保存到 Thermal Killer 模块：模块会保持你选择的频率（重新 root 后依然有效）。",
                "Нажмите «Применить», чтобы сохранить в модуль Thermal Killer: он удерживает выбранные частоты (даже после повторного root).");
        p("note_save",
                "Module Thermal Killer đang ở chế độ Tiết kiệm (không giữ xung): vivo có thể tự đổi lại mức xung. Chuyển sang 🎮 Chơi game trong WebUI của module để giữ mức này.",
                "The Thermal Killer module is in Power saving mode (clocks not kept): vivo may change them back. Switch to 🎮 Gaming in the module's WebUI to keep these clocks.",
                "Thermal Killer 模块处于省电模式（不保持频率）：vivo 可能会改回频率。在模块 WebUI 中切换到 🎮 游戏模式即可保持。",
                "Модуль Thermal Killer в режиме «Экономия» (частоты не удерживаются): vivo может вернуть их. Включите 🎮 «Игры» в WebUI модуля, чтобы сохранить их.");
        p("note_old", "Module Thermal Killer {v} đã cũ: app chưa lưu được xung vào module và module có thể kéo xung về mức cũ. Hãy cập nhật module lên v2.9.14 trở lên.",
                "Thermal Killer module {v} is outdated: the app can't save clocks to it and it may pull clocks back. Please update the module to v2.9.14 or newer.",
                "Thermal Killer 模块 {v} 版本过旧：应用无法把频率保存到模块，模块还可能把频率改回去。请将模块更新到 v2.9.14 或更高版本。",
                "Модуль Thermal Killer {v} устарел: приложение не может сохранить в него частоты, и он может вернуть старые. Обновите модуль до v2.9.14 или новее.");
        p("old_short", "{a} — module cũ, hãy cập nhật lên v2.9.14+", "{a} — module outdated, update to v2.9.14+",
                "{a} — 模块过旧，请更新到 v2.9.14+", "{a} — модуль устарел, обновите до v2.9.14+");
        p("no_reply", "không có phản hồi", "no response", "无响应", "нет ответа");
        p("note_nomod", "Mức xung sẽ về mặc định sau khi khởi động lại máy.",
                "Clocks reset to default after a reboot.", "重启后频率将恢复默认。",
                "После перезагрузки частоты вернутся к стандартным.");

        // ---- bus bộ nhớ
        p("bus_title", "Bus bộ nhớ", "Memory bus", "内存总线", "Шина памяти");
        p("bus_sub", "RAM & bộ đệm · tốc độ hiện tại / tối đa", "RAM & caches · current / max speed",
                "内存与缓存 · 当前 / 最高频率", "ОЗУ и кэши · текущая / макс. частота");
        p("bus_DDR", "RAM (DDR)", "RAM (DDR)", "内存 (DDR)", "ОЗУ (DDR)");
        p("bus_LLCC", "Bộ đệm LLCC", "LLCC cache", "LLCC 缓存", "Кэш LLCC");
        p("bus_L3", "Bộ đệm L3", "L3 cache", "L3 缓存", "Кэш L3");
        p("bus_lock", "Khoá ở mức cao nhất", "Lock at maximum", "锁定在最高频率", "Зафиксировать на максимуме");
        p("bus_lock_mod", "Khung hình đều hơn, tốn pin hơn. Tự thả khi tắt màn hình hoặc ở chế độ Tiết kiệm.",
                "Smoother frame pacing, more battery use. Released when the screen is off or in Power saving mode.",
                "帧率更稳定，但更耗电。熄屏或省电模式下自动释放。",
                "Ровнее кадры, выше расход батареи. Снимается при выключенном экране и в режиме «Экономия».");
        p("bus_lock_nomod", "Khung hình đều hơn, tốn pin hơn. Mất khi khởi động lại.",
                "Smoother frame pacing, more battery use. Lost after a reboot.",
                "帧率更稳定，但更耗电。重启后失效。",
                "Ровнее кадры, выше расход батареи. Сбрасывается после перезагрузки.");
        p("bus_on", "Đã khoá bus bộ nhớ ở mức cao nhất", "Memory bus locked at maximum", "内存总线已锁定在最高频率", "Шина памяти зафиксирована на максимуме");
        p("bus_off", "Đã bỏ khoá bus bộ nhớ", "Memory bus unlocked", "已解除内存总线锁定", "Фиксация шины памяти снята");
        p("bus_on_save", "Đã bật — sẽ có hiệu lực khi module ở chế độ 🎮 Chơi game",
                "Enabled — takes effect when the module is in 🎮 Gaming mode",
                "已开启 — 模块处于 🎮 游戏模式时生效",
                "Включено — заработает, когда модуль в режиме 🎮 «Игры»");
        p("nodaemon", "Đã lưu, nhưng tiến trình nền module chưa chạy", "Saved, but the module daemon is not running",
                "已保存，但模块后台进程未运行", "Сохранено, но служба модуля не запущена");
        p("change_fail", "Không đổi được: {e}", "Could not change: {e}", "无法更改：{e}", "Не удалось изменить: {e}");

        // ---- áp dụng
        p("min_gt_max", "Tối thiểu phải ≤ tối đa ({n})", "Minimum must be ≤ maximum ({n})", "最低频率必须 ≤ 最高频率（{n}）", "Минимум должен быть ≤ максимума ({n})");
        p("applied", "Đã áp dụng", "Applied", "已应用", "Применено");
        p("defaulted", "Đã đặt về mặc định", "Reset to default", "已恢复默认", "Сброшено к стандартным");
        p("saved_mod", "{a} và lưu vào module", "{a} and saved to the module", "{a}并已保存到模块", "{a} и сохранено в модуль");
        p("saved_nodaemon", "{a} (đã lưu, tiến trình nền module chưa chạy)", "{a} (saved, module daemon not running)",
                "{a}（已保存，模块后台进程未运行）", "{a} (сохранено, служба модуля не запущена)");
        p("save_fail", "{a} — module không lưu được: {e}", "{a} — module could not save: {e}", "{a} — 模块保存失败：{e}", "{a} — модуль не сохранил: {e}");
        p("held", "{a}. Hệ thống giữ lại: {e}", "{a}. Held by the system: {e}", "{a}。被系统限制：{e}", "{a}. Удерживается системой: {e}");

        // ---- GitHub
        p("author", "Tác giả", "Author", "作者", "Автор");
        p("source", "Nguồn GitHub", "GitHub source", "GitHub 源码", "Исходники на GitHub");
        p("src_app", "Mã nguồn OriginManager", "OriginManager source code", "OriginManager 源代码", "Исходный код OriginManager");
        p("src_release", "Bản phát hành", "Releases", "发行版", "Релизы");
        p("src_module", "Module Thermal Killer", "Thermal Killer module", "Thermal Killer 模块", "Модуль Thermal Killer");
        p("new_badge", "Có bản mới", "Update", "有新版本", "Обновление");
        p("repos", "{n} repo", "{n} repos", "{n} 个仓库", "репозиториев: {n}");
        p("followers", "{n} người theo dõi", "{n} followers", "{n} 位关注者", "подписчиков: {n}");
        p("following", "{n} đang theo dõi", "{n} following", "关注 {n} 人", "подписок: {n}");
        p("view_gh", "Xem trên GitHub", "View on GitHub", "在 GitHub 上查看", "Открыть на GitHub");
        p("gh_loading", "Đang tải từ GitHub…", "Loading from GitHub…", "正在从 GitHub 加载…", "Загрузка с GitHub…");
        p("loading", "Đang tải…", "Loading…", "加载中…", "Загрузка…");
        p("rel_line", "{tag} · {date} · đang dùng v{v}", "{tag} · {date} · installed v{v}", "{tag} · {date} · 当前 v{v}", "{tag} · {date} · установлена v{v}");
        p("rel_none", "Chưa có bản phát hành · đang dùng v{v}", "No releases yet · installed v{v}", "暂无发行版 · 当前 v{v}", "Релизов пока нет · установлена v{v}");
        p("sync_never", "Avatar & thông tin tự đồng bộ từ GitHub", "Avatar & profile sync from GitHub automatically",
                "头像和资料自动从 GitHub 同步", "Аватар и профиль синхронизируются с GitHub");
        p("sync_at", "Tự đồng bộ từ GitHub · lần cuối {t}", "Synced from GitHub · last {t}", "已从 GitHub 同步 · 上次 {t}", "Синхронизировано с GitHub · {t}");
        p("browser_fail", "Không mở được trình duyệt", "Could not open the browser", "无法打开浏览器", "Не удалось открыть браузер");

        // ---- ngôn ngữ
        p("lang_title", "Ngôn ngữ", "Language", "语言", "Язык");
        p("lang_set", "Ngôn ngữ: Tiếng Việt", "Language: English", "语言：中文", "Язык: русский");
    }

    static String t(String key, Object... kv) {
        String[] a = D.get(key);
        String s = a == null ? key : a[idx()];
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace("{" + kv[i] + "}", String.valueOf(kv[i + 1]));
        return s;
    }

    static int idx() {
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(lang)) return i;
        return 0;
    }

    static void init(Context c) {
        String saved = prefs(c).getString("lang", null);
        if (saved != null) { lang = saved; return; }
        String sys = Locale.getDefault().getLanguage();
        lang = ("vi".equals(sys) || "zh".equals(sys) || "ru".equals(sys)) ? sys : "en";
    }

    static void set(Context c, String l) {
        lang = l;
        prefs(c).edit().putString("lang", l).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("ui", 0);
    }

    /** Đơn vị MHz (tiếng Nga: МГц). */
    static String mhz() {
        return "ru".equals(lang) ? "МГц" : "MHz";
    }

    /** Dấu thập phân phẩy cho vi / ru. */
    static boolean comma() {
        return "vi".equals(lang) || "ru".equals(lang);
    }

    static Locale locale() {
        switch (lang) {
            case "vi": return new Locale("vi", "VN");
            case "zh": return Locale.SIMPLIFIED_CHINESE;
            case "ru": return new Locale("ru", "RU");
            default: return Locale.US;
        }
    }

    static String datePattern() {
        switch (lang) {
            case "zh": return "yyyy年M月d日";
            case "en": return "MMM d, yyyy";
            case "ru": return "d MMM yyyy";
            default: return "dd/MM/yyyy";
        }
    }
}
