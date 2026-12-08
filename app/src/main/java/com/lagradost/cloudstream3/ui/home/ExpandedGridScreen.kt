package com.lagradost.cloudstream3.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.PosterCardVariant
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Composable
fun ExpandedGridScreen(
    title: String,
    items: List<SearchResponse>,
    isHorizontalImages: Boolean,
    hasNext: Boolean,
    canDelete: Boolean,
    onItemClick: (SearchResponse) -> Unit,
    onLoadMore: () -> Unit,
    onDeleteAll: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm && onDeleteAll != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = CloudStreamTheme.shapes.dialog,
            containerColor = colors.background,
            title = {
                Text(
                    text = stringResource(R.string.clear_history),
                    color = colors.onBackground,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_message).format(title),
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                AppButton(
                    text = stringResource(R.string.delete),
                    style = AppButtonStyle.Primary,
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAll()
                    },
                )
            },
            dismissButton = {
                AppButton(
                    text = stringResource(R.string.cancel),
                    style = AppButtonStyle.Secondary,
                    onClick = { showDeleteConfirm = false },
                )
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .glassSurface(shape = CloudStreamTheme.shapes.sheet, alpha = 0.94f)
            .navigationBarsPadding(),
    ) {
        // Drag handle
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = spacing.sm, bottom = spacing.xs)
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.onBackground.copy(alpha = 0.28f)),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canDelete && onDeleteAll != null) {
                AppIconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        painter = painterResource(R.drawable.delete_24px),
                        contentDescription = stringResource(R.string.delete),
                        tint = colors.ongoing,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            AppIconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.close_24px),
                    contentDescription = stringResource(R.string.cancel),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.border)

        val gridState = rememberLazyGridState()
        val shouldLoadMore by remember(hasNext, items.size) {
            derivedStateOf {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                hasNext && lastVisible >= items.lastIndex - 4
            }
        }

        LaunchedEffect(shouldLoadMore) {
            if (shouldLoadMore) {
                onLoadMore()
            }
        }

        val minCellWidth = when {
            isHorizontalImages && isTv -> 240.dp
            isHorizontalImages -> 172.dp
            isTv -> 150.dp
            else -> 110.dp
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = minCellWidth),
            contentPadding = PaddingValues(
                horizontal = spacing.lg,
                vertical = spacing.md,
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.gridGutter(isTv)),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(
                items = items,
                key = { idx, item -> "${item.url}_$idx" },
            ) { _, item ->
                PosterCard(
                    title = item.name,
                    imageUrl = item.posterUrl,
                    variant = if (isHorizontalImages) PosterCardVariant.Landscape else PosterCardVariant.Poster,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))
    }
}
