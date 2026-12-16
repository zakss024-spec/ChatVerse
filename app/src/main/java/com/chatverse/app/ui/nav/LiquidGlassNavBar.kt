package com.chatverse.app.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class NavDestination(val label: String, val icon: ImageVector, val badge: Int = 0, val selectedIcon: ImageVector? = null)

/**
 * Floating capsule tab bar modelled on the iOS 26 tab bar: a compact glass capsule with a lighter
 * "bubble" under the selected item. The bubble swells while it travels or is dragged and is allowed
 * to spill past the edge of the capsule, so it reads as a drop of glass rather than a highlight.
 */
@Composable
fun LiquidGlassNavBar(
    destinations: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accent: Color,
    backdrop: GlassBackdrop? = null,
    modifier: Modifier = Modifier,
    /** Reports the bubble position in tab units (0f = first tab) on every frame it moves. */
    onPosition: (Float) -> Unit = {}
) {
    if (destinations.isEmpty()) return

    val count = destinations.size
    val index = selectedIndex.coerceIn(0, count - 1)
    val latestIndex by rememberUpdatedState(index)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val capsule = RoundedCornerShape(percent = 50)
    val inset = 4.dp
    var dragging by remember { mutableStateOf(false) }
    var touching by remember { mutableStateOf(false) }
    val animationScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
    ) {
        val itemWidth = (maxWidth - inset * 2) / count
        val itemWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemWidth.toPx() }
        val indicator = remember { Animatable(index * itemWidthPx) }
        val latestOnPosition by rememberUpdatedState(onPosition)
        LaunchedEffect(itemWidthPx) {
            androidx.compose.runtime.snapshotFlow { indicator.value / itemWidthPx.coerceAtLeast(1f) }
                .collect { latestOnPosition(it) }
        }

        // The glass itself. It is a sibling of the content (not its parent) so that the
        // bubble above is not clipped by the capsule.
        Box(
            Modifier
                .matchParentSize()
                .shadow(
                    elevation = 16.dp,
                    shape = capsule,
                    ambientColor = Color.Black.copy(alpha = 0.26f),
                    spotColor = Color.Black.copy(alpha = 0.38f)
                )
                .clip(capsule)
                .glassSurface(
                    shape = capsule,
                    backdrop = backdrop,
                    blurRadius = 22.dp,
                    tint = Color(0xFF1C1C1E).copy(alpha = 0.70f),
                    saturation = 1.45f,
                    highlight = 0.8f,
                    lens = 0.8f,
                    dispersion = 0f
                )
        )

        Box(Modifier.fillMaxSize().padding(inset)) {
            LaunchedEffect(index, itemWidthPx) {
                if (!dragging) {
                    indicator.animateTo(
                        targetValue = index * itemWidthPx,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 300f)
                    )
                }
            }

            val lifted = dragging || touching
            val travelling = kotlin.math.abs(indicator.value - index * itemWidthPx) > itemWidthPx * 0.03f
            val rainbowRim by animateFloatAsState(
                targetValue = if (lifted || travelling) 1f else 0.3f,
                animationSpec = tween(260),
                label = "liquidBubbleRainbow"
            )
            val bubbleScaleX by animateFloatAsState(
                targetValue = if (lifted) 1.2f else if (travelling) 1.05f else 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                label = "liquidBubbleScaleX"
            )
            val bubbleScaleY by animateFloatAsState(
                targetValue = if (lifted) 1.3f else if (travelling) 1.06f else 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                label = "liquidBubbleScaleY"
            )

            // Reference look: at rest the bubble is a soft pill; lifted, it becomes a large lens whose edges bend the content strongly.
            val bubbleLens by animateFloatAsState(
                targetValue = if (lifted) 1.3f else if (travelling) 0.8f else 0.4f,
                animationSpec = tween(240),
                label = "liquidBubbleLens"
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val x = indicator.value
                        // Stretch along the direction of travel and squash a little vertically,
                        // so the bubble behaves like a drop of liquid instead of a sliding tile.
                        val stretch = (kotlin.math.abs(indicator.velocity) / (itemWidthPx.coerceAtLeast(1f) * 9f))
                            .coerceIn(0f, 0.22f)
                        translationX = x
                        scaleX = bubbleScaleX + stretch
                        scaleY = bubbleScaleY - stretch * 0.5f
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .glassSurface(
                        shape = capsule,
                        backdrop = backdrop,
                        blurRadius = 3.dp,
                        tint = Color.White.copy(alpha = if (lifted) 0.08f else 0.14f),
                        saturation = 1.5f,
                        highlight = 1.0f,
                        lens = bubbleLens,
                        dispersion = 1.0f,
                        rainbow = rainbowRim,
                        opaqueFallback = false
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize().selectableGroup().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        touching = true
                        waitForUpOrCancellation()
                        touching = false
                    }
                }.pointerInput(count, itemWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val maxX = (size.width.toFloat() - itemWidthPx).coerceAtLeast(0f)
                            val overshoot = itemWidthPx * 0.3f
                            animationScope.launch {
                                val raw = indicator.value + dragAmount
                                // Rubber-band past either end instead of stopping dead.
                                val next = if (raw < 0f || raw > maxX) indicator.value + dragAmount * 0.35f else raw
                                indicator.snapTo(next.coerceIn(-overshoot, maxX + overshoot))
                            }
                        },
                        onDragEnd = {
                            val target = (indicator.value / itemWidthPx.coerceAtLeast(1f))
                                .roundToInt().coerceIn(0, count - 1)
                            animationScope.launch {
                                indicator.animateTo(
                                    targetValue = target * itemWidthPx,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f)
                                )
                                dragging = false
                                latestOnSelect(target)
                            }
                        },
                        onDragCancel = {
                            animationScope.launch {
                                indicator.animateTo(
                                    targetValue = latestIndex * itemWidthPx,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f)
                                )
                                dragging = false
                            }
                        }
                    )
                },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { itemIndex, destination ->
                    NavBarItem(
                        destination = destination,
                        selected = itemIndex == index,
                        activeProgress = (1f - kotlin.math.abs(indicator.value / itemWidthPx.coerceAtLeast(1f) - itemIndex))
                            .coerceIn(0f, 1f),
                        accent = accent,
                        onClick = { latestOnSelect(itemIndex) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        hideWhenActive = true
                    )
                }
            }

            // The lens: the same tabs again, in the accent colour and magnified, shown only inside
            // the bubble. This is what makes the selected icon look enlarged by a piece of glass.
            val totalWidthPx = itemWidthPx * count
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val stretch = (kotlin.math.abs(indicator.velocity) / (itemWidthPx.coerceAtLeast(1f) * 9f))
                            .coerceIn(0f, 0.22f)
                        translationX = indicator.value
                        scaleX = bubbleScaleX + stretch
                        scaleY = bubbleScaleY - stretch * 0.5f
                        clip = true
                        shape = capsule
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        // Place the full-width copy of the tabs at the bar's own origin. Using an
                        // explicit placement (instead of required sizes, which centre an oversized
                        // child) keeps every lens icon exactly over its real tab.
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                androidx.compose.ui.unit.Constraints.fixed(
                                    totalWidthPx.roundToInt().coerceAtLeast(1),
                                    constraints.maxHeight
                                )
                            )
                            layout(constraints.maxWidth, placeable.height) {
                                placeable.place(-indicator.value.roundToInt(), 0)
                            }
                        }
                        .graphicsLayer {
                            val mag = if (lifted) 1.16f else 1.08f
                            scaleX = mag
                            scaleY = mag
                            // This layer spans ALL tabs (it is only slid sideways behind the bubble), so
                            // its own centre is the middle of the bar. Magnifying around that point pushed
                            // the outer tabs' icons away from the bubble (icons doubled and clipped on the
                            // first and last tab). Pivot on the bubble's current centre instead.
                            val pivotX = ((indicator.value + itemWidthPx / 2f) / totalWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(pivotX, 0.5f)
                        },
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEachIndexed { itemIndex, destination ->
                        NavBarItem(
                            destination = destination,
                            selected = false,
                            activeProgress = 1f,
                            accent = accent,
                            onClick = {},
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            interactive = false,
                            showBadge = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBarItem(
    destination: NavDestination,
    selected: Boolean,
    activeProgress: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hideWhenActive: Boolean = false,
    interactive: Boolean = true,
    showBadge: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.12f else 1f + 0.06f * activeProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidNavItemScale"
    )
    val tint by animateColorAsState(
        targetValue = lerp(
            Color.White.copy(alpha = 0.78f),
            lerp(accent, Color.White, 0.18f),
            activeProgress
        ),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f),
        label = "liquidNavItemTint"
    )

    Column(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .then(
                if (interactive) Modifier.selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick
                ) else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val fade = if (hideWhenActive) (1f - activeProgress).coerceIn(0f, 1f) else 1f
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = if (!interactive) destination.selectedIcon ?: destination.icon else destination.icon,
                contentDescription = destination.label,
                tint = tint,
                modifier = Modifier.size(24.dp).graphicsLayer { alpha = fade }
            )
            if (showBadge && destination.badge > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 9.dp, y = (-5).dp)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(accent)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (destination.badge > 99) "99+" else destination.badge.toString(),
                        color = Color(0xFF021417),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = destination.label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer { alpha = fade }
        )
    }
}
