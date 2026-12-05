package com.sennheiser.hyperisland.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp

/**
 * Material 3 Expressive press feedback: a bouncy spring scale together with an animated corner
 * radius, so a card or button visibly morphs its shape while it is held. Hoist
 * [interactionSource] into the caller's `clickable` so the press state is observed.
 */
class ExpressivePress internal constructor(
    val interactionSource: MutableInteractionSource,
    val scale: State<Float>,
    val corner: State<Dp>,
)

@Composable
fun rememberExpressivePress(
    restCorner: Dp,
    pressedCorner: Dp = restCorner,
    pressedScale: Float = 0.95f,
): ExpressivePress {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "expressivePressScale",
    )
    val corner = animateDpAsState(
        targetValue = if (pressed) pressedCorner else restCorner,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expressivePressCorner",
    )
    return ExpressivePress(interactionSource, scale, corner)
}
