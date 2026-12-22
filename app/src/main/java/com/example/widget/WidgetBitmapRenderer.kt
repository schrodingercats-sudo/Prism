package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF

data class WidgetBarSegment(
    val fraction: Float,
    val colorInt: Int
)

object WidgetBitmapRenderer {

    /**
     * Renders a crisp flat solid rounded card background (pure Black / AMOLED Black / White)
     * with a clean neutral hairline border. Zero gradients, zero glowing orbs, zero purple.
     */
    fun renderCardBackground(
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
        fillColorInt: Int,
        borderColorInt: Int,
        borderWidthPx: Float,
        @Suppress("UNUSED_PARAMETER") isDark: Boolean = true,
        @Suppress("UNUSED_PARAMETER") accentColorInt: Int = fillColorInt
    ): Bitmap {
        val w = widthPx.coerceAtLeast(32)
        val h = heightPx.coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inset = borderWidthPx / 2f
        val rect = RectF(inset, inset, w - inset, h - inset)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColorInt
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColorInt
            strokeWidth = borderWidthPx.coerceAtLeast(1.25f)
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)

        return bitmap
    }

    fun renderSegmentedBar(
        widthPx: Int,
        heightPx: Int,
        segments: List<WidgetBarSegment>,
        trackColorInt: Int,
        gapPx: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(48)
        val h = heightPx.coerceAtLeast(6)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = h / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColorInt
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)

        val active = segments.filter { it.fraction > 0.002f }
        if (active.isEmpty()) return bitmap

        val totalFraction = if (active.size == 1) 1f else active.sumOf { it.fraction.toDouble() }.toFloat().coerceAtLeast(1f)
        val totalGaps = (active.size - 1).coerceAtLeast(0) * gapPx
        val usable = (w - totalGaps).coerceAtLeast(0f)

        var x = 0f
        active.forEachIndexed { idx, seg ->
            val ratio = (seg.fraction / totalFraction).coerceIn(0f, 1f)
            val segW = (usable * ratio).coerceAtLeast(h.toFloat())
            val clamped = segW.coerceAtMost(w - x)
            if (clamped > 0f) {
                paint.color = seg.colorInt
                canvas.drawRoundRect(RectF(x, 0f, x + clamped, h.toFloat()), radius, radius, paint)
            }
            x += clamped + if (idx < active.lastIndex) gapPx else 0f
        }
        return bitmap
    }

    fun renderMiniMemoryStrip(
        widthPx: Int,
        heightPx: Int,
        cells: Int,
        filledCells: Int,
        filledColorInt: Int,
        inactiveColorInt: Int
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(10)
        val count = cells.coerceIn(10, 36)
        val filled = filledCells.coerceIn(0, count)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val gap = (w * 0.008f).coerceIn(2f, 5f)
        val cellW = ((w - gap * (count - 1)) / count).coerceAtLeast(3f)
        val corner = (minOf(cellW, h.toFloat()) * 0.28f).coerceAtLeast(1.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (i in 0 until count) {
            paint.color = if (i < filled) filledColorInt else inactiveColorInt
            val left = i * (cellW + gap)
            canvas.drawRoundRect(RectF(left, 0f, left + cellW, h.toFloat()), corner, corner, paint)
        }
        return bitmap
    }

    fun renderMemoryGrid(
        widthPx: Int,
        heightPx: Int,
        columns: Int,
        rows: Int,
        filledCells: Int,
        filledColorInt: Int,
        inactiveColorInt: Int,
        warningThresholdFraction: Float?,
        warningColorInt: Int
    ): Bitmap {
        val w = widthPx.coerceAtLeast(80)
        val h = heightPx.coerceAtLeast(48)
        val cols = columns.coerceAtLeast(4)
        val rws = rows.coerceAtLeast(2)
        val total = cols * rws
        val filled = filledCells.coerceIn(0, total)

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val gap = (w * 0.015f).coerceIn(2f, 6f)
        val cellW = ((w - gap * (cols - 1)) / cols).coerceAtLeast(2f)
        val cellH = ((h - gap * (rws - 1)) / rws).coerceAtLeast(2f)
        val cell = minOf(cellW, cellH)
        val gridW = cell * cols + gap * (cols - 1)
        val gridH = cell * rws + gap * (rws - 1)
        val startX = (w - gridW) / 2f
        val startY = (h - gridH) / 2f
        val corner = (cell * 0.26f).coerceAtLeast(1.5f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (r in 0 until rws) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                paint.color = if (idx < filled) filledColorInt else inactiveColorInt
                val left = startX + c * (cell + gap)
                val top = startY + r * (cell + gap)
                canvas.drawRoundRect(RectF(left, top, left + cell, top + cell), corner, corner, paint)
            }
        }

        if (warningThresholdFraction != null) {
            val rowPos = warningThresholdFraction.coerceIn(0.05f, 0.98f) * rws
            val lineY = startY + rowPos * (cell + gap) - gap * 0.5f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = warningColorInt
                alpha = 200
                strokeWidth = (h * 0.02f).coerceIn(1.5f, 3f)
                pathEffect = DashPathEffect(floatArrayOf(9f, 6f), 0f)
            }
            canvas.drawLine(startX, lineY, startX + gridW, lineY, linePaint)
        }

        return bitmap
    }
}
