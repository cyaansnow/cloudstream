package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

/**
 * Translucent frosted-glass surface modifier with a subtle top-to-bottom specular hairline border.
 * Works consistently across all API levels (including over live video and in AMOLED mode).
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = CloudStreamTheme.shapes.card,
    alpha: Float = 0.84f,
    borderAlpha: Float = 0.14f,
): Modifier {
    val colors = CloudStreamTheme.colors
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            colors.onBackground.copy(alpha = borderAlpha),
            colors.onBackground.copy(alpha = (borderAlpha * 0.28f).coerceAtLeast(0.02f)),
        ),
    )
    return this
        .clip(shape)
        .background(color = colors.surfaceVariant.copy(alpha = alpha), shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CloudStreamTheme.shapes.card,
    alpha: Float = 0.84f,
    borderAlpha: Float = 0.14f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.glassSurface(
            shape = shape,
            alpha = alpha,
            borderAlpha = borderAlpha,
        ),
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CloudStreamTheme.shapes.card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactiveModifier = if (onClick != null) {
        Modifier
            .tvFocus(shape = shape, focusedScale = if (CloudStreamTheme.isTv) 1.04f else 1.0f)
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .glassSurface(shape = shape)
            .then(interactiveModifier),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val shapes = CloudStreamTheme.shapes
    val spacing = CloudStreamTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shapes.sheet,
        containerColor = colors.surfaceVariant.copy(alpha = 0.92f),
        contentColor = colors.onBackground,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = spacing.sm, bottom = spacing.xs)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.onBackground.copy(alpha = 0.28f)),
            )
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                    modifier = Modifier.padding(bottom = spacing.sm),
                )
            }
            content()
            Spacer(modifier = Modifier.height(spacing.xs))
        }
    }
}
