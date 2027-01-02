package com.huyzxr.originmanager;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Tiện ích dựng UI chuẩn OriginOS: Bottom Sheet, thanh xung/tải MiniBarView, Slider mượt & bảng màu cảm biến. */
final class UiKit {

    interface OnPick {
        void onPicked(int index);
    }

    /** Thanh tiến trình mảnh bo tròn vẽ bằng Canvas thuần. */
    static final class MiniBarView extends View {
        private float progress; // 0..1
        private int trackColor = 0x20888888;
        private int fillColor = 0xFF007AFF;
        private final Paint pTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        MiniBarView(Context ctx) {
            super(ctx);
            pTrack.setColor(trackColor);
            pFill.setColor(fillColor);
        }

        void setColors(int track, int fill) {
            trackColor = track;
            fillColor = fill;
            pTrack.setColor(track);
            pFill.setColor(fill);
            invalidate();
        }

        void setProgress(float fraction, int color) {
            progress = Math.max(0f, Math.min(1f, fraction));
            fillColor = color;
            pFill.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float rad = h * 0.5f;
            r.set(0, 0, w, h);
            canvas.drawRoundRect(r, rad, rad, pTrack);
            float fw = Math.max(progress > 0.01f ? h : 0f, w * progress);
            if (fw > 0) {
                r.set(0, 0, Math.min(w, fw), h);
                canvas.drawRoundRect(r, rad, rad, pFill);
            }
        }
    }

    static int soft(int color) {
        return (color & 0x00FFFFFF) | 0x26000000;
    }

    static int softStrong(int color) {
        return (color & 0x00FFFFFF) | 0x3A000000;
    }

    static int tempColor(float degC, boolean isSkinOrBat, int cOk, int cWarn, int cBad, int cT2) {
        if (Float.isNaN(degC)) return cT2;
        if (isSkinOrBat) {
            if (degC < 38f) return cOk;
            if (degC < 43f) return cWarn;
            return cBad;
        } else {
            if (degC < 52f) return cOk;
            if (degC < 68f) return cWarn;
            return cBad;
        }
    }

    static int powerColor(float watts, int cOk, int cWarn, int cBad, int cT2) {
        if (Float.isNaN(watts)) return cT2;
        if (watts >= 0.2f) return cOk; // Đang sạc
        float drain = Math.abs(watts);
        if (drain <= 3.0f) return cOk;
        if (drain <= 5.5f) return cWarn;
        return cBad;
    }

    static int loadColor(int pct, int cAccent, int cWarn, int cBad) {
        if (pct < 60) return cAccent;
        if (pct < 85) return cWarn;
        return cBad;
    }

    static GradientDrawable roundRect(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    static GradientDrawable strokeRect(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setStroke(strokePx, strokeColor);
        d.setCornerRadius(radiusPx);
        return d;
    }

    static GradientDrawable topRoundRect(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadii(new float[]{radiusPx, radiusPx, radiusPx, radiusPx, 0, 0, 0, 0});
        return d;
    }

    /** Tạo SeekBar tùy biến đẹp kiểu OriginOS. */
    static SeekBar makeSlider(MainActivity a, int accent, int trackBg) {
        SeekBar sb = new SeekBar(a);
        sb.setSplitTrack(false);
        int h = a.px(6);
        int pad = a.px(10);
        sb.setPadding(pad, a.px(6), pad, a.px(6));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(trackBg);
        bg.setCornerRadius(h);
        bg.setSize(-1, h);

        GradientDrawable prog = new GradientDrawable();
        prog.setColor(accent);
        prog.setCornerRadius(h);
        prog.setSize(-1, h);

        ClipDrawable clip = new ClipDrawable(prog, Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable ld = new LayerDrawable(new android.graphics.drawable.Drawable[]{bg, clip});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        sb.setProgressDrawable(ld);

        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(0xFFFFFFFF);
        thumb.setStroke(a.px(3), accent);
        thumb.setSize(a.px(20), a.px(20));
        sb.setThumb(thumb);
        sb.setThumbOffset(a.px(10));
        return sb;
    }

    /** Bottom Sheet chọn giá trị sạch đẹp kiểu OriginOS (thay Spinner cũ). */
    static void showBottomSheet(MainActivity a, String title, String[] items, int selectedIdx, OnPick onPick) {
        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout sheet = new LinearLayout(a);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(topRoundRect(a.cCard, a.px(24)));
        sheet.setPadding(a.px(18), a.px(10), a.px(18), a.px(20));

        // Thanh handle nhỏ
        View handle = new View(a);
        handle.setBackground(roundRect((a.cT2 & 0x00FFFFFF) | 0x55000000, a.px(3)));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(a.px(40), a.px(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = a.px(12);
        sheet.addView(handle, hlp);

        TextView tvTitle = a.text(title, 17, a.cT1, true);
        tvTitle.setPadding(a.px(4), 0, a.px(4), a.px(10));
        sheet.addView(tvTitle);

        ScrollView sv = new ScrollView(a);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);

        int maxH = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.56f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        sheet.addView(sv, slp);

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean sel = (i == selectedIdx);
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundRect(sel ? soft(a.cAccent) : Color.TRANSPARENT, a.px(13)));
            row.setPadding(a.px(14), a.px(13), a.px(14), a.px(13));

            TextView tv = a.text(items[i], 15, sel ? a.cAccent : a.cT1, sel);
            row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1));
            if (sel) {
                TextView chk = a.text("✓", 16, a.cAccent, true);
                row.addView(chk);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.bottomMargin = a.px(2);
            row.setOnClickListener(v -> {
                dlg.dismiss();
                onPick.onPicked(idx);
            });
            list.addView(row, rlp);
        }

        // Giới hạn chiều cao ScrollView nếu danh sách dài
        sv.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (v.getHeight() > maxH) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
                lp.height = maxH;
                v.setLayoutParams(lp);
            }
        });

        dlg.setContentView(sheet);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.45f);
        }
        dlg.show();
    }
}
