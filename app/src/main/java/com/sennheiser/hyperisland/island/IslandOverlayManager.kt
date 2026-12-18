package com.sennheiser.hyperisland.island

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.sennheiser.hyperisland.design.DesignSystem
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.prefs.AppPreferences
import com.sennheiser.hyperisland.R

class IslandOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = AppPreferences(context)

    private var rootView: View? = null
    private var dismissRunnable: Runnable? = null

    fun show(state: HeadphoneState) {
        if (!Settings.canDrawOverlays(context)) return

        mainHandler.post {
            removeExistingView()

            val container = buildIslandPillView(state)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(10)
            }

            try {
                windowManager.addView(container, params)
                rootView = container
                animateIn(container)

                val durationMs = prefs.islandAutoHideSeconds * 1000L
                val runnable = Runnable { dismiss() }
                dismissRunnable = runnable
                mainHandler.postDelayed(runnable, durationMs)
            } catch (_: Throwable) {
                rootView = null
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissRunnable?.let { mainHandler.removeCallbacks(it) }
            dismissRunnable = null
            val view = rootView ?: return@post
            animateOut(view) {
                removeExistingView()
            }
        }
    }

    private fun removeExistingView() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        rootView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Throwable) {
            }
        }
        rootView = null
    }

    private fun buildIslandPillView(state: HeadphoneState): View {
        val displayMode = prefs.batteryDisplayMode
        val colorTheme = prefs.batteryColorTheme
        val batteryLabel = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else ""
        val tokens = DesignSystem.forTheme(prefs.appUiTheme, context, SystemUiDetector.detect())

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            minimumWidth = dp(296)
            elevation = dp(12).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(tokens.islandCornerDp).toFloat()
                setColor(tokens.islandBackground)
                setStroke(dp(1), tokens.islandStroke)
            }
            setOnClickListener { dismiss() }
        }

        val leftBmp = if (!state.isConnected) {
            HeadphoneIconRenderer.createDisconnectedHeadphoneBadgeBitmap(context, sizePx = 144)
        } else {
            HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                context = context,
                model = state.model,
                batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) state.batteryLevel else null,
                colorTheme = colorTheme,
                sizePx = 144
            )
        }
        val headphoneIcon = ImageView(context).apply {
            setImageBitmap(leftBmp)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                marginEnd = dp(12)
            }
        }
        pill.addView(headphoneIcon)

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val titleView = TextView(context).apply {
            text = if (!state.isConnected) {
                context.getString(R.string.status_disconnected)
            } else if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING && batteryLabel.isNotEmpty()) {
                "${state.deviceName} · $batteryLabel"
            } else {
                state.deviceName
            }
            setTextColor(tokens.onSurface)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create(tokens.fontFamily, Typeface.BOLD)
            maxLines = 1
        }

        val subtitleView = TextView(context).apply {
            text = if (!state.isConnected) {
                context.getString(R.string.status_headphones_disconnected)
            } else if (state.batteryLevel in 0..100) {
                listOfNotNull(
                    state.ancDisplayShortLabel.takeIf { state.model.supportsAnc },
                    state.effectiveCodecLabel.takeIf { it.isNotBlank() },
                    context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft)
                ).joinToString(" · ")
            } else {
                context.getString(R.string.status_connected)
            }
            setTextColor(tokens.onSurfaceVariant)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
        }

        textColumn.addView(titleView)
        textColumn.addView(subtitleView)
        pill.addView(textColumn)

        val rightBmp = if (!state.isConnected) {
            HeadphoneIconRenderer.createDisconnectedCrossBadgeBitmap(sizePx = 128)
        } else {
            when (displayMode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(state.batteryLevel, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(state.batteryLevel, colorTheme)
                BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                    HeadphoneIconRenderer.createPercentTextBitmap(state.batteryLevel, colorTheme, 128)
                BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(state.batteryLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(state.batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            }
        }

        val isWideBattery = state.isConnected && (
            displayMode == BatteryDisplayMode.HYPER_OS_BATTERY ||
                displayMode == BatteryDisplayMode.ONE_UI_BATTERY
            )
        val rightWidth = if (isWideBattery) dp(52) else dp(44)
        val rightHeight = if (isWideBattery) dp(32) else dp(44)
        val rightView = ImageView(context).apply {
            setImageBitmap(rightBmp)
            layoutParams = LinearLayout.LayoutParams(rightWidth, rightHeight).apply {
                marginStart = dp(12)
            }
        }
        pill.addView(rightView)

        return pill
    }

    private fun animateIn(view: View) {
        view.scaleX = 0.55f
        view.scaleY = 0.55f
        view.alpha = 0f
        view.translationY = -dp(16).toFloat()

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, 0.55f, 1f),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.55f, 1f),
                ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, -dp(16).toFloat(), 0f)
            )
            duration = 380L
            interpolator = OvershootInterpolator(1.1f)
            start()
        }
    }

    private fun animateOut(view: View, onEnd: () -> Unit) {
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 0.65f),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 0.65f),
                ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 0f, -dp(14).toFloat())
            )
            duration = 240L
            interpolator = DecelerateInterpolator()
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    onEnd()
                }
            })
            start()
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}
