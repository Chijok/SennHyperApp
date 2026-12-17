package com.sennheiser.hyperisland.oneui9

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val OneUiGlassBlur: Dp = 24.dp

/**
 * Glass fill without a live blur dependency. Matches One UI's non-blur fallback:
 * 92% surface fill, hairline rim and a soft shadow in light mode.
 */
@Composable
fun Modifier.oneUiGlass(shape: Shape, elevation: Dp = OneUiDimens.ElevationMd): Modifier {
    val c = OneUi.colors
    return this
        .shadow(
            elevation = if (c.isDark) 0.dp else elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.06f),
            spotColor = Color.Black.copy(alpha = 0.10f),
        )
        .clip(shape)
        .background(c.surface.copy(alpha = 0.92f))
        .border(
            width = 1.dp,
            shape = shape,
            brush = if (c.isDark) Brush.verticalGradient(listOf(c.glassRim, Color.Transparent))
            else Brush.linearGradient(listOf(c.glassRim, c.glassRim)),
        )
}

@Composable
fun Modifier.oneUiGlassFallback(shape: Shape, elevation: Dp = OneUiDimens.ElevationMd): Modifier =
    oneUiGlass(shape, elevation)

@Composable
fun OneUiBottomEdgeVeil(modifier: Modifier = Modifier, height: Dp = OneUiDimens.EdgeVeilBottom) {
    val bg = OneUi.colors.background
    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 0f),
                    0.6f to bg.copy(alpha = 0.55f),
                    1f to bg.copy(alpha = 0.92f),
                )
            )
    )
}

@Composable
fun OneUiTopEdgeVeil(modifier: Modifier = Modifier) {
    val bg = OneUi.colors.background
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 0.9f),
                    0.5f to bg.copy(alpha = 0.6f),
                    1f to bg.copy(alpha = 0f),
                )
            )
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth()
                .height(OneUiDimens.EdgeVeilTopExtra)
        )
    }
}
