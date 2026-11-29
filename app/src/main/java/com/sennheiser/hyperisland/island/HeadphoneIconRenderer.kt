package com.sennheiser.hyperisland.island

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.HeadphoneModel

object HeadphoneIconRenderer {

    fun batteryColor(batteryPercent: Int, theme: BatteryColorTheme): Int {
        val clamped = batteryPercent.coerceIn(0, 100)
        if (theme == BatteryColorTheme.SENNHEISER_BLUE) {
            return if (batteryPercent in 0..15) {
                Color.parseColor("#FF3B30")
            } else {
                Color.parseColor("#1D8CFF")
            }
        }
        return when {
            batteryPercent < 0 -> Color.parseColor("#1D8CFF")
            clamped <= 20 -> Color.parseColor("#FF3B30")
            clamped <= 45 -> Color.parseColor("#FF9F0A")
            else -> Color.parseColor("#34C759")
        }
    }

    fun createHeadphoneBadgeBitmap(
        context: Context,
        model: HeadphoneModel,
        batteryPercentForRing: Int? = null,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        sizePx: Int = 144
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val hasRing = batteryPercentForRing != null
        val ringStroke = if (hasRing) sizePx * 0.085f else 0f
        val photoInset = if (hasRing) ringStroke + sizePx * 0.06f else sizePx * 0.03f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0D12")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.48f, bgPaint)

        val raw = BitmapFactory.decodeResource(context.resources, model.imageRes)
        if (raw != null) {
            val photoRect = RectF(photoInset, photoInset, sizePx - photoInset, sizePx - photoInset)
            val clipPath = Path().apply {
                addOval(photoRect, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(raw, null, photoRect, bmpPaint)
            canvas.restore()
            raw.recycle()
        }

        if (batteryPercentForRing != null) {
            val inset = ringStroke / 2f + sizePx * 0.02f
            val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38FFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
            }
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)

            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = batteryColor(batteryPercentForRing, colorTheme)
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
                strokeCap = Paint.Cap.ROUND
            }
            val sweep = if (batteryPercentForRing < 0) 270f else (batteryPercentForRing.coerceIn(0, 100) / 100f) * 360f
            canvas.drawArc(oval, -90f, sweep, false, progressPaint)
        }

        return out
    }

    fun createBatteryRingBitmap(
        batteryPercent: Int,
        showTextInside: Boolean,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        sizePx: Int = 128
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = sizePx * (if (showTextInside) 0.11f else 0.16f)
        val inset = stroke / 2f + sizePx * 0.08f
        val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val ringColor = batteryColor(batteryPercent, colorTheme)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val sweep = if (batteryPercent < 0) 270f else (clamped / 100f) * 360f
        canvas.drawArc(oval, -90f, sweep, false, progressPaint)

        if (showTextInside) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = sizePx * 0.30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val label = if (batteryPercent < 0) "—" else "$clamped%"
            val textY = sizePx / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(label, sizePx / 2f, textY, textPaint)
        } else {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.11f, dotPaint)
        }

        return bmp
    }

    fun createPercentTextBitmap(
        batteryPercent: Int,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        sizePx: Int = 128
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = batteryColor(batteryPercent, colorTheme)
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val label = if (batteryPercent < 0) "—" else "$clamped%"
        val textY = sizePx / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, sizePx / 2f, textY, textPaint)
        return bmp
    }

    fun createAncButtonBitmap(mode: AncMode, isSelected: Boolean, sizePx: Int = 96): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSelected) Color.parseColor("#1D8CFF") else Color.parseColor("#2A2F3B")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.46f, bgPaint)

        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSelected) Color.WHITE else Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.065f
            strokeCap = Paint.Cap.ROUND
        }

        when (mode) {
            AncMode.ANC -> {
                canvas.drawCircle(cx, cy, sizePx * 0.16f, fgPaint)
                canvas.drawArc(
                    RectF(cx - sizePx * 0.30f, cy - sizePx * 0.30f, cx + sizePx * 0.30f, cy + sizePx * 0.30f),
                    -45f, 90f, false, fgPaint
                )
                canvas.drawArc(
                    RectF(cx - sizePx * 0.30f, cy - sizePx * 0.30f, cx + sizePx * 0.30f, cy + sizePx * 0.30f),
                    135f, 90f, false, fgPaint
                )
            }
            AncMode.TRANSPARENCY -> {
                val fillDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgPaint.color
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, sizePx * 0.09f, fillDot)
                canvas.drawCircle(cx, cy, sizePx * 0.22f, fgPaint)
                fgPaint.alpha = 150
                canvas.drawCircle(cx, cy, sizePx * 0.34f, fgPaint)
            }
            AncMode.OFF -> {
                canvas.drawCircle(cx, cy, sizePx * 0.24f, fgPaint)
                canvas.drawLine(
                    cx - sizePx * 0.20f, cy + sizePx * 0.20f,
                    cx + sizePx * 0.20f, cy - sizePx * 0.20f,
                    fgPaint
                )
            }
        }

        return bmp
    }
}
