package com.huyzxr.originmanager;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HUD nổi gọn nhẹ trên màn hình (Overlay) theo dõi nhiệt độ, công suất W, % tải và xung nhịp khi chơi game.
 * - Kéo thả tự do (lưu vị trí).
 * - Chạm đúp để chuyển chế độ Gọn (1 dòng) ↔ Đầy đủ (3 dòng).
 * - Chia sẻ Telemetry trực tiếp từ MainActivity khi app đang mở để không chạy trùng shell.
 */
public final class HudService extends Service {

    interface StateListener {
        void onHudStateChanged(boolean running);
    }

    private static volatile HudService instance;
    private static volatile StateListener listener;

    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout root;
    private TextView lineCompact, line1, line2, line3, btnClose;
    private LinearLayout fullBox;

    private SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final HardwareModel model = new HardwareModel();

    private String pollCmd = "";
    private boolean initialized;
    private boolean compact;
    private volatile long lastExternalPushMs;
    private boolean busy;
    private float dp;

    static boolean isRunning() {
        return instance != null;
    }

    static void setListener(StateListener l) {
        listener = l;
    }

    static boolean isCompactPref(Context ctx) {
        return ctx.getSharedPreferences("hud", 0).getBoolean("compact", false);
    }

    static void setCompactPref(Context ctx, boolean c) {
        ctx.getSharedPreferences("hud", 0).edit().putBoolean("compact", c).apply();
        HudService s = instance;
        if (s != null) s.ui.post(() -> s.applyMode(c));
    }

    /** MainActivity gọi mỗi khi vừa đọc xong Telemetry để HUD cập nhật tức thì mà không cần poll lại. */
    static void pushFromActivity(HardwareModel sharedModel, HardwareModel.Telemetry t) {
        HudService s = instance;
        if (s == null || t == null) return;
        s.lastExternalPushMs = System.currentTimeMillis();
        s.ui.post(() -> s.render(sharedModel.clusters, sharedModel.hasGpu, t));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        instance = this;
        dp = getResources().getDisplayMetrics().density;
        prefs = getSharedPreferences("hud", 0);
        compact = prefs.getBoolean("compact", false);
        I18n.init(this);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        buildOverlay();
        notifyListener(true);
        ui.post(tick);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        ui.removeCallbacks(tick);
        bg.shutdownNow();
        if (root != null && wm != null) {
            try { wm.removeView(root); } catch (Exception ignored) { }
            root = null;
        }
        if (instance == this) instance = null;
        notifyListener(false);
    }

    private static void notifyListener(boolean running) {
        StateListener l = listener;
        if (l != null) l.onHudStateChanged(running);
    }

    private void buildOverlay() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(0xD4121216);
        bgd.setStroke(Math.max(1, px(1)), 0x2EFFFFFF);
        bgd.setCornerRadius(px(14));
        root.setBackground(bgd);
        root.setPadding(px(10), px(7), px(10), px(7));

        // Chế độ gọn (1 dòng)
        LinearLayout compactRow = new LinearLayout(this);
        compactRow.setOrientation(LinearLayout.HORIZONTAL);
        compactRow.setGravity(Gravity.CENTER_VERTICAL);
        lineCompact = hudText("OriginManager HUD…", 11, 0xFFFFFFFF, true);
        compactRow.addView(lineCompact);
        root.addView(compactRow);

        // Chế độ đầy đủ (3 dòng)
        fullBox = new LinearLayout(this);
        fullBox.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        line1 = hudText("CPU –° · GPU –° · Pin –°", 11, 0xFFFFFFFF, true);
        top.addView(line1, new LinearLayout.LayoutParams(0, -2, 1));

        btnClose = hudText("×", 16, 0xCCFFFFFF, true);
        btnClose.setPadding(px(10), px(2), px(4), px(2));
        btnClose.setOnClickListener(v -> stopSelf());
        top.addView(btnClose);
        fullBox.addView(top);

        line2 = hudText("⚡ –W  ·  CPU –%  ·  GPU –%", 11, 0xFFD0D4DC, false);
        line2.setPadding(0, px(2), 0, 0);
        fullBox.addView(line2);

        line3 = hudText("–", 10, 0xFF9EA6B8, false);
        line3.setPadding(0, px(2), 0, 0);
        fullBox.addView(line3);

        root.addView(fullBox);
        applyMode(compact);

        int x = prefs.getInt("x", px(14));
        int y = prefs.getInt("y", px(90));
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;

        setupTouch();
        try {
            wm.addView(root, params);
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void applyMode(boolean isCompact) {
        compact = isCompact;
        if (lineCompact != null) ((View) lineCompact.getParent()).setVisibility(compact ? View.VISIBLE : View.GONE);
        if (fullBox != null) fullBox.setVisibility(compact ? View.GONE : View.VISIBLE);
    }

    private void setupTouch() {
        final int slop = px(6);
        root.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean dragged;
            private long lastTapMs;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        dragged = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = Math.round(e.getRawX() - downX);
                        int dy = Math.round(e.getRawY() - downY);
                        if (Math.abs(dx) > slop || Math.abs(dy) > slop) dragged = true;
                        if (dragged) {
                            DisplayMetrics dm = getResources().getDisplayMetrics();
                            params.x = Math.max(0, Math.min(dm.widthPixels - v.getWidth(), startX + dx));
                            params.y = Math.max(0, Math.min(dm.heightPixels - v.getHeight(), startY + dy));
                            try { wm.updateViewLayout(root, params); } catch (Exception ignored) { }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (dragged) {
                            prefs.edit().putInt("x", params.x).putInt("y", params.y).apply();
                        } else {
                            long now = System.currentTimeMillis();
                            if (now - lastTapMs < 340) {
                                lastTapMs = 0;
                                boolean next = !compact;
                                prefs.edit().putBoolean("compact", next).apply();
                                applyMode(next);
                            } else {
                                lastTapMs = now;
                            }
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (instance != HudService.this) return;
            long sincePush = System.currentTimeMillis() - lastExternalPushMs;
            if (sincePush > 1400 && !busy) {
                busy = true;
                bg.execute(() -> {
                    RootShell sh = RootShell.shared();
                    if (!sh.open()) {
                        ui.post(() -> busy = false);
                        return;
                    }
                    if (!initialized) {
                        String initOut = sh.run(HardwareModel.READ_ALL);
                        if (initOut != null) {
                            model.parseStatic(initOut);
                            pollCmd = model.buildPollCmd();
                            initialized = true;
                        }
                    }
                    if (initialized && !pollCmd.isEmpty()) {
                        String out = sh.run(pollCmd);
                        if (out != null) {
                            HardwareModel.Telemetry t = model.parseTelemetry(out);
                            ui.post(() -> {
                                busy = false;
                                render(model.clusters, model.hasGpu, t);
                            });
                            return;
                        }
                    }
                    ui.post(() -> busy = false);
                });
            }
            ui.postDelayed(this, 1000);
        }
    };

    private void render(List<HardwareModel.Cluster> clusters, boolean hasGpu, HardwareModel.Telemetry t) {
        if (root == null) return;
        String tCpu = Float.isNaN(t.tCpu) ? "–" : String.valueOf(Math.round(t.tCpu));
        String tGpu = Float.isNaN(t.tGpu) ? "–" : String.valueOf(Math.round(t.tGpu));
        String tBat = Float.isNaN(t.tBat) ? "–" : HardwareModel.fmt1(t.tBat);
        String wStr = Float.isNaN(t.batWatts) ? "–"
                : (t.batWatts > 0.05f ? "+" : (t.batWatts < -0.05f ? "−" : "")) + HardwareModel.fmt1(Math.abs(t.batWatts)) + I18n.watt();
        String cLoad = t.totalCpuLoad >= 0 ? (t.totalCpuLoad + "%") : "–";
        String gLoad = t.gpuLoadPct >= 0 ? (t.gpuLoadPct + "%") : "–";

        lineCompact.setText(tCpu + "°C · " + wStr + " · C" + cLoad + (hasGpu ? " · G" + gLoad : ""));
        line1.setText("CPU " + tCpu + "°  ·  GPU " + tGpu + "°  ·  " + I18n.t("t_bat") + " " + tBat + "°");
        line1.setTextColor((Float.isNaN(t.tCpu) ? 0xFFFFFFFF : (t.tCpu < 52f ? 0xFF5CE682 : (t.tCpu < 68f ? 0xFFFFB340 : 0xFFFF5E57))));
        line2.setText("⚡ " + wStr + "  ·  CPU " + cLoad + (hasGpu ? "  ·  GPU " + gLoad : ""));

        StringBuilder sb = new StringBuilder();
        int n = clusters.size();
        for (int i = 0; i < n; i++) {
            HardwareModel.Cluster c = clusters.get(i);
            Long cur = t.curFreqs.get(c.policy);
            if (cur == null) continue;
            if (sb.length() > 0) sb.append(" · ");
            String tag = (n == 1) ? "C" : (i == 0 ? "L" : (i == n - 1 && c.cpuIds.length == 1 ? "P" : "B"));
            sb.append(tag).append(' ').append(HardwareModel.mhz(cur));
        }
        if (hasGpu && t.gpuClkMhz >= 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("G ").append(t.gpuClkMhz);
        }
        line3.setText(sb.length() == 0 ? "–" : sb.toString());
    }

    private TextView hudText(String s, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL);
        tv.setSingleLine(true);
        return tv;
    }

    private int px(int v) {
        return Math.round(v * dp);
    }
}
