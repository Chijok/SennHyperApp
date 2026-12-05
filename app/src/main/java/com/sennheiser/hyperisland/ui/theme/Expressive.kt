package com.sennheiser.hyperisland.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalMotionDurationScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where a clickable card sits inside its visual group. Ported 1:1 from the reference app:
 * the resting corner radii of a card depend on whether it is alone, fully rounded on its own,
 * or the top / middle / bottom row of a stacked group.
 */
enum class SettingsCardPosition {
    Single,
    GroupedSingle,
    Top,
    Middle,
    Bottom,
}

internal fun settingsCardRestingRadius(position: SettingsCardPosition, top: Boolean): Dp = when {
    position == SettingsCardPosition.Single -> 16.dp
    position in setOf(SettingsCardPosition.GroupedSingle, SettingsCardPosition.Top) && top -> 24.dp
    position in setOf(SettingsCardPosition.GroupedSingle, SettingsCardPosition.Bottom) && !top -> 24.dp
    else -> 6.dp
}

/** The shape a card rests at, for something that has to be drawn around one. */
internal fun settingsCardRestingShape(position: SettingsCardPosition): RoundedCornerShape =
    RoundedCornerShape(
        topStart = settingsCardRestingRadius(position, top = true),
        topEnd = settingsCardRestingRadius(position, top = true),
        bottomStart = settingsCardRestingRadius(position, top = false),
        bottomEnd = settingsCardRestingRadius(position, top = false),
    )

/**
 * Expressive press shape: while held, the card swells to 28dp corners, then settles back to its
 * resting radius with a non-bouncy medium spring. Hoist [interactionSource] into the caller's
 * `clickable` so the press state is observed.
 */
@Composable
fun expressiveClickableCardShape(
    interactionSource: MutableInteractionSource,
    position: SettingsCardPosition = SettingsCardPosition.Single,
): RoundedCornerShape {
    // Accessibility: when the system disables animations (scale factor 0), stay at the resting
    // shape instead of morphing on press.
    if (LocalMotionDurationScale.current.scaleFactor == 0f) {
        return settingsCardRestingShape(position)
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val topRadius by animateDpAsState(
        targetValue = if (pressed) 28.dp else settingsCardRestingRadius(position, top = true),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "clickable-card-top-corner",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (pressed) 28.dp else settingsCardRestingRadius(position, top = false),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "clickable-card-bottom-corner",
    )
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )
}
