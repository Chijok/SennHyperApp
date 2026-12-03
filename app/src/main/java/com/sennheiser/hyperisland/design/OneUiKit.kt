package com.sennheiser.hyperisland.design

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import dev.oneuiproject.oneui.design.R as OuiR

object OneUiKit {
    @DrawableRes val glassCard: Int = OuiR.drawable.oui_grid_menu_glass
    @DrawableRes val glassDialog: Int = OuiR.drawable.oui_dialog_glass
    @DrawableRes val popupSurface: Int = OuiR.drawable.oui_popup_surface
    @DrawableRes val toggleTrack: Int = OuiR.drawable.oui_toggle_track
    @DrawableRes val toggleThumb: Int = OuiR.drawable.oui_toggle_thumb
    @DrawableRes val outlineButton: Int = OuiR.drawable.oui_btn_outline_background
    @DrawableRes val tickMark: Int = OuiR.drawable.oui_seekbar_tick_mark
    @DrawableRes val divider: Int = OuiR.drawable.oui_divider_vertical

    @DrawableRes val iconHeadphones: Int = OuiR.drawable.headphones
    @DrawableRes val iconBrush: Int = OuiR.drawable.brush
    @DrawableRes val iconSettings: Int = OuiR.drawable.settings
    @DrawableRes val iconBluetooth: Int = OuiR.drawable.bluetooth
    @DrawableRes val iconBattery: Int = OuiR.drawable.battery
    @DrawableRes val iconBuds: Int = OuiR.drawable.buds
    @DrawableRes val iconEqualizer: Int = OuiR.drawable.equalizer
    @DrawableRes val iconNotification: Int = OuiR.drawable.notification_sound
    @DrawableRes val iconNowBar: Int = OuiR.drawable.notice
    @DrawableRes val iconCheck: Int = OuiR.drawable.checkbox_checked
}

@Composable
fun KitDrawable(
    @DrawableRes resId: Int,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                setImageResource(resId)
            }
        },
        update = { iv ->
            iv.setImageResource(resId)
            iv.colorFilter = tint?.let { PorterDuffColorFilter(it.toArgb(), PorterDuff.Mode.SRC_IN) }
        }
    )
}
