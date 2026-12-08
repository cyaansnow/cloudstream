package com.lagradost.cloudstream3.ui.download

import android.text.format.Formatter.formatShortFileSize
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.lagradost.cloudstream3.utils.downloader.VideoDownloadManager
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.TopAppBar
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular

@Immutable
data class DownloadChildUiState(
    val title: String = "",
    val isLoading: Boolean = true,
    val items: List<VisualDownloadCached.Child> = emptyList(),
    val selectedIds: Set<Int>? = null,
    val selectedBytes: Long = 0L,
    val isAllSelected: Boolean = false,
)

sealed interface DownloadChildUiEvent {
    data object Back : DownloadChildUiEvent
    data class PlayEpisode(val child: VisualDownloadCached.Child) : DownloadChildUiEvent
    data class PauseDownload(val child: VisualDownloadCached.Child) : DownloadChildUiEvent
    data class ResumeDownload(val child: VisualDownloadCached.Child) : DownloadChildUiEvent
    data class DeleteSingle(val child: VisualDownloadCached.Child) : DownloadChildUiEvent
    data class ToggleSelection(val itemId: Int, val selected: Boolean) : DownloadChildUiEvent
    data object ToggleSelectAll : DownloadChildUiEvent
    data object CancelSelection : DownloadChildUiEvent
    data object DeleteSelected : DownloadChildUiEvent
}

@Composable
fun DownloadChildScreen(
    state: DownloadChildUiState,
    onEvent: (DownloadChildUiEvent) -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        if (state.selectedIds != null) {
            Box(modifier = Modifier.statusBarsPadding().padding(top = spacing.xs)) {
                MultiDeleteHeaderBar(
                    selectedCount = state.selectedIds.size,
                    selectedBytes = state.selectedBytes,
                    isAllSelected = state.isAllSelected,
                    onCancel = { onEvent(DownloadChildUiEvent.CancelSelection) },
                    onToggleAll = { onEvent(DownloadChildUiEvent.ToggleSelectAll) },
                    onDelete = { onEvent(DownloadChildUiEvent.DeleteSelected) },
                )
            }
        } else {
            TopAppBar(
                title = state.title,
                navigationIcon = if (!isTv) {
                    {
                        AppIconButton(onClick = { onEvent(DownloadChildUiEvent.Back) }) {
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
            )
        }

        when {
            state.isLoading -> {
                LoadingState(
                    showShimmer = true,
                    modifier = Modifier.weight(1f),
                )
            }

            state.items.isEmpty() -> {
                EmptyState(
                    title = state.title,
                    subtitle = stringResource(R.string.downloads_empty),
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal(isTv),
                        end = spacing.screenHorizontal(isTv),
                        top = spacing.sm,
                        bottom = bottomBarPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    items(
                        items = state.items,
                        key = { "dl_child_${it.data.id}" },
                    ) { child ->
                        val isSelectionMode = state.selectedIds != null
                        val isSelected = state.selectedIds?.contains(child.data.id) == true
                        DownloadChildCard(
                            child = child,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadChildCard(
    child: VisualDownloadCached.Child,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onEvent: (DownloadChildUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val shape = CloudStreamTheme.shapes.card
    val downloadState = VideoDownloadManager.downloadStatus[child.data.id]
    val progress = if (child.totalBytes > 0L) {
        (child.currentBytes.toFloat() / child.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    GlassSurface(
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .tvFocus(shape = shape, focusedScale = if (isTv) 1.02f else 1.0f)
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) {
                        onEvent(DownloadChildUiEvent.ToggleSelection(child.data.id, !isSelected))
                    } else {
                        onEvent(DownloadChildUiEvent.PlayEpisode(child))
                    }
                },
                onLongClick = {
                    onEvent(DownloadChildUiEvent.ToggleSelection(child.data.id, !isSelected))
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { checked ->
                        onEvent(DownloadChildUiEvent.ToggleSelection(child.data.id, checked))
                    },
                    colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                )
            } else {
                AppIconButton(
                    onClick = { onEvent(DownloadChildUiEvent.PlayEpisode(child)) },
                    containerColor = colors.primary.copy(alpha = 0.16f),
                    contentColor = colors.primary,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                        contentDescription = stringResource(R.string.action_open_play),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val epTitle = buildString {
                    child.data.season?.let { append("S$it · ") }
                    append("E${child.data.episode}")
                    if (!child.data.name.isNullOrBlank()) {
                        append(" — ${child.data.name}")
                    }
                }
                Text(
                    text = epTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val sizeText = if (child.totalBytes > 0L) {
                    "${formatShortFileSize(context, child.currentBytes)} / ${formatShortFileSize(context, child.totalBytes)}"
                } else {
                    ""
                }
                if (sizeText.isNotBlank()) {
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = colors.onSurfaceVariant,
                    )
                }

                if (progress in 0.01f..0.99f) {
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
                                .fillMaxWidth(progress)
                                .background(colors.primary),
                        )
                    }
                }
            }

            if (!isSelectionMode) {
                when (downloadState) {
                    VideoDownloadManager.DownloadType.IsDownloading -> {
                        AppIconButton(onClick = { onEvent(DownloadChildUiEvent.PauseDownload(child)) }) {
                            Icon(
                                painter = painterResource(R.drawable.download_icon_pause),
                                contentDescription = stringResource(R.string.pause),
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    VideoDownloadManager.DownloadType.IsPaused -> {
                        AppIconButton(onClick = { onEvent(DownloadChildUiEvent.ResumeDownload(child)) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                                contentDescription = stringResource(R.string.resume),
                                tint = colors.warning,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    else -> {
                        AppIconButton(onClick = { onEvent(DownloadChildUiEvent.DeleteSingle(child)) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_delete_outline_24),
                                contentDescription = stringResource(R.string.delete),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
