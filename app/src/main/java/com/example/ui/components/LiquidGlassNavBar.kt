package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

data class LiquidNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating iOS Liquid Glass bottom tab bar supporting continuous touch-and-drag
 * scrubbing across tabs without lifting the finger, spring physics, velocity stretch,
 * specular glass rim highlights, and subtle haptic feedback on tab boundary cross.
 */
@Composable
fun LiquidGlassNavBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    isDarkGlass: Boolean,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isScrubbing by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }
    var lastEmittedIndex by remember(selectedIndex) { mutableIntStateOf(selectedIndex) }

    val targetFraction = if (isScrubbing) {
        dragFraction
    } else {
        selectedIndex.toFloat()
    }

    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isScrubbing) {
            spring(dampingRatio = 0.85f, stiffness = 900f)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "liquid_fraction"
    )

    val lensScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "liquid_scale"
    )

    val stretchTarget = if (isScrubbing) dragVelocityStretch else 0f
    val animatedStretch by animateFloatAsState(
        targetValue = stretchTarget,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "liquid_stretch"
    )

    val dockElevation by animateDpAsState(
        targetValue = if (isScrubbing) 18.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dock_elevation"
    )

    val surfaceColorScheme = MaterialTheme.colorScheme
    val dockTopColor = if (isDarkGlass) Color(0x400A1B33) else surfaceColorScheme.surface.copy(alpha = 0.78f)
    val dockBottomColor = if (isDarkGlass) Color(0x28061224) else surfaceColorScheme.surfaceContainer.copy(alpha = 0.68f)
    val rimTopColor = if (isDarkGlass) Color(0x6EFFFFFF) else Color.White.copy(alpha = 0.78f)
    val rimBottomColor = if (isDarkGlass) Color(0x1EFFFFFF) else surfaceColorScheme.outlineVariant.copy(alpha = 0.45f)

    val lensTopColor = if (isDarkGlass) Color(0x4AFFFFFF) else Color.White.copy(alpha = 0.90f)
    val lensBottomColor = if (isDarkGlass) Color(0x227DD3FC) else surfaceColorScheme.primary.copy(alpha = 0.14f)
    val lensBorderTop = if (isDarkGlass) Color(0x99FFFFFF) else Color.White.copy(alpha = 0.95f)
    val lensBorderBottom = if (isDarkGlass) Color(0x2A38BDF8) else surfaceColorScheme.primary.copy(alpha = 0.25f)

    val activeTint = if (isDarkGlass) Color.White else surfaceColorScheme.primary
    val inactiveTint = if (isDarkGlass) Color.White.copy(alpha = 0.66f) else surfaceColorScheme.onSurfaceVariant.copy(alpha = 0.78f)

    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(64.dp)
                .shadow(
                    elevation = dockElevation,
                    shape = shape,
                    ambientColor = if (isDarkGlass) Color(0x88000000) else Color(0x400F172A),
                    spotColor = if (isDarkGlass) Color(0x88000000) else Color(0x400F172A)
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(dockTopColor, dockBottomColor)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(rimTopColor, rimBottomColor)
                    ),
                    shape = shape
                )
                .pointerInput(items.size) {
                    val innerPadPx = with(density) { 5.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val usableWidth = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                        val slotWidth = usableWidth / items.size

                        fun xToFraction(x: Float): Float {
                            val rel = (x - innerPadPx - slotWidth / 2f) / slotWidth
                            return rel.coerceIn(0f, (items.size - 1).toFloat())
                        }

                        var lastX = down.position.x
                        val initialFrac = xToFraction(down.position.x)
                        dragFraction = initialFrac
                        isScrubbing = true
                        dragVelocityStretch = 0f

                        val initialIdx = initialFrac.roundToInt().coerceIn(0, items.lastIndex)
                        if (initialIdx != lastEmittedIndex) {
                            lastEmittedIndex = initialIdx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectIndex(initialIdx)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointer = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!activePointer.pressed) {
                                break
                            }

                            val currX = activePointer.position.x
                            val dx = currX - lastX
                            lastX = currX
                            dragVelocityStretch = (dx / slotWidth).coerceIn(-0.18f, 0.18f)

                            val frac = xToFraction(currX)
                            dragFraction = frac

                            val hoveredIdx = frac.roundToInt().coerceIn(0, items.lastIndex)
                            if (hoveredIdx != lastEmittedIndex) {
                                lastEmittedIndex = hoveredIdx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(hoveredIdx)
                            }
                            activePointer.consume()
                        }

                        isScrubbing = false
                        dragVelocityStretch = 0f
                    }
                }
        ) {
            val innerPad = 5.dp
            val slotWidthDp = (maxWidth - innerPad * 2) / items.size
            val slotWidthPx = with(density) { slotWidthDp.toPx() }
            val innerPadPx = with(density) { innerPad.toPx() }

            // Subtle upper glass sheen inside the dock pill
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDarkGlass) 0.14f else 0.30f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.45f
                            ),
                            topLeft = Offset(2f, 2f),
                            size = Size(size.width - 4f, size.height * 0.45f),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
            )

            // Liquid Glass sliding lens indicator
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = innerPad)
                    .width(slotWidthDp)
                    .offset {
                        IntOffset(
                            x = (innerPadPx + animatedFraction * slotWidthPx).roundToInt(),
                            y = 0
                        )
                    }
                    .graphicsLayer {
                        val absStretch = abs(animatedStretch)
                        scaleX = lensScale + absStretch * 0.85f
                        scaleY = lensScale - absStretch * 0.25f
                    }
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(lensTopColor, lensBottomColor)
                        )
                    )
                    .drawBehind {
                        val r = size.height / 2f
                        // Crisp glass refraction rim
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(lensBorderTop, lensBorderBottom)
                            ),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // Specular top droplet highlight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDarkGlass) 0.34f else 0.55f),
                                    Color.Transparent
                                ),
                                startY = 2f,
                                endY = size.height * 0.48f
                            ),
                            topLeft = Offset(size.width * 0.12f, 2f),
                            size = Size(size.width * 0.76f, size.height * 0.42f),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
            )

            // Interactive tab icons & labels sitting above the liquid glass lens
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = innerPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val distance = abs(animatedFraction - index.toFloat()).coerceIn(0f, 1f)
                    val emphasis = 1f - distance
                    val isActive = index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (emphasis > 0.45f) activeTint else inactiveTint,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "tab_tint_$index"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_${item.route}")
                            .semantics {
                                role = Role.Tab
                                selected = isActive
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.graphicsLayer {
                                val s = 0.96f + emphasis * (if (isScrubbing) 0.14f else 0.06f)
                                scaleX = s
                                scaleY = s
                            }
                        ) {
                            Icon(
                                imageVector = if (emphasis > 0.45f) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.ui.theme.ManropeFont,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = if (emphasis > 0.45f) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
