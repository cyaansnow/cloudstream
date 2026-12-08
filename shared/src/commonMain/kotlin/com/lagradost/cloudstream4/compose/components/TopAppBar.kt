package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Composable
fun TopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    translucent: Boolean = false,
    applyStatusBarPadding: Boolean = true,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val barHeight = if (isTv) 64.dp else 56.dp

    val backgroundModifier = if (translucent) {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    colors.background.copy(alpha = 0.85f),
                    Color.Transparent,
                ),
            ),
        )
    } else {
        Modifier.background(colors.surface)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(backgroundModifier)
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = spacing.screenHorizontal(isTv)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) {
                navigationIcon()
                Spacer(modifier = Modifier.width(spacing.xs))
            }

            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (isTv) {
                        MaterialTheme.typography.headlineLarge
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                content = actions,
            )
        }

        if (!translucent) {
            HorizontalDivider(thickness = 1.dp, color = colors.border)
        }
    }
}
