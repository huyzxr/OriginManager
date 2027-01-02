package com.huyzxr.originmanager;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Từ điển 4 ngôn ngữ: Tiếng Việt, English, 中文（简体）, Русский. Đổi ngay trong app, nhớ lựa chọn. */
public final class I18n {
    static final String[] LANGS = {"vi", "en", "zh", "ru"};
    static final String[] NAMES = {"Tiếng Việt", "English", "中文（简体）", "Русский"};
    static final String[] SHORT = {"VI", "EN", "中", "RU"};

    static String lang = "vi";
    private static final Map<String, String[]> D = new HashMap<>();

    private static void p(String k, String vi, String en, String zh, String ru) {
        D.put(k, new String[]{vi, en, zh, ru});
    }

    static {
        // ---- tab điều hướng
        p("tab_clocks", "Xung nhịp", "Clocks", "频率", "Частоты");
        p("tab_monitor", "Theo dõi", "Monitor", "监控", "Монитор");
        p("tab_about", "Giới thiệu", "About", "关于", "О программе");

        // ---- trạng thái / root
        p("root_wait", "Đang xin quyền root…", "Requesting root access…", "正在请求 root 权限…", "Запрос root-доступа…");
        p("root_ok", "● Root", "● Root", "● Root", "● Root");
        p("root_ok_full", "● Root: đã cấp", "● Root: granted", "● Root：已授权", "● Root: предоставлен");
        p("no_root", "● Chưa có root", "● No root", "● 未授权", "● Нет root");
        p("no_root_msg",
                "Mở SukiSU → Siêu người dùng → bật quyền root cho OriginManager, rồi bấm Thử lại.",
                "Open SukiSU → Superuser → grant root to OriginManager, then tap Retry.",
                "打开 SukiSU → 超级用户 → 为 OriginManager 授予 root 权限，然后点击“重试”。",
                "Откройте SukiSU → Суперпользователь → выдайте root для OriginManager и нажмите «Повторить».");
        p("retry", "Thử lại", "Retry", "重试", "Повторить");
        p("root_lost", "mất quyền root", "root access lost", "root 权限丢失", "root-доступ потерян");

        // ---- nhiệt độ & pin
        p("t_cpu", "CPU", "CPU", "CPU", "CPU");
        p("t_gpu", "GPU", "GPU", "GPU", "GPU");
        p("t_skin", "Vỏ máy", "Skin", "机身", "Корпус");
        p("t_bat", "Pin", "Battery", "电池", "Батарея");
        p("power", "Công suất", "Power", "功耗", "Мощность");
        p("bat_charging", "Đang sạc", "Charging", "充电中", "Зарядка");
        p("bat_discharging", "Đang xả", "Discharging", "放电中", "Разряд");
        p("bat_full", "Pin đầy", "Full", "已充满", "Заряжен");
        p("bat_card", "Pin & công suất", "Battery & power", "电池与功耗", "Батарея и мощность");
        p("temp_card", "Nhiệt độ trực tiếp", "Live temperatures", "实时温度", "Температуры");
        p("dash_hint", "Chạm để xem biểu đồ chi tiết ›", "Tap for live charts & HUD ›", "点击查看实时图表与悬浮窗 ›", "Нажмите для графиков и HUD ›");

        // ---- Thermal Killer quick switch
        p("tk_title", "Thermal Killer", "Thermal Killer", "Thermal Killer", "Thermal Killer");
        p("tk_game", "🎮 Chơi game", "🎮 Gaming", "🎮 游戏模式", "🎮 Игры");
        p("tk_save", "🔋 Tiết kiệm", "🔋 Power saving", "🔋 省电模式", "🔋 Экономия");
        p("tk_sub_game", "Đang giữ xung & tắt bóp nhiệt · {v}", "Keeping clocks & anti-throttle · {v}", "保持频率并关闭温控降频 · {v}", "Удержание частот и антитроттлинг · {v}");
        p("tk_sub_save", "Tiết kiệm pin · không giữ xung · {v}", "Power saving · clocks not kept · {v}", "省电模式 · 不保持频率 · {v}", "Экономия · частоты не удерживаются · {v}");
        p("tk_switched_game", "Đã chuyển Thermal Killer sang 🎮 Chơi game", "Thermal Killer switched to 🎮 Gaming", "Thermal Killer 已切换为 🎮 游戏模式", "Thermal Killer переключён в 🎮 Игры");
        p("tk_switched_save", "Đã chuyển Thermal Killer sang 🔋 Tiết kiệm", "Thermal Killer switched to 🔋 Power saving", "Thermal Killer 已切换为 🔋 省电模式", "Thermal Killer переключён в 🔋 Экономия");

        // ---- Preset & Hồ sơ tự lưu
        p("preset_title", "Cấu hình nhanh", "Quick presets", "快捷预设", "Быстрые профили");
        p("preset_sub", "Chọn để điền nhanh · bấm Áp dụng ở cuối để ghi", "Tap to stage · press Apply below to commit", "点击填入 · 按底部“应用”生效", "Нажмите для выбора · затем «Применить»");
        p("p_save", "🔋 Tiết kiệm", "🔋 Saver", "🔋 省电", "🔋 Эконом");
        p("p_smooth", "⚖️ Mượt & Mát", "⚖️ Smooth", "⚖️ 流畅均衡", "⚖️ Баланс");
        p("p_game", "🎮 Chơi game", "🎮 Gaming", "🎮 游戏", "🎮 Игры");
        p("p_max", "🔥 Tối đa", "🔥 Max", "🔥 满血", "🔥 Макс");
        p("p_save_new", "＋ Lưu hồ sơ", "＋ Save profile", "＋ 保存配置", "＋ Сохранить");
        p("p_staged", "Đã nạp \"{n}\" — bấm Áp dụng để ghi", "Loaded \"{n}\" — tap Apply to commit", "已载入“{n}” — 点击“应用”生效", "Загружен «{n}» — нажмите «Применить»");
        p("p_dialog_title", "Lưu hồ sơ hiện tại", "Save current profile", "保存当前配置", "Сохранить профиль");
        p("p_dialog_hint", "Nhập tên hồ sơ (vd. Liên Quân, Đọc báo…)", "Profile name (e.g. Genshin, Reading…)", "输入配置名称（如：原神、日常…）", "Название (напр. Игры, Чтение…)");
        p("p_saved", "Đã lưu hồ sơ \"{n}\"", "Saved profile \"{n}\"", "已保存配置“{n}”", "Профиль «{n}» сохранён");
        p("p_empty_name", "Hãy nhập tên hồ sơ", "Please enter a name", "请输入名称", "Введите название");
        p("p_delete_title", "Quản lý hồ sơ \"{n}\"", "Manage profile \"{n}\"", "管理配置“{n}”", "Профиль «{n}»");
        p("p_delete_msg", "Bạn có muốn xóa hồ sơ này không?", "Delete this saved profile?", "确定要删除这个已保存的配置吗？", "Удалить этот профиль?");
        p("p_deleted", "Đã xóa hồ sơ \"{n}\"", "Deleted profile \"{n}\"", "已删除配置“{n}”", "Профиль «{n}» удалён");
        p("p_longpress_hint", "Nhấn giữ hồ sơ tự lưu để xóa", "Long-press a saved profile to delete", "长按自定义配置可删除", "Удерживайте профиль для удаления");
        p("save", "Lưu", "Save", "保存", "Сохранить");
        p("delete", "Xóa", "Delete", "删除", "Удалить");
        p("cancel", "Hủy", "Cancel", "取消", "Отмена");

        // ---- CPU / GPU / Cảnh báo
        p("c_eff", "Cụm tiết kiệm", "Little cluster", "小核簇", "Малый кластер");
        p("c_perf", "Cụm hiệu năng", "Big cluster", "大核簇", "Большой кластер");
        p("c_prime", "Cụm Prime", "Prime cluster", "超大核", "Prime-кластер");
        p("cpus", "CPU {x}", "CPU {x}", "CPU {x}", "CPU {x}");
        p("max", "Tối đa", "Maximum", "最高", "Максимум");
        p("min", "Tối thiểu", "Minimum", "最低", "Минимум");
        p("governor", "Governor", "Governor", "调速器", "Регулятор");
        p("b_default", "Mặc định", "Default", "默认", "Сброс");
        p("b_apply", "Áp dụng", "Apply", "应用", "Применить");
        p("b_apply_dirty", "Áp dụng ●", "Apply ●", "应用 ●", "Применить ●");
        p("unsaved_hint", "Có thay đổi chưa áp dụng", "Unsaved changes pending", "有未应用的更改", "Есть неприменённые изменения");
        p("pick_max", "Chọn xung tối đa · {n}", "Select max frequency · {n}", "选择最高频率 · {n}", "Макс. частота · {n}");
        p("pick_min", "Chọn xung tối thiểu · {n}", "Select min frequency · {n}", "选择最低频率 · {n}", "Мин. частота · {n}");
        p("pick_gov", "Chọn Governor · {n}", "Select governor · {n}", "选择调速器 · {n}", "Регулятор · {n}");
        p("warn_lock_max", "⚠️ Đang khóa xung tối đa — máy sẽ rất nóng và hao pin kể cả khi đứng yên.",
                "⚠️ Locked at max frequency — high heat and battery drain even when idle.",
                "⚠️ 已锁定最高频率 — 待机时也会明显发热和耗电。",
                "⚠️ Зафиксировано на максимуме — сильный нагрев и расход батареи в простое.");
        p("warn_high_min", "⚠️ Sàn xung khá cao — tăng nhiệt và hao pin hơn khi dùng nhẹ.",
                "⚠️ High minimum floor — increases heat and power draw under light use.",
                "⚠️ 最低频率偏高 — 轻度使用时发热和耗电会增加。",
                "⚠️ Высокий минимум — повышает нагрев и расход при лёгкой нагрузке.");

        // ---- Biểu đồ & Giám sát
        p("chart_temp", "Nhiệt độ 60 giây (°C)", "Temperature · 60s (°C)", "温度曲线 · 60秒 (°C)", "Температура · 60с (°C)");
        p("chart_power", "Công suất pin 60 giây (W)", "Battery power · 60s (W)", "电池功耗 · 60秒 (W)", "Мощность батареи · 60с (Вт)");
        p("chart_load", "Tải CPU & GPU 60 giây (%)", "CPU & GPU load · 60s (%)", "CPU 与 GPU 负载 · 60秒 (%)", "Нагрузка CPU и GPU · 60с (%)");
        p("legend_cpu", "CPU", "CPU", "CPU", "CPU");
        p("legend_bat", "Pin", "Battery", "电池", "Батарея");
        p("legend_gpu", "GPU", "GPU", "GPU", "GPU");
        p("sys_title", "Thiết bị & hệ thống", "Device & system", "设备与系统", "Устройство и система");
        p("sys_device", "Thiết bị", "Device", "设备", "Устройство");
        p("sys_soc", "Vi xử lý", "SoC", "处理器", "Процессор");
        p("sys_kernel", "Nhân Linux", "Kernel", "内核", "Ядро");
        p("sys_ram", "Bộ nhớ RAM", "RAM usage", "内存占用", "ОЗУ");
        p("sys_uptime", "Thời gian hoạt động", "Uptime", "运行时间", "Время работы");
        p("sys_module", "Thermal Killer", "Thermal Killer", "Thermal Killer", "Thermal Killer");
        p("sys_mod_none", "Chưa cài", "Not installed", "未安装", "Не установлен");

        // ---- HUD nổi
        p("hud_title", "HUD nổi trên màn hình", "Floating overlay HUD", "悬浮监控窗 (HUD)", "Плавающий HUD");
        p("hud_sub", "Hiện nhỏ gọn xung, nhiệt độ và công suất khi chơi game. Kéo để di chuyển, chạm đúp để thu gọn.",
                "Compact clocks, temps & power over games. Drag to move, double-tap to collapse.",
                "在游戏上层小巧显示频率、温度和功耗。可拖动位置，双击折叠。",
                "Частоты, температуры и мощность поверх игр. Перетащите или дважды нажмите.");
        p("hud_toggle", "Bật HUD nổi", "Enable floating HUD", "开启悬浮窗", "Включить HUD");
        p("hud_style", "Kiểu hiển thị", "Display style", "显示样式", "Стиль");
        p("hud_compact", "Gọn (1 dòng)", "Compact (1 line)", "精简（单行）", "Компактный");
        p("hud_full", "Đầy đủ", "Detailed", "完整显示", "Подробный");
        p("hud_perm_need", "Hãy cấp quyền \"Hiển thị trên ứng dụng khác\" cho OriginManager để bật HUD.",
                "Please grant \"Display over other apps\" permission for OriginManager to enable the HUD.",
                "请为 OriginManager 授予“显示在其他应用上层”权限以开启悬浮窗。",
                "Выдайте разрешение «Поверх других приложений» для OriginManager.");
        p("hud_on", "Đã bật HUD nổi — kéo để đặt vị trí, chạm đúp để thu gọn",
                "Floating HUD enabled — drag to move, double-tap to collapse",
                "悬浮窗已开启 — 可拖动位置，双击可折叠",
                "HUD включён — перетащите, двойное нажатие сворачивает");
        p("hud_off", "Đã tắt HUD nổi", "Floating HUD disabled", "悬浮窗已关闭", "HUD отключён");

        // ---- ghi chú module
        p("note_keep",
                "Bấm Áp dụng để lưu vào module Thermal Killer: module giữ đúng mức bạn chọn (cả sau khi root lại).",
                "Tap Apply to save to the Thermal Killer module: it keeps exactly the clocks you choose (even after re-rooting).",
                "点击“应用”即可保存到 Thermal Killer 模块：模块会保持你选择的频率（重新 root 后依然有效）。",
                "Нажмите «Применить», чтобы сохранить в модуль Thermal Killer: он удерживает выбранные частоты (даже после повторного root).");
        p("note_save",
                "Module Thermal Killer đang ở chế độ Tiết kiệm (không giữ xung): vivo có thể tự đổi lại mức xung. Bật 🎮 Chơi game ở trên để giữ mức này.",
                "Thermal Killer is in Power saving mode (clocks not kept): vivo may reset them. Switch to 🎮 Gaming above to keep these clocks.",
                "Thermal Killer 处于省电模式（不保持频率）：vivo 可能会改回频率。在上方切换到 🎮 游戏模式即可保持。",
                "Thermal Killer в режиме «Экономия» (частоты не удерживаются): vivo может сбросить их. Включите 🎮 «Игры» выше.");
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

        // ---- GitHub & cập nhật
        p("author", "Tác giả", "Author", "作者", "Автор");
        p("source", "Nguồn GitHub", "GitHub source", "GitHub 源码", "Исходники на GitHub");
        p("src_app", "Mã nguồn OriginManager", "OriginManager source code", "OriginManager 源代码", "Исходный код OriginManager");
        p("src_release", "Bản phát hành", "Releases", "发行版", "Релизы");
        p("src_module", "Module Thermal Killer", "Thermal Killer module", "Thermal Killer 模块", "Модуль Thermal Killer");
        p("new_badge", "Có bản mới", "Update", "有新版本", "Обновление");
        p("dl_update", "⬇️ Tải bản mới {tag}", "⬇️ Download {tag}", "⬇️ 下载新版本 {tag}", "⬇️ Скачать {tag}");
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

        // ---- ngôn ngữ & giao diện Glasmio
        p("lang_title", "Ngôn ngữ", "Language", "语言", "Язык");
        p("lang_set", "Ngôn ngữ: Tiếng Việt", "Language: English", "语言：中文", "Язык: русский");
        p("ui_section", "Giao diện Glasmio", "Glasmio appearance", "Glasmio 外观", "Оформление Glasmio");
        p("ui_theme", "Chế độ màu", "Appearance", "外观模式", "Тема");
        p("ui_theme_sys", "Hệ thống", "System", "跟随系统", "Система");
        p("ui_theme_light", "Sáng", "Light", "浅色", "Светлая");
        p("ui_theme_dark", "Tối", "Dark", "深色", "Тёмная");
        p("ui_liquid", "Hiệu ứng Liquid Glass", "Liquid Glass refraction", "Liquid Glass 折射效果", "Эффект Liquid Glass");
        p("ui_blur_bar", "Làm mờ dần thanh tiêu đề", "Progressive blur header", "顶栏渐进模糊", "Размытие заголовка");
        p("ui_reduce_t", "Giảm độ trong suốt", "Reduce transparency", "降低透明度", "Снизить прозрачность");
        p("discard", "Hủy", "Discard", "撤销", "Отмена");
        p("done", "Xong", "Done", "完成", "Готово");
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

    /** Đơn vị W (tiếng Nga: Вт). */
    static String watt() {
        return "ru".equals(lang) ? "Вт" : "W";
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
