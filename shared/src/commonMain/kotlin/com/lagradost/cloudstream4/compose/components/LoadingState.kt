package com.lagradost.cloudstream4.compose.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.infiniteSharedTransition

@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    showShimmer: Boolean = true,
    message: String? = null,
) {
    if (showShimmer) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CloudStreamTheme.spacing.rowGap(CloudStreamTheme.isTv)),
        ) {
            repeat(3) {
                ShimmerPosterRow()
            }
        }
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CloudStreamTheme.spacing.sm),
            ) {
                CircularProgressIndicator(
                    color = CloudStreamTheme.colors.primary,
                    trackColor = CloudStreamTheme.colors.onBackground.copy(alpha = 0.16f),
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp),
                )
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CloudStreamTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ShimmerPosterRow(
    modifier: Modifier = Modifier,
    itemCount: Int = 6,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing
    val cardWidth = if (isTv) 150.dp else 118.dp
    val cardShape = CloudStreamTheme.shapes.cardFor(isTv)

    Column(modifier = modifier.fillMaxWidth()) {
        ShimmerBox(
            modifier = Modifier
                .padding(horizontal = spacing.screenHorizontal(isTv))
                .width(140.dp)
                .height(20.dp),
            shape = CloudStreamTheme.shapes.badge,
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap(isTv)),
            userScrollEnabled = false,
        ) {
            items(itemCount) {
                Column(modifier = Modifier.width(cardWidth)) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f),
                        shape = cardShape,
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(14.dp),
                        shape = CloudStreamTheme.shapes.badge,
                    )
                }
            }
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = CloudStreamTheme.shapes.cardFor(CloudStreamTheme.isTv),
) {
    val colors = CloudStreamTheme.colors
    val transition = MaterialTheme.infiniteSharedTransition()
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerShift",
    )

    val baseColor = colors.onBackground.copy(alpha = 0.08f)
    val highlightColor = colors.onBackground.copy(alpha = 0.18f)
    val brush = Brush.linearGradient(
        colors = listOf(
            baseColor,
            highlightColor,
            baseColor,
        ),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 300f),
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}
