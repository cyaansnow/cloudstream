package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

enum class PosterCardVariant {
    Poster,
    Landscape,
}

@Composable
fun PosterCard(
    title: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PosterCardVariant = PosterCardVariant.Poster,
    width: Dp? = null,
    subtitle: String? = null,
    topStartBadge: String? = null,
    topEndBadge: String? = null,
    progress: Float? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val shapes = CloudStreamTheme.shapes

    val cardWidth = width ?: when (variant) {
        PosterCardVariant.Poster -> if (isTv) 150.dp else 118.dp
        PosterCardVariant.Landscape -> if (isTv) 280.dp else 200.dp
    }
    val aspectRatio = when (variant) {
        PosterCardVariant.Poster -> 2f / 3f
        PosterCardVariant.Landscape -> 16f / 9f
    }
    val cardShape = shapes.cardFor(isTv)

    Column(
        modifier = modifier
            .width(cardWidth)
            .tvFocus(
                shape = cardShape,
                focusedScale = if (isTv) 1.06f else 1.02f,
            )
            .clip(cardShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(cardShape)
                .background(colors.surfaceContainer)
                .border(width = 1.dp, color = colors.border, shape = cardShape),
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (progress != null || !topStartBadge.isNullOrBlank() || !topEndBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.38f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, colors.scrim),
                            ),
                        ),
                )
            }

            if (!topStartBadge.isNullOrBlank() || !topEndBadge.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    if (!topStartBadge.isNullOrBlank()) {
                        CardBadge(text = topStartBadge)
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (!topEndBadge.isNullOrBlank()) {
                        CardBadge(text = topEndBadge)
                    }
                }
            }

            if (progress != null) {
                val clamped = progress.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xs, vertical = spacing.xs)
                        .height(3.dp)
                        .clip(shapes.pill)
                        .background(colors.onBackground.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(shapes.pill)
                            .background(colors.primary),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))

        Text(
            text = title,
            style = if (variant == PosterCardVariant.Landscape) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleSmall
            },
            color = colors.onBackground,
            maxLines = if (subtitle.isNullOrBlank()) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
private fun CardBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    Box(
        modifier = modifier
            .clip(CloudStreamTheme.shapes.badge)
            .background(colors.scrim)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
        )
    }
}
