package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

data class WidgetBarSegment(
    val fraction: Float,
    val colorInt: Int
)

object WidgetBitmapRenderer {

    /**
     * Renders a Liquid Glass rounded surface with vertical tint gradient, soft ambient
     * sapphire/violet refraction light wells, top specular sheen, and dual-weight hairline rim.
     */
    fun renderCardBackground(
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
        fillColorInt: Int,
        borderColorInt: Int,
        borderWidthPx: Float,
        isDark: Boolean = true,
        accentColorInt: Int = Color.rgb(120, 169, 250)
    ): Bitmap {
        val w = widthPx.coerceAtLeast(32)
        val h = heightPx.coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inset = borderWidthPx / 2f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }

        val alpha = Color.alpha(fillColorInt).coerceIn(110, 255)
        val r = Color.red(fillColorInt)
        val g = Color.green(fillColorInt)
        val b = Color.blue(fillColorInt)

        val topColor = Color.argb(
            (alpha * 1.04f).toInt().coerceIn(0, 255),
            (r + if (isDark) 16 else 8).coerceIn(0, 255),
            (g + if (isDark) 20 else 8).coerceIn(0, 255),
            (b + if (isDark) 32 else 12).coerceIn(0, 255)
        )
        val bottomColor = Color.argb(
            (alpha * 0.94f).toInt().coerceIn(0, 255),
            (r - if (isDark) 6 else 10).coerceIn(0, 255),
            (g - if (isDark) 6 else 10).coerceIn(0, 255),
            (b - if (isDark) 2 else 6).coerceIn(0, 255)
        )

        canvas.save()
        canvas.clipPath(clipPath)

        // Base glass tint gradient
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(0f, 0f, w * 0.35f, h.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(rect, basePaint)

        // Soft top-left ambient refraction light well
        val blob1Radius = maxOf(w, h) * 0.65f
        val blob1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.14f,
                h * 0.12f,
                blob1Radius,
                Color.argb(if (isDark) 56 else 42, Color.red(accentColorInt), Color.green(accentColorInt), Color.blue(accentColorInt)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, blob1Paint)

        // Soft bottom-right violet ambient light well
        val blob2Radius = maxOf(w, h) * 0.58f
        val blob2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.88f,
                h * 0.90f,
                blob2Radius,
                Color.argb(if (isDark) 44 else 30, 179, 154, 245),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, blob2Paint)

        // Smooth top specular sheen fade (no hard horizontal edge)
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                h * 0.42f,
                Color.argb(if (isDark) 34 else 95, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h * 0.42f, sheenPaint)
        canvas.restore()

        // Outer refractive gradient rim (bright upper edge, soft lower edge)
        val rimTop = Color.argb(
            if (isDark) 132 else 210,
            255,
            255,
            255
        )
        val rimBottom = Color.argb(
            (Color.alpha(borderColorInt) * 0.65f).toInt().coerceIn(32, 110),
            Color.red(borderColorInt),
            Color.green(borderColorInt),
            Color.blue(borderColorInt)
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx.coerceAtLeast(1.5f)
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), rimTop, rimBottom, Shader.TileMode.CLAMP)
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
