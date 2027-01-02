package com.huyzxr.originmanager

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/** Biểu đồ Sparkline 60 giây vẽ bằng Compose Canvas thuần, hỗ trợ 1 hoặc 2 chuỗi dữ liệu. */
@Composable
fun GlasmioSparkline(
    series1: List<Float>,
    color1: Color,
    gridColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    series2: List<Float> = emptyList(),
    color2: Color = Color.Transparent,
    fixedMin: Float? = null,
    fixedMax: Float? = null,
    unit: String = "",
    capacity: Int = 60,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val padL = 4.dp.toPx()
        val padR = 40.dp.toPx()
        val padT = 8.dp.toPx()
        val padB = 8.dp.toPx()
        val chartW = (w - padL - padR).coerceAtLeast(1f)
        val chartH = (h - padT - padB).coerceAtLeast(1f)

        val hasSecond = series2.isNotEmpty()
        var lo: Float
        var hi: Float
        if (fixedMin != null && fixedMax != null) {
            lo = fixedMin
            hi = fixedMax
        } else {
            lo = Float.MAX_VALUE
            hi = -Float.MAX_VALUE
            for (v in series1) if (!v.isNaN()) { lo = minOf(lo, v); hi = maxOf(hi, v) }
            if (hasSecond) for (v in series2) if (!v.isNaN()) { lo = minOf(lo, v); hi = maxOf(hi, v) }
            if (lo > hi) { lo = 0f; hi = 10f }
            val span = hi - lo
            if (span < 4f) {
                val mid = (lo + hi) * 0.5f
                lo = mid - 2f
                hi = mid + 2f
            } else {
                lo -= span * 0.12f
                hi += span * 0.12f
            }
        }
        val range = (hi - lo).coerceAtLeast(0.001f)

        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 10.dp.toPx()
        }
        val gridVals = floatArrayOf(hi, (lo + hi) * 0.5f, lo)
        for (g in 0..2) {
            val y = padT + chartH * (g / 2f)
            drawLine(
                color = gridColor,
                start = Offset(padL, y),
                end = Offset(padL + chartW, y),
                strokeWidth = 0.8.dp.toPx(),
            )
            val lbl = fmtAxis(gridVals[g]) + unit
            drawContext.canvas.nativeCanvas.drawText(lbl, padL + chartW + 5.dp.toPx(), y + 3.5.dp.toPx(), textPaint)
        }

        fun drawSeries(values: List<Float>, color: Color, strokeDp: Float, withFill: Boolean) {
            if (values.size < 2) return
            val stepX = chartW / (capacity - 1).coerceAtLeast(1)
            val startX = padL + chartW - (values.size - 1) * stepX
            val line = Path()
            val fill = if (withFill) Path() else null
            var started = false
            var firstX = 0f
            var lastX = 0f
            var lastY = 0f
            for (i in values.indices) {
                val v = values[i]
                if (v.isNaN()) continue
                val x = startX + i * stepX
                val norm = ((v - lo) / range).coerceIn(0f, 1f)
                val y = padT + chartH * (1f - norm)
                if (!started) {
                    line.moveTo(x, y)
                    fill?.moveTo(x, y)
                    firstX = x
                    started = true
                } else {
                    val cx = (lastX + x) * 0.5f
                    line.cubicTo(cx, lastY, cx, y, x, y)
                    fill?.cubicTo(cx, lastY, cx, y, x, y)
                }
                lastX = x
                lastY = y
            }
            if (!started) return

            if (fill != null) {
                fill.lineTo(lastX, padT + chartH)
                fill.lineTo(firstX, padT + chartH)
                fill.close()
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)),
                        startY = padT,
                        endY = padT + chartH,
                    ),
                )
            }
            drawPath(
                path = line,
                color = color,
                style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(color = color.copy(alpha = 0.25f), radius = 5.5.dp.toPx(), center = Offset(lastX, lastY))
            drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(lastX, lastY))
        }

        if (hasSecond) drawSeries(series2, color2, 2.0f, withFill = false)
        drawSeries(series1, color1, 2.3f, withFill = true)
    }
}

private fun fmtAxis(v: Float): String =
    if (abs(v) >= 10f || abs(v - v.roundToInt()) < 0.05f) v.roundToInt().toString()
    else HardwareModel.fmt1(v.toDouble())
