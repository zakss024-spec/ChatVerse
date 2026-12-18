package com.chatverse.app.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs

data class NavDestination(val label: String, val icon: ImageVector, val badge: Int = 0, val selectedIcon: ImageVector? = null)

/**
 * Floating glass tab bar. Rendering and interaction (drag the glass bubble, lens refraction,
 * chromatic dispersion) come from Kyant0/AndroidLiquidGlass' `LiquidBottomTabs`, vendored under
 * com.kyant.backdrop.catalog.
 */
@Composable
fun LiquidGlassNavBar(
    destinations: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accent: Color,
    backdrop: GlassBackdrop? = null,
    modifier: Modifier = Modifier,
    /** Reports the selected position in tab units, animated, so pagers can follow it. */
    onPosition: (Float) -> Unit = {}
) {
    if (destinations.isEmpty()) return
    val selected by rememberUpdatedState(selectedIndex.coerceIn(0, destinations.size - 1))
    val fallback = rememberLayerBackdrop()
    val layer = backdrop?.layer ?: fallback

    val position = remember { Animatable(selected.toFloat()) }
    LaunchedEffect(selected) { position.animateTo(selected.toFloat(), spring(0.85f, 380f)) }
    LaunchedEffect(position) { snapshotFlow { position.value }.collect { onPosition(it) } }

    LiquidBottomTabs(
        selectedTabIndex = { selected },
        onTabSelected = onSelect,
        backdrop = layer,
        tabsCount = destinations.size,
        accent = accent,
        modifier = modifier.fillMaxWidth()
    ) {
        destinations.forEachIndexed { i, d ->
            LiquidBottomTab({ onSelect(i) }) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        if (i == selected) d.selectedIcon ?: d.icon else d.icon,
                        contentDescription = d.label, tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(26.dp)
                    )
                    if (d.badge > 0) {
                        Box(
                            Modifier.offset(x = 8.dp, y = (-3).dp).defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                .clip(RoundedCornerShape(50)).background(Color(0xFFFF3B30)).padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (d.badge > 99) "99+" else d.badge.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                Text(d.label, color = Color.White.copy(alpha = 0.92f), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}
