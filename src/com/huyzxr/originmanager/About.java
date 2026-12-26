package com.huyzxr.originmanager;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thẻ "Tác giả" + "Nguồn" lấy trực tiếp từ GitHub.
 * Tự đồng bộ mỗi 5 phút và mỗi lần mở lại app; dùng ETag (304 không tính vào giới hạn API);
 * lưu tạm JSON + avatar để vẫn hiện khi mất mạng.
 */
final class About {
    static final String OWNER = "huyzxr";
    static final String REPO = "OriginManager";
    static final String MODULE_REPO = "vivo-iqoo-thermal-killer";
    private static final long PERIOD_MS = 5 * 60 * 1000;

    private final MainActivity a;
    private final SharedPreferences prefs;
    private final ExecutorService net = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final File avatarFile;
    private final String installed;

    private JSONObject user, repo, release, module;
    private Bitmap avatar;
    private long syncedAt;
    private boolean running, fetching;

    // các view của lần dựng gần nhất
    private ImageView vAvatar;
    private TextView vName, vLogin, vBio, vStats, vRepo, vRel, vRelBadge, vModule, vSync;

    About(MainActivity activity) {
        a = activity;
        prefs = a.getSharedPreferences("github", 0);
        avatarFile = new File(a.getFilesDir(), "avatar.png");
        String v = "0";
        try { v = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Exception ignored) { }
        installed = v;
        user = cached("user");
        repo = cached("repo");
        release = cached("release");
        module = cached("module");
        syncedAt = prefs.getLong("synced", 0);
        if (avatarFile.exists()) avatar = BitmapFactory.decodeFile(avatarFile.getPath());
    }

    // ------------------------------------------------------------ vòng đời

    void start() {
        if (running) return;
        running = true;
        ui.post(tick);
    }

    void stop() {
        running = false;
        ui.removeCallbacks(tick);
    }

    void destroy() {
        stop();
        net.shutdownNow();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            refresh();
            ui.postDelayed(this, PERIOD_MS);
        }
    };

    private void refresh() {
        if (fetching) return;
        fetching = true;
        net.execute(() -> {
            JSONObject u = fetchJson("user", "https://api.github.com/users/" + OWNER);
            JSONObject r = fetchJson("repo", "https://api.github.com/repos/" + OWNER + "/" + REPO);
            JSONObject rel = fetchJson("release", "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest");
            JSONObject m = fetchJson("module", "https://api.github.com/repos/" + OWNER + "/" + MODULE_REPO);
            Bitmap av = null;
            if (u != null) {
                String url = u.optString("avatar_url", "");
                if (!url.isEmpty()) av = fetchAvatar(url + (url.contains("?") ? "&" : "?") + "s=192");
            }
            boolean ok = u != null;
            final Bitmap avF = av;
            ui.post(() -> {
                fetching = false;
                if (u != null) user = u;
                if (r != null) repo = r;
                if (rel != null) release = rel;
                if (m != null) module = m;
                if (avF != null) avatar = avF;
                if (ok) {
                    syncedAt = System.currentTimeMillis();
                    prefs.edit().putLong("synced", syncedAt).apply();
                }
                render();
            });
        });
    }

    // ------------------------------------------------------------ mạng

    private HttpURLConnection open(String url, String etag) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(10000);
        c.setUseCaches(false);
        c.setRequestProperty("User-Agent", "OriginManager");
        c.setRequestProperty("Accept", "application/vnd.github+json");
        if (etag != null) c.setRequestProperty("If-None-Match", etag);
        return c;
    }

    /** Trả JSON mới hoặc bản lưu (khi 304 / lỗi mạng); null nếu chưa từng có. */
    private JSONObject fetchJson(String key, String url) {
        try {
            HttpURLConnection c = open(url, prefs.getString(key + "_etag", null));
            int code = c.getResponseCode();
            if (code == 200) {
                String body = new String(readAll(c.getInputStream()), "UTF-8");
                prefs.edit().putString(key, body).putString(key + "_etag", c.getHeaderField("ETag")).apply();
                c.disconnect();
                return new JSONObject(body);
            }
            c.disconnect();
            if (code == 404) {               // vd. chưa có bản phát hành
                prefs.edit().remove(key).remove(key + "_etag").apply();
                return new JSONObject();
            }
        } catch (Exception ignored) {
        }
        return cached(key);
    }

    private Bitmap fetchAvatar(String url) {
        try {
            HttpURLConnection c = open(url, avatarFile.exists() ? prefs.getString("avatar_etag", null) : null);
            int code = c.getResponseCode();
            if (code == 200) {
                byte[] data = readAll(c.getInputStream());
                Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length);
                if (b != null) {
                    try (FileOutputStream o = new FileOutputStream(avatarFile)) { o.write(data); }
                    prefs.edit().putString("avatar_etag", c.getHeaderField("ETag")).apply();
                }
                c.disconnect();
                return b;
            }
            c.disconnect();
        } catch (Exception ignored) {
        }
        return null;   // 304 / lỗi → giữ ảnh đang có
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream i = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = i.read(buf)) > 0) o.write(buf, 0, n);
            return o.toByteArray();
        }
    }

    private JSONObject cached(String key) {
        String s = prefs.getString(key, null);
        if (s == null) return null;
        try { return new JSONObject(s); } catch (Exception e) { return null; }
    }

    // ------------------------------------------------------------ giao diện

    /** Dựng 2 thẻ (gọi lại mỗi khi màn hình chính dựng lại). */
    void addTo(LinearLayout content) {
        // Tác giả
        LinearLayout c1 = a.card();
        c1.addView(a.text("Tác giả", 17, a.cT1, true));
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        vAvatar = new ImageView(a);
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(a.cField);
        vAvatar.setBackground(oval);
        vAvatar.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        vAvatar.setClipToOutline(true);
        vAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(a.px(60), a.px(60));
        ap.rightMargin = a.px(14);
        row.addView(vAvatar, ap);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        vName = a.text("", 17, a.cT1, true);
        vLogin = a.text("@" + OWNER, 14, a.cAccent, false);
        vBio = a.text("", 13, a.cT2, false);
        vStats = a.text("", 13, a.cT2, false);
        tx.addView(vName);
        tx.addView(vLogin);
        tx.addView(vBio);
        tx.addView(vStats);
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = a.px(10);
        c1.addView(row, rp);
        c1.setOnClickListener(v -> openUrl("https://github.com/" + OWNER));
        content.addView(c1);

        // Nguồn
        LinearLayout c2 = a.card();
        c2.addView(a.text("Nguồn GitHub", 17, a.cT1, true));
        vRepo = link(c2, "Mã nguồn OriginManager", "https://github.com/" + OWNER + "/" + REPO);
        vRel = link(c2, "Bản phát hành", "https://github.com/" + OWNER + "/" + REPO + "/releases");
        vRelBadge = a.text(" Có bản mới ", 12, 0xFFFFFFFF, true);
        vRelBadge.setBackground(a.roundRect(a.cOk, 8));
        vRelBadge.setVisibility(View.GONE);
        LinearLayout relRow = (LinearLayout) vRel.getParent().getParent();
        relRow.addView(vRelBadge, relRow.getChildCount() - 1);
        vModule = link(c2, "Module Thermal Killer", "https://github.com/" + OWNER + "/" + MODULE_REPO);
        vSync = a.text("", 12, a.cT2, false);
        vSync.setPadding(0, a.px(10), 0, 0);
        c2.addView(vSync);
        content.addView(c2);

        render();
    }

    private TextView link(LinearLayout card, String title, String url) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, a.px(10), 0, a.px(2));
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(a.text(title, 15, a.cAccent, false));
        TextView sub = a.text("", 13, a.cT2, false);
        tx.addView(sub);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(a.text("›", 22, a.cT2, false));
        r.setOnClickListener(v -> openUrl(url));
        card.addView(r);
        return sub;
    }

    private void render() {
        if (vName == null) return;
        if (avatar != null) vAvatar.setImageBitmap(avatar);
        if (user != null && user.has("login")) {
            String name = user.optString("name", "");
            vName.setText(name.isEmpty() || name.equals("null") ? OWNER : name);
            String bio = user.optString("bio", "");
            vBio.setText(bio.equals("null") ? "" : bio);
            vBio.setVisibility(vBio.getText().length() == 0 ? View.GONE : View.VISIBLE);
            vStats.setText(user.optInt("public_repos") + " repo · " + user.optInt("followers") + " người theo dõi");
        } else {
            vName.setText(OWNER);
            vBio.setVisibility(View.GONE);
            vStats.setText("Đang tải từ GitHub…");
        }
        vRepo.setText(repoLine(repo, OWNER + "/" + REPO));
        vModule.setText(repoLine(module, OWNER + "/" + MODULE_REPO));

        if (release != null && release.has("tag_name")) {
            String tag = release.optString("tag_name");
            String when = shortDate(release.optString("published_at"));
            vRel.setText(tag + (when.isEmpty() ? "" : " · " + when) + " · đang dùng v" + installed);
            vRelBadge.setVisibility(newer(tag, installed) ? View.VISIBLE : View.GONE);
        } else {
            vRel.setText(release == null ? "Đang tải…" : "Chưa có bản phát hành · đang dùng v" + installed);
            vRelBadge.setVisibility(View.GONE);
        }
        vSync.setText(syncedAt == 0 ? "Avatar & thông tin tự đồng bộ từ GitHub"
                : "Tự đồng bộ từ GitHub · lần cuối " + new SimpleDateFormat("HH:mm dd/MM", Locale.US).format(new Date(syncedAt)));
    }

    private static String repoLine(JSONObject r, String fallback) {
        if (r == null || !r.has("full_name")) return fallback;
        StringBuilder sb = new StringBuilder();
        sb.append("★ ").append(r.optInt("stargazers_count")).append(" · fork ").append(r.optInt("forks_count"));
        JSONObject lic = r.optJSONObject("license");
        if (lic != null && !lic.optString("spdx_id").isEmpty() && !lic.optString("spdx_id").equals("NOASSERTION"))
            sb.append(" · ").append(lic.optString("spdx_id"));
        return sb.toString();
    }

    private static String shortDate(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(in.parse(iso));
        } catch (Exception e) {
            return "";
        }
    }

    /** "v1.4" > "1.3"? */
    static boolean newer(String tag, String cur) {
        int[] x = ver(tag), y = ver(cur);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private static int[] ver(String s) {
        String[] parts = s.replaceAll("[^0-9.]", "").split("\\.");
        int[] r = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { r[i] = Integer.parseInt(parts[i]); } catch (Exception e) { r[i] = 0; }
        }
        return r;
    }

    private void openUrl(String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            a.toast("Không mở được trình duyệt");
        }
    }
}
