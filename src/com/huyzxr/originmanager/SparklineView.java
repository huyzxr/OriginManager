package com.huyzxr.originmanager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** Biểu đồ đường mini (Sparkline) vẽ bằng Canvas thuần, hỗ trợ 1 hoặc 2 chuỗi 60 giây. */
final class SparklineView extends View {
    private static final int CAP = 60;

    private final float[] s1 = new float[CAP];
    private final float[] s2 = new float[CAP];
    private int count;
    private boolean hasSecond;

    private int c1 = 0xFF007AFF;
    private int c2 = 0xFF8E5CFF;
    private int cGrid = 0x20888888;
    private int cLabel = 0xFF8E8E93;

    private boolean fixedBounds;
    private float fixedMin, fixedMax;
    private String unit = "";

    private final Paint pGrid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLine1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLine2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pFill1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path1 = new Path();
    private final Path fillPath1 = new Path();
    private final Path path2 = new Path();
    private final float dp;

    SparklineView(Context ctx) {
        super(ctx);
        dp = ctx.getResources().getDisplayMetrics().density;
        pGrid.setStyle(Paint.Style.STROKE);
        pGrid.setStrokeWidth(Math.max(1f, dp * 0.7f));
        pLine1.setStyle(Paint.Style.STROKE);
        pLine1.setStrokeWidth(dp * 2.2f);
        pLine1.setStrokeCap(Paint.Cap.ROUND);
        pLine1.setStrokeJoin(Paint.Join.ROUND);
        pLine2.setStyle(Paint.Style.STROKE);
        pLine2.setStrokeWidth(dp * 2.0f);
        pLine2.setStrokeCap(Paint.Cap.ROUND);
        pLine2.setStrokeJoin(Paint.Join.ROUND);
        pFill1.setStyle(Paint.Style.FILL);
        pDot.setStyle(Paint.Style.FILL);
        pText.setTextSize(dp * 10f);
    }

    void configure(int color1, int color2, int gridColor, int labelColor, boolean secondSeries, String unitSuffix) {
        c1 = color1;
        c2 = color2;
        cGrid = gridColor;
        cLabel = labelColor;
        hasSecond = secondSeries;
        unit = unitSuffix == null ? "" : unitSuffix;
        pGrid.setColor(cGrid);
        pLine1.setColor(c1);
        pLine2.setColor(c2);
        pText.setColor(cLabel);
        invalidate();
    }

    void setFixedBounds(float min, float max) {
        fixedBounds = true;
        fixedMin = min;
        fixedMax = max;
        invalidate();
    }

    void push(float v1, float v2) {
        if (count < CAP) {
            s1[count] = v1;
            s2[count] = v2;
            count++;
        } else {
            System.arraycopy(s1, 1, s1, 0, CAP - 1);
            System.arraycopy(s2, 1, s2, 0, CAP - 1);
            s1[CAP - 1] = v1;
            s2[CAP - 1] = v2;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padL = dp * 4;
        float padR = dp * 38;
        float padT = dp * 8;
        float padB = dp * 8;
        float chartW = Math.max(1f, w - padL - padR);
        float chartH = Math.max(1f, h - padT - padB);

        // Xác định min / max
        float lo, hi;
        if (fixedBounds) {
            lo = fixedMin;
            hi = fixedMax;
        } else {
            lo = Float.MAX_VALUE;
            hi = -Float.MAX_VALUE;
            for (int i = 0; i < count; i++) {
                if (!Float.isNaN(s1[i])) { lo = Math.min(lo, s1[i]); hi = Math.max(hi, s1[i]); }
                if (hasSecond && !Float.isNaN(s2[i])) { lo = Math.min(lo, s2[i]); hi = Math.max(hi, s2[i]); }
            }
            if (lo > hi) { lo = 0f; hi = 10f; }
            float span = hi - lo;
            if (span < 4f) {
                float mid = (lo + hi) * 0.5f;
                lo = mid - 2f;
                hi = mid + 2f;
            } else {
                lo -= span * 0.12f;
                hi += span * 0.12f;
            }
        }
        float range = Math.max(0.001f, hi - lo);

        // 3 đường lưới ngang + nhãn max / mid / min bên phải
        float midVal = (lo + hi) * 0.5f;
        float[] gridVals = {hi, midVal, lo};
        for (int g = 0; g < 3; g++) {
            float y = padT + chartH * (g / 2f);
            canvas.drawLine(padL, y, padL + chartW, y, pGrid);
            String lbl = fmtAxis(gridVals[g]) + unit;
            canvas.drawText(lbl, padL + chartW + dp * 4, y + dp * 3.5f, pText);
        }

        if (count < 2) return;

        float stepX = chartW / (CAP - 1);
        float startX = padL + chartW - (count - 1) * stepX;

        // Vẽ chuỗi 2 trước (để chuỗi 1 nổi hơn)
        if (hasSecond) {
            drawSeries(canvas, s2, path2, null, pLine2, c2, startX, stepX, padT, chartH, lo, range, false);
        }
        drawSeries(canvas, s1, path1, fillPath1, pLine1, c1, startX, stepX, padT, chartH, lo, range, true);
    }

    private void drawSeries(Canvas canvas, float[] arr, Path linePath, Path fillPath,
                            Paint linePaint, int color, float startX, float stepX,
                            float padT, float chartH, float lo, float range, boolean withFill) {
        linePath.reset();
        if (fillPath != null) fillPath.reset();

        boolean started = false;
        float firstX = 0, lastX = 0, lastY = 0;
        for (int i = 0; i < count; i++) {
            float v = arr[i];
            if (Float.isNaN(v)) continue;
            float x = startX + i * stepX;
            float norm = Math.max(0f, Math.min(1f, (v - lo) / range));
            float y = padT + chartH * (1f - norm);
            if (!started) {
                linePath.moveTo(x, y);
                if (fillPath != null) fillPath.moveTo(x, y);
                firstX = x;
                started = true;
            } else {
                float cx = (lastX + x) * 0.5f;
                linePath.cubicTo(cx, lastY, cx, y, x, y);
                if (fillPath != null) fillPath.cubicTo(cx, lastY, cx, y, x, y);
            }
            lastX = x;
            lastY = y;
        }
        if (!started) return;

        if (withFill && fillPath != null) {
            fillPath.lineTo(lastX, padT + chartH);
            fillPath.lineTo(firstX, padT + chartH);
            fillPath.close();
            pFill1.setShader(new LinearGradient(0, padT, 0, padT + chartH,
                    (color & 0x00FFFFFF) | 0x42000000,
                    (color & 0x00FFFFFF) | 0x04000000,
                    Shader.TileMode.CLAMP));
            canvas.drawPath(fillPath, pFill1);
        }

        canvas.drawPath(linePath, linePaint);

        // Điểm sáng ở mẫu mới nhất
        pDot.setColor((color & 0x00FFFFFF) | 0x38000000);
        canvas.drawCircle(lastX, lastY, dp * 5.2f, pDot);
        pDot.setColor(color);
        canvas.drawCircle(lastX, lastY, dp * 2.8f, pDot);
    }

    private static String fmtAxis(float v) {
        if (Math.abs(v) >= 10f || Math.abs(v - Math.round(v)) < 0.05f) {
            return String.valueOf(Math.round(v));
        }
        return HardwareModel.fmt1(v);
    }
}
