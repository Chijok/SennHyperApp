// Floating bottom navigation pill + top action pill + go-to-top (references/06).
package com.sennheiser.hyperisland.oneui9

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class OneUiNavItem(val label: String, val icon: Painter, val selectedIcon: Painter = icon)

/**
 * Floating bottom navigation capsule.
 * Place at Alignment.BottomCenter with Modifier.navigationBarsPadding().padding(bottom = OneUiDimens.BottomNavOffset).
 * Spec [DECODED/MEASURED]: h 56, padding 4 (2 with 5 items), item 56–96 (typical 75, icon-only 58), max 430,
 * selected capsule = item width × 48 (4dp vertical inset), label 10sp bold when selected.
 */
@Composable
fun OneUiFloatingBottomBar(
    items: List<OneUiNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pagePosition: Float = selectedIndex.toFloat(),
    onScrubPosition: ((Float) -> Unit)? = null,
    onTabCrossHaptic: (() -> Unit)? = null,
    iconOnly: Boolean = false,
    itemWidth: Dp = if (iconOnly) OneUiDimens.BottomNavItemIconOnly else OneUiDimens.BottomNavItemTypical,
) {
    val c = OneUi.colors
    val pad = if (items.size >= 5) 2.dp else OneUiDimens.BottomNavPadding
    val count = items.size.coerceAtLeast(1)
    val clampedPos = pagePosition.coerceIn(0f, (count - 1).toFloat())

    var dragPos by remember { mutableStateOf<Float?>(null) }
    var isDraggingActive by remember { mutableStateOf(false) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedIndex.coerceIn(0, count - 1)) }

    val latestPos by rememberUpdatedState(clampedPos)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnScrub by rememberUpdatedState(onScrubPosition)
    val latestOnHaptic by rememberUpdatedState(onTabCrossHaptic)

    val effectivePos = (dragPos ?: clampedPos).coerceIn(0f, (count - 1).toFloat())
    val pillScale by animateFloatAsState(
        targetValue = if (isDraggingActive) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "oneUiPillDragScale"
    )

    BoxWithConstraints(
        modifier
            .fillMaxWidth(0.76f)
            .widthIn(min = 268.dp, max = 292.dp)
            .height(58.dp)
            .oneUiGlass(CircleShape)
            .padding(horizontal = pad, vertical = OneUiDimens.SelectedInset),
    ) {
        val slotW = maxWidth / count
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            val slotPx = (size.width.toFloat() / count).coerceAtLeast(1f)
                            val activeCenterPx = (latestPos + 0.5f) * slotPx
                            if (abs(startOffset.x - activeCenterPx) <= slotPx * 0.65f) {
                                isDraggingActive = true
                                dragPos = latestPos
                                lastHapticSlot = latestPos.roundToInt().coerceIn(0, count - 1)
                                latestOnHaptic?.invoke()
                            } else {
                                isDraggingActive = false
                            }
                        },
                        onDragEnd = {
                            if (isDraggingActive) {
                                val finalSlot = (dragPos ?: latestPos).roundToInt().coerceIn(0, count - 1)
                                isDraggingActive = false
                                dragPos = null
                                latestOnSelect(finalSlot)
                            }
                        },
                        onDragCancel = {
                            if (isDraggingActive) {
                                val finalSlot = (dragPos ?: latestPos).roundToInt().coerceIn(0, count - 1)
                                isDraggingActive = false
                                dragPos = null
                                latestOnSelect(finalSlot)
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!isDraggingActive) return@detectHorizontalDragGestures
                            change.consume()
                            val slotPx = (size.width.toFloat() / count).coerceAtLeast(1f)
                            val nextPos = ((dragPos ?: latestPos) + dragAmount / slotPx)
                                .coerceIn(0f, (count - 1).toFloat())
                            dragPos = nextPos
                            latestOnScrub?.invoke(nextPos)
                            val hoveredSlot = nextPos.roundToInt().coerceIn(0, count - 1)
                            if (hoveredSlot != lastHapticSlot) {
                                lastHapticSlot = hoveredSlot
                                latestOnHaptic?.invoke()
                            }
                        }
                    )
                }
        ) {
            // Smooth 1:1 sliding active capsule synced to pager swipe or active-pill drag
            Box(
                Modifier
                    .offset(x = slotW * effectivePos)
                    .width(slotW)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .background(c.selectedCapsule, CircleShape)
            )

            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { i, item ->
                    val activeWeight = (1f - kotlin.math.abs(effectivePos - i)).coerceIn(0f, 1f)
                val selected = activeWeight > 0.5f
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (selected) item.selectedIcon else item.icon,
                            contentDescription = if (iconOnly) item.label else null,
                            tint = c.onSurface.copy(alpha = 0.68f + 0.32f * activeWeight),
                            modifier = Modifier.size(22.dp)
                        )
                        if (!iconOnly) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = OneUi.type.navLabel.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = c.onSurface.copy(alpha = 0.68f + 0.32f * activeWeight),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

data class OneUiAction(val icon: Painter, val label: String, val onClick: () -> Unit)

/**
 * Top action pill (collapsed toolbar). Place at TopEnd with
 * Modifier.statusBarsPadding().padding(top = OneUiDimens.TopPillTopOffset, end = OneUiDimens.TopPillEndMargin).
 * Width = 8 + 40 × actions (1 → 48 circle, 2 → 88, 3 → 128).
 */
@Composable
fun OneUiTopActionPill(actions: List<OneUiAction>, modifier: Modifier = Modifier) {
    Row(
        modifier.height(OneUiDimens.TopPillHeight).oneUiGlass(CircleShape).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { a ->
            Box(
                Modifier.size(OneUiDimens.ActionSlot).recoilClickable(RecoilKind.Button, CircleShape, onClick = a.onClick),
                contentAlignment = Alignment.Center,
            ) { Icon(a.icon, a.label, tint = OneUi.colors.onSurface, modifier = Modifier.size(OneUiDimens.IconSize)) }
        }
    }
}

/** Go-to-top: 40dp glass circle, fades/scales in (200ms) once [visible]. Place 8dp above the bottom bar. */
@Composable
fun OneUiGoToTop(visible: Boolean, icon: Painter, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AnimatedVisibility(
        visible, modifier,
        enter = fadeIn(tween(OneUiDuration.GoToTop, easing = OneUiEasing.Default)) + scaleIn(tween(OneUiDuration.GoToTop, easing = OneUiEasing.Default), 0.8f),
        exit = fadeOut(tween(OneUiDuration.Short)) + scaleOut(tween(OneUiDuration.Short), 0.8f),
    ) {
        Box(
            Modifier.size(OneUiDimens.GoToTop).oneUiGlass(CircleShape).recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, "Scroll to top", tint = OneUi.colors.onSurface, modifier = Modifier.size(20.dp)) }
    }
}
