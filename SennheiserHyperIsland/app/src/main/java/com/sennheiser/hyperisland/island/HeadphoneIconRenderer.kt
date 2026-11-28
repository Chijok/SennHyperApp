package com.sennheiser.hyperisland.island

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.HeadphoneModel

/**
 * Renders model-specific Sennheiser headphone badges, minimalist/labeled battery rings,
 * and ANC toggle icons for Xiaomi Hyper Island (`miui.focus.pics`).
 */
object HeadphoneIconRenderer {

    fun createHeadphoneBadgeBitmap(model: HeadphoneModel, sizePx: Int = 128): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        // Dark circular backdrop with subtle rim
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181C24")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.47f, bgPaint)

        val accentColor = Color.parseColor(model.accentHex)

        when (model) {
            HeadphoneModel.ACCENTUM -> drawAccentum(canvas, sizePx, accentColor, isPlus = false)
            HeadphoneModel.ACCENTUM_PLUS -> drawAccentum(canvas, sizePx, accentColor, isPlus = true)
            HeadphoneModel.MOMENTUM_4 -> drawMomentum4(canvas, sizePx, accentColor)
            HeadphoneModel.MOMENTUM_5 -> drawMomentum5(canvas, sizePx, accentColor)
        }

        return bmp
    }

    private fun drawAccentum(canvas: Canvas, s: Int, accentColor: Int, isPlus: Boolean) {
        // Slim sculpted headband
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = s * (if (isPlus) 0.088f else 0.078f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(
            RectF(s * 0.24f, s * 0.22f, s * 0.76f, s * 0.76f),
            180f, 180f, false, bandPaint
        )

        // Earcups
        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val r = s * 0.085f
        canvas.drawRoundRect(RectF(s * 0.19f, s * 0.47f, s * 0.34f, s * 0.77f), r, r, cupPaint)
        canvas.drawRoundRect(RectF(s * 0.66f, s * 0.47f, s * 0.81f, s * 0.77f), r, r, cupPaint)

        // Accentum Plus gets the signature blue/metallic vertical touch strip
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        if (isPlus) {
            canvas.drawRoundRect(RectF(s * 0.245f, s * 0.54f, s * 0.295f, s * 0.70f), 4f, 4f, stripePaint)
            canvas.drawRoundRect(RectF(s * 0.705f, s * 0.54f, s * 0.755f, s * 0.70f), 4f, 4f, stripePaint)
            // Small "+" indicator at top of headband
            val plusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                strokeWidth = s * 0.035f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(s * 0.50f, s * 0.31f, s * 0.50f, s * 0.41f, plusPaint)
            canvas.drawLine(s * 0.45f, s * 0.36f, s * 0.55f, s * 0.36f, plusPaint)
        } else {
            canvas.drawCircle(s * 0.265f, s * 0.62f, s * 0.025f, stripePaint)
            canvas.drawCircle(s * 0.735f, s * 0.62f, s * 0.025f, stripePaint)
        }
    }

    private fun drawMomentum4(canvas: Canvas, s: Int, accentColor: Int) {
        // Iconic wide fabric-wrapped headband
        val outerBand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = s * 0.105f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(
            RectF(s * 0.23f, s * 0.20f, s * 0.77f, s * 0.76f),
            180f, 180f, false, outerBand
        )

        // Flat, wide oval Momentum 4 earcups
        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val r = s * 0.11f
        canvas.drawRoundRect(RectF(s * 0.17f, s * 0.46f, s * 0.35f, s * 0.79f), r, r, cupPaint)
        canvas.drawRoundRect(RectF(s * 0.65f, s * 0.46f, s * 0.83f, s * 0.79f), r, r, cupPaint)

        // Signature copper/gold hinge accent rings (Momentum 4 Special/Copper cue)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = s * 0.035f
        }
        canvas.drawCircle(s * 0.26f, s * 0.625f, s * 0.055f, ringPaint)
        canvas.drawCircle(s * 0.74f, s * 0.625f, s * 0.055f, ringPaint)
    }

    private fun drawMomentum5(canvas: Canvas, s: Int, accentColor: Int) {
        // Sculpted dual-tone flagship headband
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = s * 0.095f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(
            RectF(s * 0.22f, s * 0.19f, s * 0.78f, s * 0.75f),
            180f, 180f, false, bandPaint
        )

        // Inner titanium accent arc
        val innerArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = s * 0.032f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(
            RectF(s * 0.30f, s * 0.27f, s * 0.70f, s * 0.67f),
            200f, 140f, false, innerArc
        )

        // Sleek elongated flagship earcups
        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val r = s * 0.10f
        canvas.drawRoundRect(RectF(s * 0.17f, s * 0.45f, s * 0.34f, s * 0.80f), r, r, cupPaint)
        canvas.drawRoundRect(RectF(s * 0.66f, s * 0.45f, s * 0.83f, s * 0.80f), r, r, cupPaint)

        // Bright titanium accent bars
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(s * 0.23f, s * 0.53f, s * 0.28f, s * 0.72f), 6f, 6f, barPaint)
        canvas.drawRoundRect(RectF(s * 0.72f, s * 0.53f, s * 0.77f, s * 0.72f), 6f, 6f, barPaint)
    }

    /**
     * Renders the battery progress ring.
     * @param showTextInside true -> shows large bold "84%" inside the ring;
     *                       false -> clean minimalist ring without redundant text.
     */
    fun createBatteryRingBitmap(
        batteryPercent: Int,
        showTextInside: Boolean,
        sizePx: Int = 128
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = sizePx * (if (showTextInside) 0.11f else 0.15f)
        val inset = stroke / 2f + sizePx * 0.08f
        val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)

        val ringColor = when {
            batteryPercent < 0 -> Color.parseColor("#3B82F6")
            clamped <= 20 -> Color.parseColor("#FF3B30")
            clamped <= 45 -> Color.parseColor("#FF9F0A")
            else -> Color.parseColor("#34C759")
        }

        // Background track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        // Active charge arc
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
            // Subtle center dot matching battery health color for a clean AirPods/Xiaomi Buds look
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.10f, dotPaint)
        }

        return bmp
    }

    /** Renders a circular action button icon for ANC / Transparency / Off inside expanded Hyper Island. */
    fun createAncButtonBitmap(mode: AncMode, isSelected: Boolean, sizePx: Int = 96): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSelected) Color.parseColor("#3B82F6") else Color.parseColor("#2A2F3B")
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
                // Shield / noise-blocking waves icon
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
                // Open concentric sound-pass rings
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
                // Diagonal slash through circle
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
