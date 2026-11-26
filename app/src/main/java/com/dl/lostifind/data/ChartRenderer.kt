package com.dl.lostifind.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max

/**
 * Draws simple bar/pie charts to a [Bitmap] using plain Canvas primitives — no
 * external charting library required. The same bitmaps are reused across the
 * PDF, DOCX, and HTML admin report exports so all three formats show identical
 * charts.
 */
object ChartRenderer {

    fun renderBarChart(
        width: Int,
        height: Int,
        title: String,
        labels: List<String>,
        values: List<Int>,
        barColor: Int = Color.parseColor("#1D9E75")
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 26f; isFakeBoldText = true
        }
        canvas.drawText(title, 20f, 34f, titlePaint)

        val chartTop = 60f
        val chartBottom = height - 60f
        val chartLeft = 40f
        val chartRight = width - 20f
        val chartHeight = chartBottom - chartTop
        val maxVal = max(values.maxOrNull() ?: 0, 1)

        val axisPaint = Paint().apply { color = Color.parseColor("#D1D5DB"); strokeWidth = 2f }
        canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, axisPaint)

        val n = values.size.coerceAtLeast(1)
        val slot = (chartRight - chartLeft) / n
        val barWidth = (slot * 0.5f).coerceAtMost(70f)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280"); textSize = 16f; textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 17f; textAlign = Paint.Align.CENTER; isFakeBoldText = true
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor }

        values.forEachIndexed { i, v ->
            val barH = (v.toFloat() / maxVal) * (chartHeight - 24f)
            val x = chartLeft + i * slot + (slot - barWidth) / 2
            val top = chartBottom - barH
            val rect = RectF(x, top, x + barWidth, chartBottom)
            canvas.drawRoundRect(rect, 6f, 6f, barPaint)
            canvas.drawText("$v", x + barWidth / 2, top - 8f, valuePaint)
            val label = labels.getOrElse(i) { "" }
            canvas.drawText(label, x + barWidth / 2, chartBottom + 24f, labelPaint)
        }
        return bmp
    }

    fun renderPieChart(
        width: Int,
        height: Int,
        title: String,
        labels: List<String>,
        values: List<Int>,
        colors: List<Int>
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 26f; isFakeBoldText = true
        }
        canvas.drawText(title, 20f, 34f, titlePaint)

        val total = max(values.sum(), 1)
        val diameter = height - 70f
        val cx = 30f + diameter / 2f
        val cy = 55f + diameter / 2f
        val rect = RectF(cx - diameter / 2f, cy - diameter / 2f, cx + diameter / 2f, cy + diameter / 2f)

        var startAngle = -90f
        val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (values.sum() == 0) {
            slicePaint.color = Color.parseColor("#F3F4F6")
            canvas.drawArc(rect, 0f, 360f, true, slicePaint)
        } else {
            values.forEachIndexed { i, v ->
                if (v <= 0) return@forEachIndexed
                val sweep = 360f * v / total
                slicePaint.color = colors.getOrElse(i) { Color.GRAY }
                canvas.drawArc(rect, startAngle, sweep, true, slicePaint)
                startAngle += sweep
            }
        }

        // Legend to the right of the pie
        val legendX = rect.right + 30f
        var legendY = 70f
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 16f; color = Color.parseColor("#374151") }
        labels.forEachIndexed { i, label ->
            val swatch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.getOrElse(i) { Color.GRAY } }
            canvas.drawRect(legendX, legendY - 13f, legendX + 15f, legendY + 2f, swatch)
            canvas.drawText("$label (${values.getOrElse(i) { 0 }})", legendX + 22f, legendY, legendPaint)
            legendY += 24f
        }
        return bmp
    }
}
