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
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.design.DesignSystem
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.design.SystemVendor
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.AppUiTheme
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneModel

object HeadphoneIconRenderer {

    fun getMaterialYouAccent(context: Context): Int {
        return try {
            ContextCompat.getColor(context, android.R.color.system_accent1_300)
        } catch (_: Throwable) {
            Color.parseColor("#007BE5")
        }
    }

    /** Resolves active ANC button / accent color matching the selected AppUiTheme. */
    fun resolveAppAccentColor(context: Context, appTheme: AppUiTheme): Int {
        val detected = SystemUiDetector.detect()
        val vendor = DesignSystem.resolveVendor(appTheme, detected)
        return when (appTheme) {
            AppUiTheme.AUTO -> when (vendor) {
                SystemVendor.ONE_UI -> Color.parseColor("#3E91FF")
                else -> Color.parseColor("#007BE5")
            }
            AppUiTheme.HYPER_OS -> Color.parseColor("#007BE5")
            AppUiTheme.ONE_UI -> Color.parseColor("#3E91FF")
            AppUiTheme.SMART_CONTROL -> Color.parseColor("#009CDE")
            AppUiTheme.MATERIAL_YOU -> getMaterialYouAccent(context)
        }
    }

    fun batteryColor(
        batteryPercent: Int,
        theme: BatteryColorTheme
    ): Int {
        val clamped = batteryPercent.coerceIn(0, 100)
        return when (theme) {
            BatteryColorTheme.SENNHEISER_BLUE ->
                if (batteryPercent in 0..15) Color.parseColor("#FF3B30") else Color.parseColor("#009CDE")
            BatteryColorTheme.HYPER_OS ->
                if (batteryPercent in 0..20) Color.parseColor("#FF3B30") else Color.parseColor("#F2F4F8")
            BatteryColorTheme.ONE_UI ->
                if (batteryPercent in 0..15) Color.parseColor("#FF453A") else Color.parseColor("#F2F4F8")
            BatteryColorTheme.DYNAMIC -> when {
                batteryPercent < 0 -> Color.parseColor("#009CDE")
                clamped <= 20 -> Color.parseColor("#FF3B30")
                clamped <= 45 -> Color.parseColor("#FF9F0A")
                else -> Color.parseColor("#34C759")
            }
        }
    }

    fun toHexColor(colorInt: Int): String {
        return String.format("#%06X", 0xFFFFFF and colorInt)
    }

    fun isColorBright(colorInt: Int): Boolean {
        val r = Color.red(colorInt)
        val g = Color.green(colorInt)
        val b = Color.blue(colorInt)
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        return lum > 155.0
    }

    private fun decodeDrawableBitmap(context: Context, @DrawableRes resId: Int, targetPx: Int): Bitmap? {
        BitmapFactory.decodeResource(context.resources, resId)?.let { return it }
        val drawable = ContextCompat.getDrawable(context, resId) ?: return null
        val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(c)
        return bmp
    }

    /**
     * Renders one half (Left or Right earbud) for the Split TWS Hyper Island mini-pill.
     * Supports all 5 BatteryDisplayMode styles cleanly without the case.
     */
    fun createTwsBudSideBitmap(
        context: Context,
        @DrawableRes budResId: Int,
        batteryPercent: Int,
        displayMode: BatteryDisplayMode,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        isRightSide: Boolean = false,
        heightPx: Int = 144
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val hasValid = batteryPercent in 0..100
        val pctLabel = if (hasValid) "$clamped%" else "—"
        val ringColor = if (hasValid) batteryColor(clamped, colorTheme) else Color.parseColor("#8892A0")

        // Wide capsule side: [Bud in Ring] + [% text] on Left, or [% text] + [Bud in Ring] on Right
        val showRingAroundBud = displayMode != BatteryDisplayMode.HYPER_OS_BATTERY &&
            displayMode != BatteryDisplayMode.ONE_UI_BATTERY
        val showTextBeside = displayMode != BatteryDisplayMode.INSIDE_RING_ONLY

        val widthPx = if (showTextBeside) (heightPx * 1.92f).toInt() else heightPx
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val circleSize = heightPx.toFloat()
        val circleLeft = if (showTextBeside && isRightSide) (widthPx - circleSize) else 0f
        val cx = circleLeft + circleSize / 2f
        val cy = circleSize / 2f

        // Dark circular backdrop under bud
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0D12")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, circleSize * 0.47f, bgPaint)

        val ringStroke = if (showRingAroundBud) circleSize * 0.085f else 0f
        val photoInset = if (showRingAroundBud) ringStroke + circleSize * 0.08f else circleSize * 0.08f
        val raw = decodeDrawableBitmap(context, budResId, heightPx)
        if (raw != null) {
            val photoRect = RectF(
                circleLeft + photoInset,
                photoInset,
                circleLeft + circleSize - photoInset,
                circleSize - photoInset
            )
            val clipPath = Path().apply { addOval(photoRect, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(raw, null, photoRect, bmpPaint)
            canvas.restore()
            raw.recycle()
        }

        if (showRingAroundBud && hasValid) {
            val inset = ringStroke / 2f + circleSize * 0.02f
            val oval = RectF(
                circleLeft + inset,
                inset,
                circleLeft + circleSize - inset,
                circleSize - inset
            )
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38FFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
            }
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ringColor
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)
            canvas.drawArc(oval, -90f, (clamped / 100f) * 360f, false, arcPaint)
        }

        if (showTextBeside) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ||
                    displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) Color.WHITE else ringColor
                textSize = heightPx * 0.40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val textCenterX = if (isRightSide) {
                (widthPx - circleSize) / 2f
            } else {
                circleSize + (widthPx - circleSize) / 2f
            }
            val fm = textPaint.fontMetrics
            val textY = heightPx / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(pctLabel, textCenterX, textY, textPaint)
        }

        return out
    }

    /**
     * Renders a full-size square circular badge for a single TWS earbud (Left or Right),
     * optionally surrounded by a battery progress ring. Uses a 1:1 aspect ratio so HyperOS
     * bigIslandArea renders it at full native island height without vertical shrinking.
     */
    fun createSingleBudBadgeBitmap(
        context: Context,
        @DrawableRes budResId: Int,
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
        val photoInset = if (hasRing) ringStroke + sizePx * 0.06f else sizePx * 0.04f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0D12")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.48f, bgPaint)

        val raw = decodeDrawableBitmap(context, budResId, sizePx)
        if (raw != null) {
            val photoRect = RectF(photoInset, photoInset, sizePx - photoInset, sizePx - photoInset)
            val clipPath = Path().apply { addOval(photoRect, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(raw, null, photoRect, bmpPaint)
            canvas.restore()
            raw.recycle()
        }

        if (hasRing && batteryPercentForRing != null && batteryPercentForRing in 0..100) {
            val inset = ringStroke / 2f + sizePx * 0.02f
            val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38FFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
            }
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = batteryColor(batteryPercentForRing, colorTheme)
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)
            canvas.drawArc(oval, -90f, (batteryPercentForRing / 100f) * 360f, false, arcPaint)
        }

        return out
    }

    fun createHeadphoneBadgeBitmap(
        context: Context,
        model: HeadphoneModel,
        batteryPercentForRing: Int? = null,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        sizePx: Int = 144,
        leftBattery: Int = -1,
        rightBattery: Int = -1,
        isTwsSplit: Boolean = false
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

        val raw = decodeDrawableBitmap(context, model.imageRes, sizePx)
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

            val useDualArc = isTwsSplit && leftBattery in 0..100 && rightBattery in 0..100
            if (useDualArc) {
                val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = batteryColor(leftBattery, colorTheme)
                    style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                    strokeCap = Paint.Cap.ROUND
                }
                val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = batteryColor(rightBattery, colorTheme)
                    style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawArc(oval, 106f, (leftBattery.coerceIn(0, 100) / 100f) * 148f, false, leftPaint)
                canvas.drawArc(oval, 74f, -(rightBattery.coerceIn(0, 100) / 100f) * 148f, false, rightPaint)
            } else {
                val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = batteryColor(batteryPercentForRing, colorTheme)
                    style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                    strokeCap = Paint.Cap.ROUND
                }
                val sweep = if (batteryPercentForRing < 0) 270f else (batteryPercentForRing.coerceIn(0, 100) / 100f) * 360f
                canvas.drawArc(oval, -90f, sweep, false, progressPaint)
            }
        }

        return out
    }

    fun createDisconnectedHeadphoneBadgeBitmap(
        context: Context,
        sizePx: Int = 144
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val ringStroke = sizePx * 0.085f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181B22")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.48f, bgPaint)

        // Full gray ring around the circle
        val inset = ringStroke / 2f + sizePx * 0.02f
        val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7582")
            style = Paint.Style.STROKE
            strokeWidth = ringStroke
        }
        canvas.drawArc(oval, 0f, 360f, false, ringPaint)

        // Centered generic headphones icon tinted neutral gray
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_hyperos_nav_stats)?.mutate()
        if (drawable != null) {
            DrawableCompat.setTint(drawable, Color.parseColor("#A0A7B4"))
            val iconPad = (sizePx * 0.27f).toInt()
            drawable.setBounds(iconPad, iconPad, sizePx - iconPad, sizePx - iconPad)
            drawable.draw(canvas)
        }
        return out
    }

    fun createDisconnectedCrossBadgeBitmap(
        sizePx: Int = 128
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = sizePx * 0.085f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E222B")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.44f, fillPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A8291")
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawCircle(cx, cy, sizePx * 0.44f - stroke / 2f, ringPaint)

        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B0B7C4")
            style = Paint.Style.STROKE
            strokeWidth = stroke * 1.05f
            strokeCap = Paint.Cap.ROUND
        }
        val d = sizePx * 0.165f
        canvas.drawLine(cx - d, cy - d, cx + d, cy + d, crossPaint)
        canvas.drawLine(cx + d, cy - d, cx - d, cy + d, crossPaint)
        return out
    }

    fun createHyperOsBatteryBitmap(
        batteryPercent: Int,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        widthPx: Int = 160,
        heightPx: Int = 100
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val fillColor = batteryColor(batteryPercent, colorTheme)
        val padY = heightPx * 0.14f
        val padLeft = widthPx * 0.04f
        val nubWidth = widthPx * 0.07f
        val nubHeight = heightPx * 0.30f
        val bodyRight = widthPx - nubWidth - widthPx * 0.04f
        val bodyRect = RectF(padLeft, padY, bodyRight, heightPx - padY)
        val cornerRadius = bodyRect.height() * 0.34f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (colorTheme == BatteryColorTheme.HYPER_OS) {
                Color.parseColor("#6E7482")
            } else {
                Color.parseColor("#474E5C")
            }
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bodyRect, cornerRadius, cornerRadius, trackPaint)

        val nubRect = RectF(
            bodyRight - 2f,
            (heightPx - nubHeight) / 2f,
            bodyRight + nubWidth,
            (heightPx + nubHeight) / 2f
        )
        val nubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clamped >= 98) fillColor else Color.parseColor("#586070")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(nubRect, nubWidth * 0.45f, nubWidth * 0.45f, nubPaint)

        val clipPath = Path().apply {
            addRoundRect(bodyRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val fillFraction = if (batteryPercent < 0) 0.5f else (clamped / 100f)
        val fillRight = bodyRect.left + bodyRect.width() * fillFraction
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(bodyRect.left, bodyRect.top, fillRight, bodyRect.bottom, fillPaint)
        canvas.restore()

        val label = if (batteryPercent < 0) "—" else "$clamped"
        val useDarkDigits = if (colorTheme == BatteryColorTheme.HYPER_OS && clamped > 20) {
            true
        } else {
            isColorBright(fillColor) && clamped >= 45
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (useDarkDigits) Color.parseColor("#0B0D12") else Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = bodyRect.height() * 0.64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(2f, 0f, 1f, Color.parseColor("#33000000"))
        }
        val textY = bodyRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, bodyRect.centerX(), textY, textPaint)

        return bmp
    }

    fun createOneUiBatteryBitmap(
        batteryPercent: Int,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        widthPx: Int = 160,
        heightPx: Int = 100
    ): Bitmap {
        val clamped = batteryPercent.coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val fillColor = batteryColor(batteryPercent, colorTheme)
        val padY = heightPx * 0.16f
        val padLeft = widthPx * 0.05f
        val nubWidth = widthPx * 0.055f
        val nubHeight = heightPx * 0.28f
        val bodyRight = widthPx - nubWidth - widthPx * 0.06f
        val bodyRect = RectF(padLeft, padY, bodyRight, heightPx - padY)
        val radius = bodyRect.height() / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A3A3C")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bodyRect, radius, radius, trackPaint)

        val clipPath = Path().apply {
            addRoundRect(bodyRect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val fraction = if (batteryPercent < 0) 0.5f else (clamped / 100f)
        val fillRight = bodyRect.left + bodyRect.width() * fraction
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(bodyRect.left, bodyRect.top, fillRight, bodyRect.bottom, fillPaint)
        canvas.restore()

        val nubRect = RectF(
            bodyRight - 2f,
            (heightPx - nubHeight) / 2f,
            bodyRight + nubWidth,
            (heightPx + nubHeight) / 2f
        )
        val nubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clamped >= 98) fillColor else Color.parseColor("#3A3A3C")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(nubRect, nubWidth * 0.4f, nubWidth * 0.4f, nubPaint)

        val label = if (batteryPercent < 0) "—" else "$clamped"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (fraction > 0.55f && isColorBright(fillColor)) Color.parseColor("#0B0D12") else Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = bodyRect.height() * 0.62f
            typeface = Typeface.create("samsung-one-ui", Typeface.BOLD)
            setShadowLayer(2f, 0f, 1f, Color.parseColor("#33000000"))
        }
        val textY = bodyRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, bodyRect.centerX(), textY, textPaint)

        return bmp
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

    /**
     * Renders the 3 Xiaomi HyperOS-style Noise Control circular icons (person silhouette + halo):
     * - Selected: outer colored ring + gap + inner filled accent circle
     * - ANC: solid white arc around head
     * - Transparency: 11 white dots in an arc around head
     * - Off: muted semi-transparent arc around head
     */
    fun createAncButtonBitmap(
        mode: AncMode,
        isSelected: Boolean,
        activeAccentColor: Int = Color.parseColor("#009CDE"),
        sizePx: Int = 128
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = sizePx.toFloat()
        val cx = s / 2f
        val cy = s / 2f

        if (isSelected) {
            // Outer accent ring (matching active blue ring style)
            val outerStroke = s * 0.062f
            val outerRadius = s * 0.45f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = activeAccentColor
                style = Paint.Style.STROKE
                strokeWidth = outerStroke
            }
            canvas.drawCircle(cx, cy, outerRadius, ringPaint)

            // Inner filled accent circle with clean dark separation gap
            val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = activeAccentColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, s * 0.365f, innerFill)
        } else {
            // Unselected dark gray circle
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4A4D55")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, s * 0.435f, bgPaint)
        }

        val fgColor = if (isSelected && isColorBright(activeAccentColor)) {
            Color.parseColor("#0B0D12")
        } else {
            Color.WHITE
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            style = Paint.Style.FILL
        }

        // Person head circle (slightly above center)
        val headCy = cy - s * 0.045f
        val headRadius = s * 0.095f
        canvas.drawCircle(cx, headCy, headRadius, fillPaint)

        // Person rounded shoulders capsule
        val shoulderTop = cy + s * 0.105f
        val shoulderBottom = cy + s * 0.235f
        val shoulderHalfW = s * 0.165f
        val shoulderRect = RectF(cx - shoulderHalfW, shoulderTop, cx + shoulderHalfW, shoulderBottom)
        val shoulderCorner = (shoulderBottom - shoulderTop) / 2f
        canvas.drawRoundRect(shoulderRect, shoulderCorner, shoulderCorner, fillPaint)

        // Halo around the head (224-degree arch from 158 deg clockwise over top to 22 deg)
        val haloRadius = s * 0.162f
        val haloRect = RectF(cx - haloRadius, headCy - haloRadius, cx + haloRadius, headCy + haloRadius)

        when (mode) {
            AncMode.ANC -> {
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgColor
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.036f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawArc(haloRect, 158f, 224f, false, arcPaint)
            }
            AncMode.TRANSPARENCY -> {
                val dotCount = 11
                val dotRadius = s * 0.019f
                val startDeg = 158.0
                val sweepDeg = 224.0
                for (i in 0 until dotCount) {
                    val angleRad = Math.toRadians(startDeg + sweepDeg * i / (dotCount - 1))
                    val dx = cx + (haloRadius * Math.cos(angleRad)).toFloat()
                    val dy = headCy + (haloRadius * Math.sin(angleRad)).toFloat()
                    canvas.drawCircle(dx, dy, dotRadius, fillPaint)
                }
            }
            AncMode.OFF -> {
                val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgColor
                    alpha = 115
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.036f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawArc(haloRect, 158f, 224f, false, mutedPaint)
            }
        }

        return bmp
    }

    /**
     * Renders a dynamic smallIcon Bitmap for Android 16 Live Updates, Samsung Now Bar, and ColorOS Live Alerts.
     * Uses real theme colors (preserved on ColorOS/OxygenOS) on a fully transparent canvas with crisp outlines
     * and hollow negative space so strict monochrome status bars (Pixel/One UI) also render sharp silhouettes.
     */
    /**
     * Minimal, high-contrast circular thumb for Android 16+ ProgressStyle tracker icon:
     * clean white-core glowing dot (or bold white lightning bolt when charging), avoiding tiny muddy photos.
     */
    fun createProgressTrackerBitmap(
        isCharging: Boolean,
        barColor: Int,
        sizePx: Int = 64
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val outerR = sizePx * 0.42f

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = barColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, outerR, outerPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.055f
        }
        canvas.drawCircle(cx, cy, outerR - rimPaint.strokeWidth / 2f, rimPaint)

        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        if (isCharging) {
            val bolt = Path().apply {
                moveTo(cx + sizePx * 0.04f, cy - sizePx * 0.24f)
                lineTo(cx - sizePx * 0.14f, cy + sizePx * 0.02f)
                lineTo(cx - sizePx * 0.01f, cy + sizePx * 0.02f)
                lineTo(cx - sizePx * 0.05f, cy + sizePx * 0.24f)
                lineTo(cx + sizePx * 0.14f, cy - sizePx * 0.02f)
                lineTo(cx + sizePx * 0.01f, cy - sizePx * 0.02f)
                close()
            }
            canvas.drawPath(bolt, corePaint)
        } else {
            canvas.drawCircle(cx, cy, sizePx * 0.19f, corePaint)
        }
        return bmp
    }

    fun createLiveUpdateSmallIconBitmap(
        context: Context,
        model: HeadphoneModel,
        mode: BatteryDisplayMode,
        batteryPercent: Int,
        isConnected: Boolean,
        colorTheme: BatteryColorTheme = BatteryColorTheme.DYNAMIC,
        sizePx: Int = 128,
        leftBattery: Int = -1,
        rightBattery: Int = -1,
        isTwsSplit: Boolean = false,
        monochromeForM3e: Boolean = false
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        if (!isConnected) {
            val stroke = sizePx * 0.085f
            val r = sizePx * 0.42f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8A92A0")
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
            canvas.drawCircle(cx, cy, r, ringPaint)
            val rawModel = if (!monochromeForM3e) decodeDrawableBitmap(context, model.imageRes, sizePx) else null
            if (rawModel != null) {
                val photoInset = stroke + sizePx * 0.08f
                val photoRect = RectF(photoInset, photoInset, sizePx - photoInset, sizePx - photoInset)
                val clipPath = Path().apply { addOval(photoRect, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(clipPath)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 165 }
                canvas.drawBitmap(rawModel, null, photoRect, bmpPaint)
                canvas.restore()
                rawModel.recycle()
            } else {
                val statusGlyphRes = if (model.isTws) R.drawable.ic_tws_earbuds else R.drawable.ic_accentum_plus
                val iconDrawable = ContextCompat.getDrawable(context, statusGlyphRes)?.mutate()
                if (iconDrawable != null) {
                    val inset = (sizePx * 0.24f).toInt()
                    iconDrawable.setTint(Color.parseColor("#DCE2EC"))
                    iconDrawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                    iconDrawable.draw(canvas)
                }
            }
            return bmp
        }

        val clamped = batteryPercent.coerceIn(0, 100)
        val accent = if (monochromeForM3e) Color.WHITE else batteryColor(batteryPercent, colorTheme)
        val trackColor = if (monochromeForM3e) Color.argb(66, 255, 255, 255) else Color.argb(72, 255, 255, 255)

        when (mode) {
            BatteryDisplayMode.HYPER_OS_BATTERY -> {
                val padX = sizePx * 0.06f
                val bodyH = sizePx * 0.54f
                val nubW = sizePx * 0.08f
                val nubH = bodyH * 0.42f
                val stroke = sizePx * 0.07f
                val bodyRight = sizePx - padX - nubW - sizePx * 0.03f
                val bodyRect = RectF(padX, cy - bodyH / 2f, bodyRight, cy + bodyH / 2f)
                val corner = bodyH * 0.24f

                val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                canvas.drawRoundRect(bodyRect, corner, corner, outlinePaint)

                val nubRect = RectF(bodyRight + sizePx * 0.02f, cy - nubH / 2f, sizePx - padX, cy + nubH / 2f)
                val nubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(nubRect, nubW * 0.4f, nubW * 0.4f, nubPaint)

                val innerInset = stroke * 1.15f
                val innerRect = RectF(
                    bodyRect.left + innerInset,
                    bodyRect.top + innerInset,
                    bodyRect.right - innerInset,
                    bodyRect.bottom - innerInset
                )
                val fillFrac = if (batteryPercent < 0) 0.5f else (clamped / 100f)
                val fillW = (innerRect.width() * fillFrac).coerceAtLeast(innerRect.height() * 0.25f)
                val fillRect = RectF(innerRect.left, innerRect.top, (innerRect.left + fillW).coerceAtMost(innerRect.right), innerRect.bottom)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(fillRect, corner * 0.45f, corner * 0.45f, fillPaint)
            }

            BatteryDisplayMode.ONE_UI_BATTERY -> {
                val padX = sizePx * 0.06f
                val bodyH = sizePx * 0.50f
                val stroke = sizePx * 0.07f
                val bodyRect = RectF(padX, cy - bodyH / 2f, sizePx - padX, cy + bodyH / 2f)
                val radius = bodyH / 2f

                val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                canvas.drawRoundRect(bodyRect, radius, radius, outlinePaint)

                val innerInset = stroke * 1.2f
                val innerRect = RectF(
                    bodyRect.left + innerInset,
                    bodyRect.top + innerInset,
                    bodyRect.right - innerInset,
                    bodyRect.bottom - innerInset
                )
                val fillFrac = if (batteryPercent < 0) 0.5f else (clamped / 100f)
                val fillW = (innerRect.width() * fillFrac).coerceAtLeast(innerRect.height())
                val fillRect = RectF(innerRect.left, innerRect.top, (innerRect.left + fillW).coerceAtMost(innerRect.right), innerRect.bottom)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(fillRect, innerRect.height() / 2f, innerRect.height() / 2f, fillPaint)
            }

            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT -> {
                val stroke = sizePx * 0.085f
                val inset = stroke / 2f + sizePx * 0.025f
                val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)

                // Colored model icon for Now Bar & Live Alerts; monochrome white glyph for M3E Live Updates
                val rawModel = if (!monochromeForM3e) decodeDrawableBitmap(context, model.imageRes, sizePx) else null
                if (rawModel != null) {
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#0B0D12")
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(cx, cy, sizePx * 0.46f, bgPaint)
                    val photoInset = stroke + sizePx * 0.06f
                    val photoRect = RectF(photoInset, photoInset, sizePx - photoInset, sizePx - photoInset)
                    val clipPath = Path().apply { addOval(photoRect, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(clipPath)
                    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(rawModel, null, photoRect, bmpPaint)
                    canvas.restore()
                    rawModel.recycle()
                } else {
                    val statusGlyphRes = if (model.isTws) R.drawable.ic_tws_earbuds else R.drawable.ic_accentum_plus
                    val drawable = ContextCompat.getDrawable(context, statusGlyphRes)?.mutate()
                    if (drawable != null) {
                        DrawableCompat.setTint(drawable, Color.WHITE)
                        val iconPad = (sizePx * 0.205f).toInt()
                        drawable.setBounds(iconPad, iconPad, sizePx - iconPad, sizePx - iconPad)
                        drawable.draw(canvas)
                    }
                }

                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = trackColor
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                canvas.drawArc(oval, 0f, 360f, false, trackPaint)

                val useDualArc = isTwsSplit && leftBattery in 0..100 && rightBattery in 0..100
                if (useDualArc) {
                    val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (monochromeForM3e) Color.WHITE else batteryColor(leftBattery, colorTheme)
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (monochromeForM3e) Color.WHITE else batteryColor(rightBattery, colorTheme)
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    // Left semicircle (bottom-left up to top-left): start 106 deg, max sweep 148 deg
                    canvas.drawArc(oval, 106f, (leftBattery.coerceIn(0, 100) / 100f) * 148f, false, leftPaint)
                    // Right semicircle (bottom-right up to top-right): start 74 deg, max sweep -148 deg
                    canvas.drawArc(oval, 74f, -(rightBattery.coerceIn(0, 100) / 100f) * 148f, false, rightPaint)
                } else {
                    val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accent
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    val sweep = if (batteryPercent < 0) 270f else (clamped / 100f) * 360f
                    canvas.drawArc(oval, -90f, sweep, false, progPaint)
                }
            }

            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> {
                val stroke = sizePx * 0.145f
                val inset = stroke / 2f + sizePx * 0.06f
                val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)

                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = trackColor
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                canvas.drawArc(oval, 0f, 360f, false, trackPaint)

                val useDualArc = isTwsSplit && leftBattery in 0..100 && rightBattery in 0..100
                if (useDualArc) {
                    val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (monochromeForM3e) Color.WHITE else batteryColor(leftBattery, colorTheme)
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (monochromeForM3e) Color.WHITE else batteryColor(rightBattery, colorTheme)
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawArc(oval, 106f, (leftBattery.coerceIn(0, 100) / 100f) * 148f, false, leftPaint)
                    canvas.drawArc(oval, 74f, -(rightBattery.coerceIn(0, 100) / 100f) * 148f, false, rightPaint)
                } else {
                    val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accent
                        style = Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = Paint.Cap.ROUND
                    }
                    val sweep = if (batteryPercent < 0) 270f else (clamped / 100f) * 360f
                    canvas.drawArc(oval, -90f, sweep, false, progPaint)
                }
            }

            BatteryDisplayMode.INSIDE_RING_ONLY -> {
                val stroke = sizePx * 0.105f
                val inset = stroke / 2f + sizePx * 0.04f
                val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)

                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = trackColor
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                canvas.drawArc(oval, 0f, 360f, false, trackPaint)

                val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    strokeCap = Paint.Cap.ROUND
                }
                val sweep = if (batteryPercent < 0) 270f else (clamped / 100f) * 360f
                canvas.drawArc(oval, -90f, sweep, false, progPaint)

                val label = if (batteryPercent < 0) "—" else "$clamped"
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = if (label.length >= 3) sizePx * 0.28f else sizePx * 0.36f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(label, cx, textY, textPaint)
            }
        }

        return bmp
    }
}
