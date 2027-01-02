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
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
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
 * Thẻ "Tác giả" + "Nguồn GitHub" lấy trực tiếp từ GitHub.
 * Tự đồng bộ mỗi 5 phút và mỗi lần mở lại app; dùng ETag (304 không tính vào giới hạn API);
 * lưu tạm JSON + avatar để vẫn hiện khi mất mạng; hỗ trợ tải nhanh APK bản mới nếu có.
 */
final class About {
    static final String OWNER = "huyzxr";
    static final String REPO = "OriginManager";
    static final String MODULE_REPO = "vivo-iqoo-thermal-killer";
    private static final long PERIOD_MS = 5 * 60 * 1000;
    private static final int[] BRAND = {0xFF2D6BFF, 0xFF6A45FF, 0xFFB43CF0};
    private static final int C_PURPLE = 0xFF8E5CFF;

    private final MainActivity a;
    private final SharedPreferences prefs;
    private final ExecutorService net = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final File avatarFile;
    final String installed;

    private JSONObject user, repo, release, module;
    private Bitmap avatar;
    private long syncedAt;
    private boolean running, fetching;

    // view của lần dựng gần nhất
    private ImageView vAvatar;
    private TextView vInitial, vName, vLogin, vBio, vRepos, vFollowers, vFollowing;
    private TextView vRepo, vRel, vRelBadge, vModule, vSync, vDownloadBtn;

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
                if (!url.isEmpty()) av = fetchAvatar(url + (url.contains("?") ? "&" : "?") + "s=240");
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
            if (code == 404) {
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
        return null;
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

    void addTo(LinearLayout content) {
        content.addView(authorCard());
        content.addView(sourceCard());
        render();
    }

    private View authorCard() {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(a.roundRect(a.cCard, 18));
        card.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        card.setClipToOutline(true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = a.px(12);
        card.setLayoutParams(clp);

        FrameLayout banner = new FrameLayout(a);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, BRAND);
        banner.setBackground(g);
        TextView tag = a.text(I18n.t("author").toUpperCase(I18n.locale()), 11, 0xE6FFFFFF, true);
        tag.setLetterSpacing(0.12f);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        tp.setMargins(0, a.px(12), a.px(16), 0);
        banner.addView(tag, tp);
        card.addView(banner, new LinearLayout.LayoutParams(-1, a.px(78)));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.px(16), 0, a.px(16), a.px(16));
        body.setClipChildren(false);
        body.setClipToPadding(false);
        card.setClipChildren(false);
        card.addView(body);

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.BOTTOM);
        top.setClipChildren(false);
        top.setClipToPadding(false);
        FrameLayout ring = new FrameLayout(a);
        GradientDrawable ringBg = new GradientDrawable();
        ringBg.setShape(GradientDrawable.OVAL);
        ringBg.setColor(a.cCard);
        ring.setBackground(ringBg);
        int rp = a.px(4);
        ring.setPadding(rp, rp, rp, rp);
        FrameLayout inner = new FrameLayout(a);
        GradientDrawable oval = new GradientDrawable(GradientDrawable.Orientation.TL_BR, BRAND);
        oval.setShape(GradientDrawable.OVAL);
        inner.setBackground(oval);
        inner.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        inner.setClipToOutline(true);
        vInitial = a.text(OWNER.substring(0, 1).toUpperCase(Locale.US), 30, 0xFFFFFFFF, true);
        vInitial.setGravity(Gravity.CENTER);
        inner.addView(vInitial, new FrameLayout.LayoutParams(-1, -1));
        vAvatar = new ImageView(a);
        vAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        inner.addView(vAvatar, new FrameLayout.LayoutParams(-1, -1));
        ring.addView(inner, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(a.px(88), a.px(88));
        ap.topMargin = -a.px(44);
        top.addView(ring, ap);
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
        TextView btn = a.text(I18n.t("view_gh") + "  ↗", 13, a.cAccent, true);
        btn.setBackground(a.roundRect(soft(a.cAccent), 16));
        btn.setPadding(a.px(14), a.px(8), a.px(14), a.px(8));
        btn.setOnClickListener(v -> openUrl("https://github.com/" + OWNER));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.topMargin = a.px(12);
        top.addView(btn, bp);
        body.addView(top);

        vName = a.text("", 20, a.cT1, true);
        vName.setPadding(0, a.px(8), 0, 0);
        vLogin = a.text("@" + OWNER, 14, a.cT2, false);
        vBio = a.text("", 14, a.cT1, false);
        vBio.setPadding(0, a.px(8), 0, 0);
        vBio.setLineSpacing(0, 1.15f);
        body.addView(vName);
        body.addView(vLogin);
        body.addView(vBio);

        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        vRepos = chip(chips, "📁");
        vFollowers = chip(chips, "👥");
        vFollowing = chip(chips, "➕");
        hs.addView(chips);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = a.px(12);
        body.addView(hs, hp);

        card.setOnClickListener(v -> openUrl("https://github.com/" + OWNER));
        return card;
    }

    private TextView chip(LinearLayout parent, String icon) {
        TextView t = a.text("", 12, a.cT1, false);
        t.setBackground(a.roundRect(a.cField, 13));
        t.setPadding(a.px(9), a.px(5), a.px(10), a.px(5));
        t.setTag(icon);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = a.px(6);
        parent.addView(t, lp);
        return t;
    }

    private View sourceCard() {
        LinearLayout card = a.card();
        card.setPadding(a.px(16), a.px(14), a.px(16), a.px(12));
        card.addView(a.text(I18n.t("source"), 17, a.cT1, true));
        vRepo = link(card, "📦", a.cAccent, I18n.t("src_app"), "https://github.com/" + OWNER + "/" + REPO, false);
        vRel = link(card, "🏷️", a.cOk, I18n.t("src_release"), "https://github.com/" + OWNER + "/" + REPO + "/releases", true);
        vModule = link(card, "🧩", C_PURPLE, I18n.t("src_module"), "https://github.com/" + OWNER + "/" + MODULE_REPO, true);

        vDownloadBtn = a.text("", 14, 0xFFFFFFFF, true);
        vDownloadBtn.setGravity(Gravity.CENTER);
        vDownloadBtn.setBackground(a.roundRect(a.cOk, 13));
        vDownloadBtn.setPadding(a.px(14), a.px(11), a.px(14), a.px(11));
        vDownloadBtn.setVisibility(View.GONE);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = a.px(10);
        card.addView(vDownloadBtn, dlp);

        vSync = a.text("", 12, a.cT2, false);
        vSync.setPadding(0, a.px(12), 0, 0);
        card.addView(vSync);
        return card;
    }

    private TextView link(LinearLayout card, String icon, int color, String title, String url, boolean sep) {
        if (sep) {
            View line = new View(a);
            line.setBackgroundColor((a.cT2 & 0x00FFFFFF) | 0x26000000);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, a.px(1) / 2));
            lp.leftMargin = a.px(52);
            card.addView(line, lp);
        }
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, a.px(10), 0, a.px(10));

        TextView tile = a.text(icon, 18, a.cT1, false);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(a.roundRect(soft(color), 11));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(a.px(40), a.px(40));
        ip.rightMargin = a.px(12);
        r.addView(tile, ip);

        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(a.text(title, 15, a.cT1, true));
        TextView sub = a.text("", 13, a.cT2, false);
        tx.addView(sub);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));

        if (url.endsWith("/releases")) {
            vRelBadge = a.text(I18n.t("new_badge"), 11, 0xFFFFFFFF, true);
            vRelBadge.setBackground(a.roundRect(a.cOk, 10));
            vRelBadge.setPadding(a.px(8), a.px(3), a.px(8), a.px(3));
            vRelBadge.setVisibility(View.GONE);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
            bp.rightMargin = a.px(6);
            r.addView(vRelBadge, bp);
        }
        r.addView(a.text("›", 24, a.cT2, false));
        r.setOnClickListener(v -> openUrl(url));
        card.addView(r);
        return sub;
    }

    private static int soft(int color) {
        return (color & 0x00FFFFFF) | 0x2E000000;
    }

    private void render() {
        if (vName == null) return;
        if (avatar != null) {
            vAvatar.setImageBitmap(avatar);
            vInitial.setVisibility(View.GONE);
        }
        if (user != null && user.has("login")) {
            String name = user.optString("name", "");
            vName.setText(name.isEmpty() || name.equals("null") ? OWNER : name);
            String bio = user.optString("bio", "");
            vBio.setText(bio.equals("null") ? "" : bio);
            vBio.setVisibility(vBio.getText().length() == 0 ? View.GONE : View.VISIBLE);
            setChip(vRepos, I18n.t("repos", "n", user.optInt("public_repos")));
            setChip(vFollowers, I18n.t("followers", "n", user.optInt("followers")));
            setChip(vFollowing, I18n.t("following", "n", user.optInt("following")));
            vFollowers.setVisibility(View.VISIBLE);
            vFollowing.setVisibility(View.VISIBLE);
        } else {
            vName.setText(OWNER);
            vBio.setVisibility(View.GONE);
            setChip(vRepos, I18n.t("gh_loading"));
            vFollowers.setVisibility(View.GONE);
            vFollowing.setVisibility(View.GONE);
        }
        vRepo.setText(repoLine(repo, OWNER + "/" + REPO));
        vModule.setText(repoLine(module, OWNER + "/" + MODULE_REPO));

        if (release != null && release.has("tag_name")) {
            String tag = release.optString("tag_name");
            vRel.setText(I18n.t("rel_line", "tag", tag, "date", shortDate(release.optString("published_at")), "v", installed)
                    .replace(" ·  · ", " · "));
            boolean hasUpdate = newer(tag, installed);
            vRelBadge.setVisibility(hasUpdate ? View.VISIBLE : View.GONE);
            if (vDownloadBtn != null) {
                if (hasUpdate) {
                    String dlUrl = findApkAssetUrl(release);
                    vDownloadBtn.setText(I18n.t("dl_update", "tag", tag));
                    vDownloadBtn.setVisibility(View.VISIBLE);
                    vDownloadBtn.setOnClickListener(v -> openUrl(dlUrl));
                } else {
                    vDownloadBtn.setVisibility(View.GONE);
                }
            }
        } else {
            vRel.setText(release == null ? I18n.t("loading") : I18n.t("rel_none", "v", installed));
            vRelBadge.setVisibility(View.GONE);
            if (vDownloadBtn != null) vDownloadBtn.setVisibility(View.GONE);
        }
        vSync.setText(syncedAt == 0 ? I18n.t("sync_never")
                : "● " + I18n.t("sync_at", "t", new SimpleDateFormat("HH:mm · dd/MM", Locale.US).format(new Date(syncedAt))));
        vSync.setTextColor(syncedAt == 0 ? a.cT2 : a.cOk);
    }

    private static String findApkAssetUrl(JSONObject rel) {
        JSONArray assets = rel.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject it = assets.optJSONObject(i);
                if (it != null) {
                    String u = it.optString("browser_download_url", "");
                    if (u.endsWith(".apk")) return u;
                }
            }
        }
        String html = rel.optString("html_url", "");
        return html.isEmpty() ? "https://github.com/" + OWNER + "/" + REPO + "/releases/latest" : html;
    }

    private static void setChip(TextView t, String s) {
        t.setText(t.getTag() + " " + s);
    }

    private static String repoLine(JSONObject r, String fallback) {
        if (r == null || !r.has("full_name")) return fallback;
        StringBuilder sb = new StringBuilder();
        sb.append("★ ").append(r.optInt("stargazers_count")).append("  ·  fork ").append(r.optInt("forks_count"));
        JSONObject lic = r.optJSONObject("license");
        if (lic != null && !lic.optString("spdx_id").isEmpty() && !lic.optString("spdx_id").equals("NOASSERTION"))
            sb.append("  ·  ").append(lic.optString("spdx_id"));
        return sb.toString();
    }

    private static String shortDate(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            return new SimpleDateFormat(I18n.datePattern(), I18n.locale()).format(in.parse(iso));
        } catch (Exception e) {
            return "";
        }
    }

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
            a.toast(I18n.t("browser_fail"));
        }
    }
}
