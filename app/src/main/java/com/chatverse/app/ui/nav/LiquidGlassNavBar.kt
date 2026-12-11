package com.chatverse.app.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

data class NavDestination(val label: String, val icon: ImageVector)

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
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return

    val count = destinations.size
    val index = selectedIndex.coerceIn(0, count - 1)
    val latestIndex by rememberUpdatedState(index)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val capsule = RoundedCornerShape(percent = 50)
    val inset = 4.dp
    var dragging by remember { mutableStateOf(false) }
    val animationScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
    ) {
        val itemWidth = (maxWidth - inset * 2) / count
        val itemWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemWidth.toPx() }
        val indicator = remember { Animatable(0f) }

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
                    tint = Color(0xFF1B252B).copy(alpha = 0.16f),
                    saturation = 1.6f,
                    highlight = 1f
                )
        )

        Box(Modifier.fillMaxSize().padding(inset)) {
            LaunchedEffect(index, itemWidthPx) {
                if (!dragging) {
                    indicator.animateTo(
                        targetValue = index * itemWidthPx,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
                    )
                }
            }

            val travelling = kotlin.math.abs(indicator.value - index * itemWidthPx) > itemWidthPx * 0.03f
            val bubbleScaleX by animateFloatAsState(
                targetValue = if (dragging) 1.14f else if (travelling) 1.07f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
                label = "liquidBubbleScaleX"
            )
            val bubbleScaleY by animateFloatAsState(
                targetValue = if (dragging) 1.24f else if (travelling) 1.12f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
                label = "liquidBubbleScaleY"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = indicator.value
                        scaleX = bubbleScaleX
                        scaleY = bubbleScaleY
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .glassSurface(
                        shape = capsule,
                        backdrop = backdrop,
                        blurRadius = 8.dp,
                        tint = Color.White.copy(alpha = if (dragging) 0.20f else 0.13f),
                        saturation = 1.5f,
                        highlight = 1.5f
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize().selectableGroup().pointerInput(count, itemWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val maxX = (size.width.toFloat() - itemWidthPx).coerceAtLeast(0f)
                            animationScope.launch {
                                indicator.snapTo((indicator.value + dragAmount).coerceIn(0f, maxX))
                            }
                        },
                        onDragEnd = {
                            val target = (indicator.value / itemWidthPx.coerceAtLeast(1f))
                                .roundToInt().coerceIn(0, count - 1)
                            animationScope.launch {
                                indicator.animateTo(
                                    targetValue = target * itemWidthPx,
                                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f)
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
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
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
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquidNavItemScale"
    )
    val tint by animateColorAsState(
        targetValue = lerp(
            Color.White.copy(alpha = 0.62f),
            lerp(accent, Color.White, 0.38f),
            activeProgress
        ),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f),
        label = "liquidNavItemTint"
    )

    Column(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = destination.label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = destination.label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
