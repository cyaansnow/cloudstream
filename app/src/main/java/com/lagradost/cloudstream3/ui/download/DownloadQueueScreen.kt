package com.lagradost.cloudstream3.ui.download

import android.text.format.Formatter.formatShortFileSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.downloader.DownloadQueueManager
import com.lagradost.cloudstream3.utils.downloader.VideoDownloadManager
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.SectionHeader
import com.lagradost.cloudstream4.compose.components.TopAppBar
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular

@Immutable
data class DownloadQueueItemUi(
    val id: Int,
    val title: String,
    val subtitle: String?,
    val progress: Float,
    val isActive: Boolean,
    val isPaused: Boolean,
    val currentBytes: Long,
    val totalBytes: Long,
)

@Immutable
data class DownloadQueueUiState(
    val currentDownloads: List<DownloadQueueItemUi> = emptyList(),
    val queuedItems: List<DownloadQueueItemUi> = emptyList(),
)

sealed interface DownloadQueueUiEvent {
    data object Back : DownloadQueueUiEvent
    data object ClearAll : DownloadQueueUiEvent
    data class PauseItem(val id: Int) : DownloadQueueUiEvent
    data class ResumeItem(val id: Int) : DownloadQueueUiEvent
    data class CancelItem(val id: Int, val isActive: Boolean) : DownloadQueueUiEvent
}

@Composable
fun DownloadQueueScreen(
    state: DownloadQueueUiState,
    onEvent: (DownloadQueueUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val bottomBarPadding = if (isTv) {
        spacing.tvOverscanVertical + spacing.xl
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp
    }
    val hasItems = state.currentDownloads.isNotEmpty() || state.queuedItems.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TopAppBar(
            title = stringResource(R.string.download_queue),
            navigationIcon = if (!isTv) {
                {
                    AppIconButton(onClick = { onEvent(DownloadQueueUiEvent.Back) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                            contentDescription = stringResource(R.string.cancel),
                            tint = colors.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                null
            },
            actions = {
                if (hasItems) {
                    AppButton(
                        text = stringResource(R.string.cancel_all),
                        onClick = { onEvent(DownloadQueueUiEvent.ClearAll) },
                        style = AppButtonStyle.Text,
                    )
                }
            },
        )

        if (!hasItems) {
            EmptyState(
                title = stringResource(R.string.download_queue),
                subtitle = stringResource(R.string.downloads_empty),
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = spacing.sm,
                    bottom = bottomBarPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (state.currentDownloads.isNotEmpty()) {
                    item(key = "active_header") {
                        SectionHeader(title = "Downloading (${state.currentDownloads.size})")
                    }
                    items(
                        items = state.currentDownloads,
                        key = { "active_${it.id}" },
                    ) { item ->
                        QueueItemCard(
                            item = item,
                            onEvent = onEvent,
                            modifier = Modifier.padding(horizontal = spacing.screenHorizontal(isTv)),
                        )
                    }
                }

                if (state.queuedItems.isNotEmpty()) {
                    item(key = "queued_header") {
                        SectionHeader(title = "Queued (${state.queuedItems.size})")
                    }
                    items(
                        items = state.queuedItems,
                        key = { "queued_${it.id}" },
                    ) { item ->
                        QueueItemCard(
                            item = item,
                            onEvent = onEvent,
                            modifier = Modifier.padding(horizontal = spacing.screenHorizontal(isTv)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueItemCard(
    item: DownloadQueueItemUi,
    onEvent: (DownloadQueueUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current

    GlassSurface(
        shape = CloudStreamTheme.shapes.card,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!item.subtitle.isNullOrBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.totalBytes > 0L) {
                        Text(
                            text = "${formatShortFileSize(context, item.currentBytes)} / ${formatShortFileSize(context, item.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                if (item.isActive) {
                    if (item.isPaused) {
                        AppIconButton(onClick = { onEvent(DownloadQueueUiEvent.ResumeItem(item.id)) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                                contentDescription = stringResource(R.string.resume),
                                tint = colors.warning,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        AppIconButton(onClick = { onEvent(DownloadQueueUiEvent.PauseItem(item.id)) }) {
                            Icon(
                                painter = painterResource(R.drawable.download_icon_pause),
                                contentDescription = stringResource(R.string.pause),
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                AppIconButton(onClick = { onEvent(DownloadQueueUiEvent.CancelItem(item.id, item.isActive)) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_close_24),
                        contentDescription = stringResource(R.string.cancel),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (item.isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CloudStreamTheme.shapes.pill)
                        .background(colors.onBackground.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                            .background(colors.primary),
                    )
                }
            }
        }
    }
}
