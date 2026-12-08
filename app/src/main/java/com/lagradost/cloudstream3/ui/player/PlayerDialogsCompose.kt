package com.lagradost.cloudstream3.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular
import kotlin.math.roundToInt

data class TrackOption(
    val index: Int,
    val label: String,
)

data class SourceOption(
    val index: Int,
    val label: String,
    val quality: String? = null,
    val providerName: String? = null,
)

data class SubtitleGroupOption(
    val name: String,
    val variants: List<String>,
)

data class EpisodeOverlayOption(
    val index: Int,
    val title: String,
    val subtitle: String? = null,
    val seasonLabel: String? = null,
    val progress: Float? = null,
    val isCurrent: Boolean = false,
)

sealed interface PlayerDialogState {
    data class Speed(
        val currentSpeed: Float,
        val onSelectSpeed: (Float) -> Unit,
        val onDismiss: () -> Unit,
    ) : PlayerDialogState

    data class SubtitleOffset(
        val initialOffsetMs: Long,
        val onApply: (Long) -> Unit,
        val onReset: () -> Unit,
        val onDismiss: () -> Unit,
    ) : PlayerDialogState

    data class Tracks(
        val videoTracks: List<TrackOption>,
        val selectedVideoIndex: Int,
        val audioTracks: List<TrackOption>,
        val selectedAudioIndex: Int,
        val onApply: (videoIndex: Int, audioIndex: Int) -> Unit,
        val onDismiss: () -> Unit,
    ) : PlayerDialogState

    data class SourcesAndSubs(
        val showSources: Boolean,
        val showSubtitles: Boolean,
        val sources: List<SourceOption>,
        val selectedSourceIndex: Int,
        val hiddenLinksCountText: String?,
        val qualityProfileName: String,
        val subtitleGroups: List<SubtitleGroupOption>,
        val selectedGroupIndex: Int,
        val selectedVariantIndex: Int,
        val canOffsetSubtitles: Boolean,
        val encodingName: String,
        val hasOnlineSubs: Boolean,
        val onOpenQualityProfile: () -> Unit,
        val onCopySourceUrl: (Int) -> Unit,
        val onOpenSubtitleSync: () -> Unit,
        val onOpenEncoding: () -> Unit,
        val onOpenSubtitleSettings: () -> Unit,
        val onLoadFromFile: () -> Unit,
        val onSearchOnline: () -> Unit,
        val otherProvidersLoading: Boolean = false,
        val otherProvidersStatus: String? = null,
        val onLoadOtherProviders: (() -> Unit)? = null,
        val onApply: (sourceIndex: Int, groupIndex: Int, variantIndex: Int) -> Unit,
        val onDismiss: () -> Unit,
    ) : PlayerDialogState

    data class Episodes(
        val episodes: List<EpisodeOverlayOption>,
        val currentIndex: Int,
        val onSelectEpisode: (Int) -> Unit,
        val onDismiss: () -> Unit,
    ) : PlayerDialogState
}

@Composable
fun PlayerDialogHost(
    dialog: PlayerDialogState?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = dialog != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        if (dialog == null) return@AnimatedVisibility
        val colors = CloudStreamTheme.colors
        val onDismissCurrent = when (dialog) {
            is PlayerDialogState.Speed -> dialog.onDismiss
            is PlayerDialogState.SubtitleOffset -> dialog.onDismiss
            is PlayerDialogState.Tracks -> dialog.onDismiss
            is PlayerDialogState.SourcesAndSubs -> dialog.onDismiss
            is PlayerDialogState.Episodes -> dialog.onDismiss
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.playerScrim.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissCurrent,
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(10.dp),
        ) {
            if (dialog is PlayerDialogState.Episodes) {
                EpisodesGlassDrawer(
                    state = dialog,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    when (dialog) {
                        is PlayerDialogState.Speed -> SpeedGlassDialog(dialog)
                        is PlayerDialogState.SubtitleOffset -> SubtitleOffsetGlassDialog(dialog)
                        is PlayerDialogState.Tracks -> TracksGlassDialog(dialog)
                        is PlayerDialogState.SourcesAndSubs -> SourcesAndSubsGlassDialog(dialog)
                        is PlayerDialogState.Episodes -> Unit
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerCompactButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = CloudStreamTheme.colors
    val shape = CircleShape
    val onPrimaryTint = remember(colors.primary) {
        if (colors.primary.luminance() > 0.45f) Color(0xFF0D0E11) else Color.White
    }

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .then(
                if (primary) {
                    Modifier.background(
                        color = if (enabled) colors.primary else colors.primary.copy(alpha = 0.45f),
                        shape = shape,
                    )
                } else {
                    Modifier.glassSurface(shape = shape, alpha = 0.65f, borderAlpha = 0.16f)
                }
            )
            .tvFocus(shape = shape, focusedScale = 1.03f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) onPrimaryTint else colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PlayerCompactIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(shape)
            .glassSurface(shape = shape, alpha = 0.65f, borderAlpha = 0.16f)
            .tvFocus(shape = shape, focusedScale = 1.05f)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedGlassDialog(state: PlayerDialogState.Speed) {
    val colors = CloudStreamTheme.colors
    var speed by remember(state.currentSpeed) { mutableFloatStateOf(state.currentSpeed) }
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.88f,
        borderAlpha = 0.16f,
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .widthIn(min = 280.dp, max = 440.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.player_speed),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                )
                Text(
                    text = "${((speed * 100f).roundToInt() / 100f)}x",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GlassActionPill(
                    label = "-0.1x",
                    onClick = {
                        val next = (speed - 0.1f).coerceIn(0.1f, 2.0f)
                        speed = (next * 10f).roundToInt() / 10f
                        state.onSelectSpeed(speed)
                    },
                )
                Slider(
                    value = speed,
                    onValueChange = {
                        val snapped = (it * 20f).roundToInt() / 20f
                        speed = snapped.coerceIn(0.1f, 2.0f)
                        state.onSelectSpeed(speed)
                    },
                    valueRange = 0.1f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.onBackground.copy(alpha = 0.2f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp),
                )
                GlassActionPill(
                    label = "+0.1x",
                    onClick = {
                        val next = (speed + 0.1f).coerceIn(0.1f, 2.0f)
                        speed = (next * 10f).roundToInt() / 10f
                        state.onSelectSpeed(speed)
                    },
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { preset ->
                    val selected = kotlin.math.abs(speed - preset) < 0.02f
                    GlassActionPill(
                        label = "${preset}x",
                        selected = selected,
                        onClick = {
                            speed = preset
                            state.onSelectSpeed(preset)
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                PlayerCompactButton(
                    text = stringResource(R.string.ok),
                    primary = true,
                    onClick = state.onDismiss,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleOffsetGlassDialog(state: PlayerDialogState.SubtitleOffset) {
    val colors = CloudStreamTheme.colors
    var offsetText by remember(state.initialOffsetMs) { mutableStateOf(state.initialOffsetMs.toString()) }
    val parsedOffset = offsetText.toLongOrNull() ?: 0L

    val hintText = when {
        parsedOffset > 0L -> stringResource(R.string.subtitle_offset_extra_hint_before_format, parsedOffset)
        parsedOffset < 0L -> stringResource(R.string.subtitle_offset_extra_hint_later_format, -parsedOffset)
        else -> stringResource(R.string.subtitle_offset_extra_hint_none_format)
    }

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.88f,
        borderAlpha = 0.16f,
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .widthIn(min = 280.dp, max = 460.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.subtitle_offset),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(CloudStreamTheme.shapes.squircle)
                    .glassSurface(shape = CloudStreamTheme.shapes.squircle, alpha = 0.65f, borderAlpha = 0.16f)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (offsetText.isEmpty()) {
                    Text(
                        text = stringResource(R.string.subtitle_offset_hint),
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = offsetText,
                    onValueChange = { next ->
                        if (next.isEmpty() || next == "-" || next.toLongOrNull() != null) {
                            offsetText = next
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = colors.onBackground,
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(
                text = hintText,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(-1000L to "-1.0s", -500L to "-0.5s", -100L to "-100ms", 100L to "+100ms", 500L to "+0.5s", 1000L to "+1.0s")
                    .forEach { (delta, label) ->
                        GlassActionPill(
                            label = label,
                            onClick = { offsetText = (parsedOffset + delta).toString() },
                        )
                    }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            ) {
                PlayerCompactButton(
                    text = stringResource(R.string.reset_btn),
                    primary = false,
                    onClick = state.onReset,
                )
                PlayerCompactButton(
                    text = stringResource(R.string.cancel),
                    primary = false,
                    onClick = state.onDismiss,
                )
                PlayerCompactButton(
                    text = stringResource(R.string.sort_apply),
                    primary = true,
                    onClick = { state.onApply(parsedOffset) },
                )
            }
        }
    }
}

@Composable
private fun TracksGlassDialog(state: PlayerDialogState.Tracks) {
    val colors = CloudStreamTheme.colors
    var selectedVideo by remember(state.selectedVideoIndex) { mutableIntStateOf(state.selectedVideoIndex) }
    var selectedAudio by remember(state.selectedAudioIndex) { mutableIntStateOf(state.selectedAudioIndex) }

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.88f,
        borderAlpha = 0.16f,
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(min = 300.dp, max = 680.dp)
            .fillMaxHeight(0.88f),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            val twoColumn = maxWidth >= 480.dp && state.videoTracks.isNotEmpty() && state.audioTracks.isNotEmpty()

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.tracks),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                )

                if (twoColumn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            item(key = "video_header") {
                                Text(
                                    text = stringResource(R.string.video_tracks),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            itemsIndexed(state.videoTracks, key = { idx, _ -> "v_$idx" }) { idx, track ->
                                GlassOptionRow(
                                    label = track.label,
                                    selected = idx == selectedVideo,
                                    onClick = { selectedVideo = idx },
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            item(key = "audio_header") {
                                Text(
                                    text = stringResource(R.string.audio_tracks),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            itemsIndexed(state.audioTracks, key = { idx, _ -> "a_$idx" }) { idx, track ->
                                GlassOptionRow(
                                    label = track.label,
                                    selected = idx == selectedAudio,
                                    onClick = { selectedAudio = idx },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (state.videoTracks.isNotEmpty()) {
                            item(key = "video_header") {
                                Text(
                                    text = stringResource(R.string.video_tracks),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            itemsIndexed(state.videoTracks, key = { idx, _ -> "v_$idx" }) { idx, track ->
                                GlassOptionRow(
                                    label = track.label,
                                    selected = idx == selectedVideo,
                                    onClick = { selectedVideo = idx },
                                )
                            }
                        }
                        if (state.audioTracks.isNotEmpty()) {
                            item(key = "audio_header") {
                                Text(
                                    text = stringResource(R.string.audio_tracks),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )
                            }
                            itemsIndexed(state.audioTracks, key = { idx, _ -> "a_$idx" }) { idx, track ->
                                GlassOptionRow(
                                    label = track.label,
                                    selected = idx == selectedAudio,
                                    onClick = { selectedAudio = idx },
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                ) {
                    PlayerCompactButton(
                        text = stringResource(R.string.cancel),
                        primary = false,
                        onClick = state.onDismiss,
                    )
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_apply),
                        primary = true,
                        onClick = { state.onApply(selectedVideo, selectedAudio) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SourcesAndSubsGlassDialog(state: PlayerDialogState.SourcesAndSubs) {
    val colors = CloudStreamTheme.colors
    var selectedSource by remember(state.selectedSourceIndex, state.sources) {
        mutableIntStateOf(state.selectedSourceIndex)
    }
    var selectedGroup by remember(state.selectedGroupIndex, state.subtitleGroups) {
        mutableIntStateOf(state.selectedGroupIndex)
    }
    var selectedVariant by remember(state.selectedVariantIndex, state.subtitleGroups) {
        mutableIntStateOf(state.selectedVariantIndex)
    }

    val activeVariants = remember(selectedGroup, state.subtitleGroups) {
        if (selectedGroup <= 0) emptyList()
        else state.subtitleGroups.getOrNull(selectedGroup - 1)?.variants.orEmpty()
    }
    val sourcesListState = rememberLazyListState()
    val subsListState = rememberLazyListState()

    val providerCounts = remember(state.sources) {
        state.sources.mapNotNull { it.providerName?.takeIf { p -> p.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
    }
    val providerNames = remember(providerCounts) { providerCounts.keys.toList() }
    var selectedProvider by remember { mutableStateOf<String?>(null) }
    val activeProvider = if (selectedProvider != null && selectedProvider in providerNames) selectedProvider else null
    val displayedSources = remember(state.sources, activeProvider) {
        if (activeProvider == null) state.sources
        else state.sources.filter { it.providerName == activeProvider }
    }

    LaunchedEffect(state.selectedSourceIndex) {
        if (state.showSources && state.selectedSourceIndex in state.sources.indices) {
            sourcesListState.scrollToItem(state.selectedSourceIndex)
        }
    }
    LaunchedEffect(state.selectedGroupIndex) {
        if (state.showSubtitles && state.selectedGroupIndex > 0) {
            subsListState.scrollToItem(state.selectedGroupIndex)
        }
    }

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.80f,
        borderAlpha = 0.16f,
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .widthIn(min = 300.dp, max = 860.dp)
            .fillMaxHeight(0.92f),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
        ) {
            val isWide = maxWidth >= 480.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Pinned Header (never scrolls off-screen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            state.showSources && !state.showSubtitles -> stringResource(R.string.video_source)
                            !state.showSources && state.showSubtitles -> stringResource(R.string.player_subtitles_settings)
                            else -> stringResource(R.string.video_source)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.showSources && state.onLoadOtherProviders != null) {
                        GlassActionPill(
                            label = if (state.otherProvidersLoading) "Searching…" else "Other providers",
                            onClick = {
                                if (!state.otherProvidersLoading) {
                                    state.onLoadOtherProviders.invoke()
                                }
                            },
                        )
                    }
                    if (state.showSources && state.sources.isNotEmpty()) {
                        GlassActionPill(
                            label = state.qualityProfileName,
                            onClick = state.onOpenQualityProfile,
                        )
                    }
                    if (state.showSubtitles) {
                        if (state.canOffsetSubtitles) {
                            GlassActionPill(
                                label = stringResource(R.string.subtitle_offset),
                                onClick = state.onOpenSubtitleSync,
                            )
                        }
                        GlassActionPill(
                            label = state.encodingName,
                            onClick = state.onOpenEncoding,
                        )
                        PlayerCompactIconButton(onClick = state.onOpenSubtitleSettings) {
                            Icon(
                                painter = painterResource(R.drawable.settings_icon_outline),
                                contentDescription = stringResource(R.string.subtitles_settings),
                                tint = colors.onBackground,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Body
                if (state.showSources && !state.otherProvidersStatus.isNullOrBlank()) {
                    Text(
                        text = state.otherProvidersStatus,
                        fontSize = 11.sp,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (state.showSources && !state.showSubtitles && isWide && providerNames.size >= 2) {
                    // TV & Landscape Split-Pane: Providers on left, dense Sources on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.28f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            item(key = "prov_all") {
                                GlassOptionRow(
                                    label = "All",
                                    badge = state.sources.size.toString(),
                                    selected = activeProvider == null,
                                    onClick = { selectedProvider = null },
                                )
                            }
                            items(providerNames, key = { "prov_$it" }) { prov ->
                                GlassOptionRow(
                                    label = prov,
                                    badge = (providerCounts[prov] ?: 0).toString(),
                                    selected = activeProvider == prov,
                                    onClick = { selectedProvider = prov },
                                )
                            }
                        }

                        LazyColumn(
                            state = sourcesListState,
                            modifier = Modifier
                                .weight(0.72f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            items(displayedSources, key = { "src_${it.index}" }) { source ->
                                val rowLabel = if (activeProvider == null && !source.providerName.isNullOrBlank()) {
                                    "${source.providerName} · ${source.label}"
                                } else {
                                    source.label
                                }
                                GlassOptionRow(
                                    label = rowLabel,
                                    badge = source.quality?.takeIf { it.isNotBlank() },
                                    selected = source.index == selectedSource,
                                    onClick = { selectedSource = source.index },
                                    onLongClick = { state.onCopySourceUrl(source.index) },
                                )
                            }

                            state.hiddenLinksCountText?.let { hidden ->
                                item(key = "hidden_links") {
                                    Text(
                                        text = hidden,
                                        fontSize = 11.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                } else if (state.showSubtitles && !state.showSources && isWide && activeVariants.size >= 2) {
                    // Two-column landscape Subtitles picker: Languages on left, Variants on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LazyColumn(
                            state = subsListState,
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            item(key = "sub_none") {
                                GlassOptionRow(
                                    label = stringResource(R.string.no_subtitles),
                                    selected = selectedGroup <= 0,
                                    onClick = {
                                        selectedGroup = 0
                                        selectedVariant = 0
                                    },
                                )
                            }
                            itemsIndexed(state.subtitleGroups, key = { idx, _ -> "sub_grp_$idx" }) { idx, grp ->
                                val groupIdx = idx + 1
                                GlassOptionRow(
                                    label = grp.name,
                                    selected = selectedGroup == groupIdx,
                                    onClick = {
                                        if (selectedGroup != groupIdx) {
                                            selectedGroup = groupIdx
                                            selectedVariant =
                                                if (groupIdx == state.selectedGroupIndex) state.selectedVariantIndex else 0
                                        }
                                    },
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.65f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            itemsIndexed(activeVariants, key = { vIdx, _ -> "var_$vIdx" }) { vIdx, vLabel ->
                                GlassOptionRow(
                                    label = vLabel,
                                    selected = vIdx == selectedVariant,
                                    onClick = { selectedVariant = vIdx },
                                )
                            }
                        }
                    }
                } else {
                    if (state.showSources && !state.showSubtitles && providerNames.size >= 2) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            item(key = "prov_chip_all") {
                                GlassActionPill(
                                    label = "All (${state.sources.size})",
                                    onClick = { selectedProvider = null },
                                )
                            }
                            items(providerNames, key = { "prov_chip_$it" }) { prov ->
                                GlassActionPill(
                                    label = "$prov (${providerCounts[prov] ?: 0})",
                                    onClick = { selectedProvider = prov },
                                )
                            }
                        }
                    }
                    LazyColumn(
                        state = if (state.showSources && !state.showSubtitles) sourcesListState else subsListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (state.showSources && displayedSources.isNotEmpty()) {
                            items(displayedSources, key = { "src_${it.index}" }) { source ->
                                val rowLabel = if (activeProvider == null && providerNames.size >= 2 && !source.providerName.isNullOrBlank()) {
                                    "${source.providerName} · ${source.label}"
                                } else {
                                    source.label
                                }
                                GlassOptionRow(
                                    label = rowLabel,
                                    badge = source.quality?.takeIf { it.isNotBlank() },
                                    selected = source.index == selectedSource,
                                    onClick = { selectedSource = source.index },
                                    onLongClick = { state.onCopySourceUrl(source.index) },
                                )
                            }

                            state.hiddenLinksCountText?.let { hidden ->
                                item(key = "hidden_links") {
                                    Text(
                                        text = hidden,
                                        fontSize = 11.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }

                        if (state.showSubtitles) {
                            if (state.showSources) {
                                item(key = "subs_divider_label") {
                                    Text(
                                        text = stringResource(R.string.player_subtitles_settings),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                    )
                                }
                            }

                            item(key = "sub_none") {
                                GlassOptionRow(
                                    label = stringResource(R.string.no_subtitles),
                                    selected = selectedGroup <= 0,
                                    onClick = {
                                        selectedGroup = 0
                                        selectedVariant = 0
                                    },
                                )
                            }

                            if (state.subtitleGroups.isEmpty()) {
                                item(key = "sub_empty_hint") {
                                    Text(
                                        text = stringResource(R.string.no_subtitles),
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                            } else {
                                itemsIndexed(state.subtitleGroups, key = { idx, _ -> "sub_grp_$idx" }) { idx, grp ->
                                    val groupIdx = idx + 1
                                    GlassOptionRow(
                                        label = grp.name,
                                        selected = selectedGroup == groupIdx,
                                        onClick = {
                                            if (selectedGroup != groupIdx) {
                                                selectedGroup = groupIdx
                                                selectedVariant =
                                                    if (groupIdx == state.selectedGroupIndex) state.selectedVariantIndex else 0
                                            }
                                        },
                                    )
                                }
                            }

                            if (activeVariants.size >= 2) {
                                item(key = "sub_variants_header") {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        activeVariants.forEachIndexed { vIdx, vLabel ->
                                            GlassActionPill(
                                                label = vLabel,
                                                selected = vIdx == selectedVariant,
                                                onClick = { selectedVariant = vIdx },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.showSources && !state.showSubtitles) {
                    val selectedOption = state.sources.firstOrNull { it.index == selectedSource }
                    if (selectedOption != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CloudStreamTheme.shapes.squircle)
                                .background(colors.surfaceContainer.copy(alpha = 0.6f))
                                .border(1.dp, colors.border, CloudStreamTheme.shapes.squircle)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val prefix = selectedOption.providerName?.takeIf { it.isNotBlank() }?.let { "[$it] " } ?: ""
                            Text(
                                text = "$prefix${selectedOption.label}",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            selectedOption.quality?.takeIf { it.isNotBlank() }?.let { q ->
                                Text(
                                    text = q,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }

                // Pinned Footer (always accessible)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.showSubtitles) {
                        GlassActionPill(
                            label = stringResource(R.string.player_load_subtitles),
                            onClick = state.onLoadFromFile,
                        )
                        if (state.hasOnlineSubs) {
                            GlassActionPill(
                                label = stringResource(R.string.player_load_subtitles_online),
                                onClick = state.onSearchOnline,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    PlayerCompactButton(
                        text = stringResource(R.string.cancel),
                        primary = false,
                        onClick = state.onDismiss,
                    )
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_apply),
                        primary = true,
                        onClick = { state.onApply(selectedSource, selectedGroup, selectedVariant) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodesGlassDrawer(
    state: PlayerDialogState.Episodes,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    val listState = rememberLazyListState()

    LaunchedEffect(state.currentIndex) {
        if (state.currentIndex in state.episodes.indices) {
            listState.scrollToItem(state.currentIndex)
        }
    }

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.90f,
        borderAlpha = 0.16f,
        modifier = modifier
            .widthIn(min = 260.dp, max = 360.dp)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.episodes),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                )
                PlayerCompactIconButton(onClick = state.onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_close_24),
                        contentDescription = stringResource(R.string.sort_close),
                        tint = colors.onBackground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(state.episodes, key = { idx, _ -> "ep_$idx" }) { idx, ep ->
                    val shape = CloudStreamTheme.shapes.squircle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                if (ep.isCurrent) colors.primary.copy(alpha = 0.22f)
                                else colors.surfaceContainer.copy(alpha = 0.65f),
                                shape = shape,
                            )
                            .border(
                                width = 1.dp,
                                color = if (ep.isCurrent) colors.primary else colors.border,
                                shape = shape,
                            )
                            .tvFocus(shape = shape, focusedScale = 1.02f)
                            .clickable { state.onSelectEpisode(idx) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        ep.seasonLabel?.let { season ->
                            Text(
                                text = season,
                                fontSize = 10.sp,
                                color = colors.primary,
                            )
                        }
                        Text(
                            text = ep.title,
                            fontSize = 13.sp,
                            fontWeight = if (ep.isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = colors.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        ep.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                            Text(
                                text = sub,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ep.progress?.takeIf { it > 0f }?.let { prog ->
                            LinearProgressIndicator(
                                progress = { prog.coerceIn(0f, 1f) },
                                color = colors.primary,
                                trackColor = colors.onBackground.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CloudStreamTheme.shapes.pill),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    badge: String? = null,
) {
    val colors = CloudStreamTheme.colors
    val shapes = CloudStreamTheme.shapes

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clip(shapes.squircle)
            .background(
                color = if (selected) colors.primary.copy(alpha = 0.22f)
                else colors.surfaceContainer.copy(alpha = 0.55f),
                shape = shapes.squircle,
            )
            .border(
                width = 1.dp,
                color = if (selected) colors.primary else colors.border,
                shape = shapes.squircle,
            )
            .tvFocus(shape = shapes.squircle, focusedScale = 1.02f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = colors.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!badge.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(colors.primary.copy(alpha = 0.16f), shapes.pill)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badge,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    maxLines = 1,
                )
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                painter = painterResource(R.drawable.ic_baseline_check_24),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun GlassActionPill(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val pillShape = CloudStreamTheme.shapes.pill
    val onPrimaryTint = remember(colors.primary) {
        if (colors.primary.luminance() > 0.45f) Color(0xFF0D0E11) else Color.White
    }

    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(pillShape)
            .then(
                if (selected) {
                    Modifier
                        .background(colors.primary, pillShape)
                        .border(1.dp, colors.primary, pillShape)
                } else {
                    Modifier.glassSurface(shape = pillShape, alpha = 0.72f, borderAlpha = 0.16f)
                }
            )
            .tvFocus(shape = pillShape, focusedScale = 1.04f)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) onPrimaryTint else colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
