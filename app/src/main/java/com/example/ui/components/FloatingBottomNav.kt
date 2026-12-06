package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNexColors
import com.example.ui.theme.NexWarmGold

enum class MainTab {
    EXPLORE,
    CHAT,
    TOOLS,
    PROFILE
}

@Composable
fun FloatingBottomNav(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val nexColors = LocalNexColors.current

    val items = listOf(
        Triple(MainTab.EXPLORE, strings.navExplore, Pair(Icons.Rounded.Explore, Icons.Outlined.Explore)),
        Triple(MainTab.CHAT, strings.navChat, Pair(Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline)),
        Triple(MainTab.TOOLS, strings.navTools, Pair(Icons.Rounded.Layers, Icons.Outlined.Layers)),
        Triple(MainTab.PROFILE, strings.navProfile, Pair(Icons.Rounded.History, Icons.Outlined.Schedule))
    )

    val dockRim = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (nexColors.isDark) 0.42f else 0.78f),
            nexColors.glassBorder,
            NexWarmGold.copy(alpha = 0.28f)
        )
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = if (nexColors.isDark) Color(0xAA19130F) else Color(0xEDFFFFFF),
            border = BorderStroke(1.dp, dockRim)
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (nexColors.isDark) 0.06f else 0.35f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (tab, label, icons) ->
                    val isSelected = tab == selectedTab
                    NavPillItem(
                        label = label,
                        icon = if (isSelected) icons.first else icons.second,
                        selected = isSelected,
                        onClick = { onSelectTab(tab) },
                        testTag = "nav_tab_${tab.name.lowercase()}"
                    )
                }
            }
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val nexColors = LocalNexColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_pill_scale"
    )

    val activeBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xC9663A1B),
            Color(0xDE331D10)
        )
    )
    val activeBorder = Brush.linearGradient(
        colors = listOf(
            NexWarmGold.copy(alpha = 0.72f),
            Color.White.copy(alpha = 0.32f)
        )
    )

    Surface(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = NexWarmGold),
                onClick = onClick
            )
            .testTag(testTag),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) Color.Transparent else Color(0x22FFFFFF),
        border = BorderStroke(
            1.dp,
            if (selected) activeBorder else Brush.linearGradient(listOf(nexColors.glassBorderSubtle, nexColors.glassBorderSubtle))
        )
    ) {
        Row(
            modifier = Modifier
                .then(if (selected) Modifier.background(activeBrush) else Modifier)
                .padding(horizontal = if (selected) 16.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else nexColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            if (selected) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
