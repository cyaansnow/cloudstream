package com.lagradost.cloudstream3.ui.download

import android.text.format.Formatter.formatShortFileSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.isEpisodeBased
import com.lagradost.cloudstream3.utils.downloader.VideoDownloadManager
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.GlassCard
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.ShimmerBox
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular
import java.net.URI

@Immutable
sealed interface DownloadHeaderListState {
    data object Loading : DownloadHeaderListState
    data class Success(val items: List<VisualDownloadCached.Header>) : DownloadHeaderListState
    data class Failure(val message: String) : DownloadHeaderListState
}

@Immutable
data class DownloadUiState(
    val headerState: DownloadHeaderListState = DownloadHeaderListState.Loading,
    val usedBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val queueActiveCount: Int = 0,
    val queueTotalCount: Int = 0,
    val selectedIds: Set<Int>? = null,
    val selectedBytes: Long = 0L,
    val isAllSelected: Boolean = false,
    val showStreamSheet: Boolean = false,
    val initialStreamUrl: String = "",
)

sealed interface DownloadUiEvent {
    data object OpenLocalVideo : DownloadUiEvent
    data object OpenStreamSheet : DownloadUiEvent
    data object DismissStreamSheet : DownloadUiEvent
    data class PlayStreamUrl(val url: String, val referer: String, val isHls: Boolean) : DownloadUiEvent
    data object OpenQueue : DownloadUiEvent
    data class OpenSeries(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class OpenResult(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class PlayEpisode(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class PauseDownload(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class ResumeDownload(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class DeleteSingle(val header: VisualDownloadCached.Header) : DownloadUiEvent
    data class ToggleSelection(val itemId: Int, val selected: Boolean) : DownloadUiEvent
    data object ToggleSelectAll : DownloadUiEvent
    data object CancelSelection : DownloadUiEvent
    data object DeleteSelected : DownloadUiEvent
}

@Composable
fun DownloadScreen(
    state: DownloadUiState,
    onEvent: (DownloadUiEvent) -> Unit,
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
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Spacer(modifier = Modifier.height(if (isTv) spacing.tvOverscanVertical else spacing.sm))

        if (state.selectedIds != null) {
            MultiDeleteHeaderBar(
                selectedCount = state.selectedIds.size,
                selectedBytes = state.selectedBytes,
                isAllSelected = state.isAllSelected,
                onCancel = { onEvent(DownloadUiEvent.CancelSelection) },
                onToggleAll = { onEvent(DownloadUiEvent.ToggleSelectAll) },
                onDelete = { onEvent(DownloadUiEvent.DeleteSelected) },
            )
        } else {
            DownloadHeaderBar(
                state = state,
                onEvent = onEvent,
            )
        }

        Spacer(modifier = Modifier.height(spacing.sm))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal(isTv),
                end = spacing.screenHorizontal(isTv),
                bottom = bottomBarPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item(key = "storage_gauge") {
                StorageGaugeCard(
                    usedBytes = state.usedBytes,
                    availableBytes = state.availableBytes,
                    downloadBytes = state.downloadBytes,
                )
            }

            item(key = "header_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val queueLabel = if (state.queueTotalCount > 0) {
                        "${stringResource(R.string.download_queue)} (${state.queueActiveCount}/${state.queueTotalCount})"
                    } else {
                        stringResource(R.string.download_queue)
                    }

                    AppButton(
                        text = queueLabel,
                        onClick = { onEvent(DownloadUiEvent.OpenQueue) },
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )

                    AppButton(
                        text = stringResource(R.string.stream),
                        onClick = { onEvent(DownloadUiEvent.OpenStreamSheet) },
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when (val headerState = state.headerState) {
                is DownloadHeaderListState.Loading -> {
                    item(key = "downloads_loading") {
                        LoadingState(showShimmer = true)
                    }
                }

                is DownloadHeaderListState.Failure -> {
                    item(key = "downloads_error") {
                        ErrorState(message = headerState.message)
                    }
                }

                is DownloadHeaderListState.Success -> {
                    if (headerState.items.isEmpty()) {
                        item(key = "downloads_empty") {
                            EmptyState(
                                title = stringResource(R.string.title_downloads),
                                subtitle = stringResource(R.string.downloads_empty),
                                actionLabel = if (!isTv) stringResource(R.string.open_local_video) else null,
                                onActionClick = if (!isTv) {
                                    { onEvent(DownloadUiEvent.OpenLocalVideo) }
                                } else {
                                    null
                                },
                            )
                        }
                    } else {
                        items(
                            items = headerState.items,
                            key = { "dl_header_${it.data.id}" },
                        ) { header ->
                            val isSelectionMode = state.selectedIds != null
                            val isSelected = state.selectedIds?.contains(header.data.id) == true
                            DownloadHeaderCard(
                                header = header,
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

    if (state.showStreamSheet) {
        StreamInputSheet(
            initialUrl = state.initialStreamUrl,
            onDismiss = { onEvent(DownloadUiEvent.DismissStreamSheet) },
            onPlay = { url, referer, isHls ->
                onEvent(DownloadUiEvent.PlayStreamUrl(url, referer, isHls))
            },
        )
    }
}

@Composable
private fun DownloadHeaderBar(
    state: DownloadUiState,
    onEvent: (DownloadUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal(isTv)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.title_downloads),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!isTv) {
            AppIconButton(onClick = { onEvent(DownloadUiEvent.OpenLocalVideo) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_folder_open_24),
                    contentDescription = stringResource(R.string.open_local_video),
                    tint = colors.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
internal fun MultiDeleteHeaderBar(
    selectedCount: Int,
    selectedBytes: Long,
    isAllSelected: Boolean,
    onCancel: () -> Unit,
    onToggleAll: () -> Unit,
    onDelete: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val formattedSize = formatShortFileSize(context, selectedBytes)

    GlassSurface(
        shape = CloudStreamTheme.shapes.card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal(isTv)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            AppIconButton(onClick = onCancel) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_close_24),
                    contentDescription = stringResource(R.string.cancel),
                    tint = colors.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = if (selectedCount > 0) {
                    stringResource(R.string.delete_format).format(selectedCount, formattedSize)
                } else {
                    stringResource(R.string.downloads_delete_select)
                },
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            AppButton(
                text = stringResource(if (isAllSelected) R.string.deselect_all else R.string.select_all),
                onClick = onToggleAll,
                style = AppButtonStyle.Text,
            )

            if (selectedCount > 0) {
                AppButton(
                    text = stringResource(R.string.delete),
                    onClick = onDelete,
                    style = AppButtonStyle.Accent,
                )
            }
        }
    }
}

@Composable
private fun StorageGaugeCard(
    usedBytes: Long,
    availableBytes: Long,
    downloadBytes: Long,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current

    if (usedBytes <= 0L) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            shape = CloudStreamTheme.shapes.card,
        )
        return
    }

    val total = (usedBytes + availableBytes + downloadBytes).coerceAtLeast(1L).toFloat()
    val appFraction = (downloadBytes / total).coerceIn(0.02f, 1f)
    val usedFraction = (usedBytes / total).coerceIn(0.02f, 1f - appFraction)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(colors.onBackground.copy(alpha = 0.14f)),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(appFraction)
                            .background(colors.primary),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((usedFraction / (1f - appFraction).coerceAtLeast(0.01f)).coerceIn(0f, 1f))
                            .background(colors.onSurfaceVariant.copy(alpha = 0.55f)),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StorageLegendItem(
                    color = colors.primary,
                    label = stringResource(R.string.storage_size_format).format(
                        stringResource(R.string.app_storage),
                        formatShortFileSize(context, downloadBytes),
                    ),
                )
                StorageLegendItem(
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                    label = stringResource(R.string.storage_size_format).format(
                        stringResource(R.string.used_storage),
                        formatShortFileSize(context, usedBytes),
                    ),
                )
                StorageLegendItem(
                    color = colors.onBackground.copy(alpha = 0.14f),
                    label = stringResource(R.string.storage_size_format).format(
                        stringResource(R.string.free_storage),
                        formatShortFileSize(context, availableBytes),
                    ),
                )
            }
        }
    }
}

@Composable
private fun StorageLegendItem(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = CloudStreamTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DownloadHeaderCard(
    header: VisualDownloadCached.Header,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onEvent: (DownloadUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val isSeries = header.data.type.isEpisodeBased()
    val child = header.child
    val shape = CloudStreamTheme.shapes.card

    val downloadState = child?.let { VideoDownloadManager.downloadStatus[it.id] }
    val progress = if (header.totalBytes > 0L) {
        (header.currentBytes.toFloat() / header.totalBytes.toFloat()).coerceIn(0f, 1f)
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
                        onEvent(DownloadUiEvent.ToggleSelection(header.data.id, !isSelected))
                    } else if (isSeries) {
                        onEvent(DownloadUiEvent.OpenSeries(header))
                    } else {
                        onEvent(DownloadUiEvent.PlayEpisode(header))
                    }
                },
                onLongClick = {
                    onEvent(DownloadUiEvent.ToggleSelection(header.data.id, !isSelected))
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
                        onEvent(DownloadUiEvent.ToggleSelection(header.data.id, checked))
                    },
                    colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                )
            }

            AsyncImage(
                model = header.data.poster,
                contentDescription = header.data.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(if (isTv) 76.dp else 64.dp)
                    .aspectRatio(2f / 3f)
                    .clip(CloudStreamTheme.shapes.chip)
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.chip),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = header.data.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val metaText = buildList {
                    if (isSeries) {
                        add("${header.totalDownloads} eps")
                    }
                    if (header.totalBytes > 0L) {
                        add(formatShortFileSize(context, header.totalBytes))
                    }
                    if (header.currentOngoingDownloads > 0) {
                        add("${header.currentOngoingDownloads} active")
                    }
                }.joinToString(" · ")

                if (metaText.isNotBlank()) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                if (!isSeries && progress in 0.01f..0.99f) {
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
                if (isSeries) {
                    AppIconButton(onClick = { onEvent(DownloadUiEvent.OpenResult(header)) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_outline_info_24),
                            contentDescription = stringResource(R.string.home_more_info),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    when (downloadState) {
                        VideoDownloadManager.DownloadType.IsDownloading -> {
                            AppIconButton(onClick = { onEvent(DownloadUiEvent.PauseDownload(header)) }) {
                                Icon(
                                    painter = painterResource(R.drawable.download_icon_pause),
                                    contentDescription = stringResource(R.string.pause),
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        VideoDownloadManager.DownloadType.IsPaused -> {
                            AppIconButton(onClick = { onEvent(DownloadUiEvent.ResumeDownload(header)) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                                    contentDescription = stringResource(R.string.resume),
                                    tint = colors.warning,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        else -> {
                            AppIconButton(onClick = { onEvent(DownloadUiEvent.DeleteSingle(header)) }) {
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
}

@Composable
private fun StreamInputSheet(
    initialUrl: String,
    onDismiss: () -> Unit,
    onPlay: (url: String, referer: String, isHls: Boolean) -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    var referer by remember { mutableStateOf("") }
    var preventAutoHls by remember { mutableStateOf(false) }
    var isHls by remember(initialUrl) {
        mutableStateOf(
            runCatching { URI(initialUrl).path?.substringAfterLast(".")?.contains("m3u") == true }
                .getOrDefault(false),
        )
    }

    GlassModalSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.stream),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { next ->
                    url = next
                    if (!preventAutoHls) {
                        isHls = runCatching {
                            URI(next).path?.substringAfterLast(".")?.contains("m3u") == true
                        }.getOrDefault(false)
                    }
                },
                label = { Text(stringResource(R.string.stream)) },
                singleLine = true,
                shape = CloudStreamTheme.shapes.searchBar,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.onBackground,
                    unfocusedTextColor = colors.onBackground,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = referer,
                onValueChange = { referer = it },
                label = { Text("Referer (Optional)") },
                singleLine = true,
                shape = CloudStreamTheme.shapes.searchBar,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.onBackground,
                    unfocusedTextColor = colors.onBackground,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "HLS (.m3u8)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                )
                Switch(
                    checked = isHls,
                    onCheckedChange = {
                        preventAutoHls = true
                        isHls = it
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                AppButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismiss,
                    style = AppButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                )
                AppButton(
                    text = stringResource(R.string.action_open_play),
                    onClick = { onPlay(url.trim(), referer.trim(), isHls) },
                    style = AppButtonStyle.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
