package com.lagradost.cloudstream3.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream4.theme.CloudStreamTheme

private data class FloatingNavDestination(
    @IdRes val id: Int,
    @StringRes val labelRes: Int,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val unselectedIconRes: Int,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingBottomNavBar(
    visible: Boolean,
    @IdRes selectedId: Int,
    @DrawableRes customLibraryIconRes: Int?,
    onSelect: (Int) -> Unit,
    onLongPress: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    val haptics = LocalHapticFeedback.current

    val destinations = remember(customLibraryIconRes) {
        listOf(
            FloatingNavDestination(
                id = R.id.navigation_home,
                labelRes = R.string.title_home,
                selectedIconRes = R.drawable.home_icon_filled_24,
                unselectedIconRes = R.drawable.home_icon_outline_24,
            ),
            FloatingNavDestination(
                id = R.id.navigation_search,
                labelRes = R.string.title_search,
                selectedIconRes = R.drawable.search_icon,
                unselectedIconRes = R.drawable.search_icon,
            ),
            FloatingNavDestination(
                id = R.id.navigation_library,
                labelRes = R.string.library,
                selectedIconRes = customLibraryIconRes ?: R.drawable.library_icon_filled,
                unselectedIconRes = customLibraryIconRes ?: R.drawable.library_icon,
            ),
            FloatingNavDestination(
                id = R.id.navigation_downloads,
                labelRes = R.string.title_downloads,
                selectedIconRes = R.drawable.netflix_download,
                unselectedIconRes = R.drawable.netflix_download,
            ),
            FloatingNavDestination(
                id = R.id.navigation_settings,
                labelRes = R.string.title_settings,
                selectedIconRes = R.drawable.settings_icon_filled,
                unselectedIconRes = R.drawable.settings_icon_outline,
            ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(220)) +
            slideInVertically(animationSpec = tween(260)) { it / 2 },
        exit = fadeOut(animationSpec = tween(180)) +
            slideOutVertically(animationSpec = tween(200)) { it / 2 },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val dockColor = remember(colors.elevatedSurface, colors.surfaceVariant) {
                if (colors.elevatedSurface.luminance() < 0.05f) {
                    Color(0xFF1A1D24).copy(alpha = 0.84f)
                } else {
                    colors.elevatedSurface.copy(alpha = 0.86f)
                }
            }
            val borderBrush = remember(colors.onBackground) {
                Brush.verticalGradient(
                    listOf(
                        colors.onBackground.copy(alpha = 0.18f),
                        colors.onBackground.copy(alpha = 0.05f),
                    ),
                )
            }
            Surface(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .height(64.dp),
                shape = CircleShape,
                color = dockColor,
                shadowElevation = 18.dp,
                border = BorderStroke(1.dp, borderBrush),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEach { dest ->
                        val isSelected = dest.id == selectedId
                        val label = stringResource(dest.labelRes)
                        val indicatorColor by animateColorAsState(
                            targetValue = if (isSelected) colors.primary else Color.Transparent,
                            animationSpec = tween(220),
                            label = "navIndicatorColor",
                        )
                        val onPrimaryTint = remember(colors.primary) {
                            if (colors.primary.luminance() > 0.45f) Color(0xFF0D0E11) else Color.White
                        }
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) onPrimaryTint else colors.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "navIconTint",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.05f else 0.95f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "navIconScale",
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(indicatorColor)
                                    .combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab,
                                        onClickLabel = label,
                                        onClick = { onSelect(dest.id) },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLongPress(dest.id)
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isSelected) dest.selectedIconRes else dest.unselectedIconRes
                                    ),
                                    contentDescription = label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .scale(iconScale),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
