package com.lagradost.cloudstream3.ui.player

import android.widget.TextClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular
import kotlin.math.roundToInt

@Immutable
data class PlayerOverlayUiState(
    val isControlsVisible: Boolean = true,
    val isLocked: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isLive: Boolean = false,
    val title: String = "",
    val episodeLabel: String? = null,
    val resolutionLabel: String? = null,
    val currentTimeMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val seekStepSeconds: Int = 10,
    val playbackSpeed: Float = 1.0f,
    val hasNextEpisode: Boolean = false,
    val hasPrevEpisode: Boolean = false,
    val hasEpisodesList: Boolean = false,
    val hasSubtitles: Boolean = true,
    val hasAudioTracks: Boolean = true,
    val hasCast: Boolean = false,
    val isTvClockVisible: Boolean = false,
    val skipChapterLabel: String? = null,
    val seekDeltaText: String? = null,
    val brightnessPercent: Int? = null,
    val volumePercent: Int? = null,
    val resizeModeLabel: String? = null,
    val fillerLabel: String? = null,
    val isOffline: Boolean = false,
    val hasSubtitleOffset: Boolean = false,
    val hasRotate: Boolean = true,
    val hasCompressor: Boolean = true,
    val hasSkipOp: Boolean = true,
    val isSkipOpVisible: Boolean = false,
)

sealed interface PlayerOverlayUiEvent {
    data object Back : PlayerOverlayUiEvent
    data object TogglePlayPause : PlayerOverlayUiEvent
    data object SeekBackward : PlayerOverlayUiEvent
    data object SeekForward : PlayerOverlayUiEvent
    data object NextEpisode : PlayerOverlayUiEvent
    data object PrevEpisode : PlayerOverlayUiEvent
    data class SeekTo(val positionMs: Long) : PlayerOverlayUiEvent
    data object ToggleLock : PlayerOverlayUiEvent
    data object OpenQualitySources : PlayerOverlayUiEvent
    data object OpenSubtitles : PlayerOverlayUiEvent
    data object OpenAudioTracks : PlayerOverlayUiEvent
    data object OpenPlaybackSpeed : PlayerOverlayUiEvent
    data object CycleResize : PlayerOverlayUiEvent
    data object OpenEpisodes : PlayerOverlayUiEvent
    data object OpenCast : PlayerOverlayUiEvent
    data object OpenSettings : PlayerOverlayUiEvent
    data object SkipChapter : PlayerOverlayUiEvent
    data object ToggleControls : PlayerOverlayUiEvent
    data object Rotate : PlayerOverlayUiEvent
    data object OpenSubtitleOffset : PlayerOverlayUiEvent
    data object OpenCompressor : PlayerOverlayUiEvent
    data object SkipOp : PlayerOverlayUiEvent
}

@Composable
fun PlayerOverlayScreen(
    state: PlayerOverlayUiState,
    onEvent: (PlayerOverlayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    activeDialog: PlayerDialogState? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val playPauseFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isControlsVisible, isTv, state.isLocked) {
        if (isTv && state.isControlsVisible && !state.isLocked) {
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    // Root Box does not consume pointer events so PlayerGestureHelper handles empty-area gestures.
    Box(modifier = modifier.fillMaxSize()) {
        // Main OSD (when unlocked and visible)
        AnimatedVisibility(
            visible = state.isControlsVisible && !state.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top 96dp scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(colors.playerScrim, Color.Transparent),
                            ),
                        ),
                )

                // Bottom 96dp+ scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, colors.playerScrim),
                            ),
                        ),
                )

                PlayerTopBar(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                PlayerCenterControls(
                    state = state,
                    onEvent = onEvent,
                    playPauseFocusRequester = playPauseFocusRequester,
                    modifier = Modifier.align(Alignment.Center),
                )

                PlayerBottomBar(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        // Minimal Locked-State Unlock Pill
        AnimatedVisibility(
            visible = state.isLocked && state.isControlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = spacing.xl),
        ) {
            AppButton(
                text = "Unlock",
                onClick = { onEvent(PlayerOverlayUiEvent.ToggleLock) },
                style = AppButtonStyle.Secondary,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.video_locked),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }

        // Skip Chapter Floating Pill (e.g. Skip Intro)
        AnimatedVisibility(
            visible = !state.skipChapterLabel.isNullOrBlank() && !state.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = spacing.screenHorizontal(isTv),
                    bottom = if (state.isControlsVisible) 136.dp else spacing.xl,
                ),
        ) {
            state.skipChapterLabel?.let { label ->
                AppButton(
                    text = label,
                    onClick = { onEvent(PlayerOverlayUiEvent.SkipChapter) },
                    style = AppButtonStyle.Primary,
                )
            }
        }

        // Gesture HUD: Brightness
        state.brightnessPercent?.let { pct ->
            GestureHudPill(
                iconRes = R.drawable.ic_baseline_brightness_6_24,
                label = "$pct%",
                progress = pct / 100f,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = spacing.screenHorizontal(isTv)),
            )
        }

        // Gesture HUD: Volume
        state.volumePercent?.let { pct ->
            GestureHudPill(
                iconRes = if (pct == 0) {
                    R.drawable.ic_baseline_volume_mute_24
                } else {
                    R.drawable.ic_baseline_volume_up_24
                },
                label = "$pct%",
                progress = pct / 100f,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = spacing.screenHorizontal(isTv)),
            )
        }

        // Gesture HUD: Seek Delta
        state.seekDeltaText?.let { delta ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp)
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(colors.playerScrim)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.pill)
                    .padding(horizontal = spacing.md, vertical = spacing.xs),
            ) {
                Text(
                    text = delta,
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = Color.White,
                )
            }
        }

        // Translucent frosted-glass sub-dialogs & episodes drawer
        PlayerDialogHost(dialog = activeDialog)

        // Contextual "Up Next" countdown card: ONLY visible in the final 35s of an episode
        UpNextCountdownOverlay(
            state = state,
            activeDialog = activeDialog,
            onPlayNext = { onEvent(PlayerOverlayUiEvent.NextEpisode) },
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

@Composable
private fun PlayerTopBar(
    state: PlayerOverlayUiState,
    onEvent: (PlayerOverlayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = spacing.screenHorizontal(isTv),
                vertical = if (isTv) spacing.tvOverscanVertical else spacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        AppIconButton(
            onClick = { onEvent(PlayerOverlayUiEvent.Back) },
            contentColor = Color.White,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                contentDescription = stringResource(R.string.cancel),
                modifier = Modifier.size(24.dp),
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            if (!state.episodeLabel.isNullOrBlank()) {
                Text(
                    text = state.episodeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (!state.resolutionLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CloudStreamTheme.shapes.badge)
                        .background(colors.surfaceVariant.copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = state.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            if (state.hasEpisodesList) {
                AppIconButton(
                    onClick = { onEvent(PlayerOverlayUiEvent.OpenEpisodes) },
                    contentColor = Color.White,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_playlist_play_24),
                        contentDescription = stringResource(R.string.episodes),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            AppIconButton(
                onClick = { onEvent(PlayerOverlayUiEvent.CycleResize) },
                contentColor = Color.White,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_aspect_ratio_24),
                    contentDescription = state.resizeModeLabel,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (state.hasCast) {
                AppIconButton(
                    onClick = { onEvent(PlayerOverlayUiEvent.OpenCast) },
                    contentColor = Color.White,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.cast),
                        contentDescription = "Cast",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (!isTv) {
                AppIconButton(
                    onClick = { onEvent(PlayerOverlayUiEvent.ToggleLock) },
                    contentColor = Color.White,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.video_unlocked),
                        contentDescription = "Lock",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (isTv && state.isTvClockVisible) {
                val clockColor = Color.White.toArgb()
                AndroidView(
                    factory = { ctx ->
                        TextClock(ctx).apply {
                            textSize = 15f
                            setTextColor(clockColor)
                        }
                    },
                    modifier = Modifier.padding(start = spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun PlayerCenterControls(
    state: PlayerOverlayUiState,
    onEvent: (PlayerOverlayUiEvent) -> Unit,
    playPauseFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isTv) spacing.xl else spacing.lg),
    ) {
        if (state.hasPrevEpisode) {
            AppIconButton(
                onClick = { onEvent(PlayerOverlayUiEvent.PrevEpisode) },
                containerColor = colors.playerScrim.copy(alpha = 0.6f),
                contentColor = Color.White,
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_skip_previous_24),
                    contentDescription = "Previous",
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        AppIconButton(
            onClick = { onEvent(PlayerOverlayUiEvent.SeekBackward) },
            containerColor = colors.playerScrim.copy(alpha = 0.6f),
            contentColor = Color.White,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.netflix_skip_back),
                contentDescription = "-${state.seekStepSeconds}s",
                modifier = Modifier.size(28.dp),
            )
        }

        if (state.isBuffering) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.playerScrim.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp),
                )
            }
        } else {
            AppIconButton(
                onClick = { onEvent(PlayerOverlayUiEvent.TogglePlayPause) },
                containerColor = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
                modifier = Modifier
                    .size(64.dp)
                    .focusRequester(playPauseFocusRequester),
            ) {
                Icon(
                    painter = painterResource(
                        if (state.isPlaying) {
                            R.drawable.netflix_pause
                        } else {
                            R.drawable.netflix_play
                        },
                    ),
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        AppIconButton(
            onClick = { onEvent(PlayerOverlayUiEvent.SeekForward) },
            containerColor = colors.playerScrim.copy(alpha = 0.6f),
            contentColor = Color.White,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.netflix_skip_forward),
                contentDescription = "+${state.seekStepSeconds}s",
                modifier = Modifier.size(28.dp),
            )
        }

        if (state.hasNextEpisode) {
            AppIconButton(
                onClick = { onEvent(PlayerOverlayUiEvent.NextEpisode) },
                containerColor = colors.playerScrim.copy(alpha = 0.6f),
                contentColor = Color.White,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_skip_next_24),
                    contentDescription = "Next",
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerBottomBar(
    state: PlayerOverlayUiState,
    onEvent: (PlayerOverlayUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                horizontal = spacing.screenHorizontal(isTv),
                vertical = if (isTv) spacing.tvOverscanVertical else spacing.sm,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (state.title.isNotBlank() || !state.fillerLabel.isNullOrBlank() || state.isOffline) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (state.title.isNotBlank()) {
                    Text(
                        text = state.title,
                        style = (if (isTv) {
                            MaterialTheme.typography.headlineMedium
                        } else {
                            MaterialTheme.typography.titleMedium
                        }).copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (!state.fillerLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(CloudStreamTheme.shapes.badge)
                            .background(colors.ongoing.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = state.fillerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
                if (state.isOffline) {
                    Box(
                        modifier = Modifier
                            .clip(CloudStreamTheme.shapes.badge)
                            .background(colors.success.copy(alpha = 0.25f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "Offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.success,
                        )
                    }
                }
            }
        }

        // Timestamps + Seekbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            if (state.isLive) {
                Box(
                    modifier = Modifier
                        .clip(CloudStreamTheme.shapes.badge)
                        .background(colors.ongoing)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            } else {
                Text(
                    text = formatDurationMs(state.currentTimeMs),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color.White,
                )
            }

            PlayerSeekBar(
                positionMs = state.currentTimeMs,
                bufferedMs = state.bufferedMs,
                durationMs = state.durationMs,
                seekStepSeconds = state.seekStepSeconds,
                onSeekTo = { onEvent(PlayerOverlayUiEvent.SeekTo(it)) },
                modifier = Modifier.weight(1f),
            )

            if (!state.isLive) {
                Text(
                    text = formatDurationMs(state.durationMs),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }

        // Quick-Action Pills: Sources, Subtitles, Tracks, Speed, Episodes, Resize, Sub Offset, Compressor, Rotate, Skip OP
        LazyRow(
            contentPadding = PaddingValues(0.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "sources") {
                OsdActionPill(
                    iconRes = R.drawable.ic_baseline_tune_24,
                    label = "Sources",
                    onClick = { onEvent(PlayerOverlayUiEvent.OpenQualitySources) },
                )
            }

            if (state.hasSubtitles) {
                item(key = "subtitles") {
                    OsdActionPill(
                        iconRes = R.drawable.ic_baseline_subtitles_24,
                        label = stringResource(R.string.pick_subtitle),
                        onClick = { onEvent(PlayerOverlayUiEvent.OpenSubtitles) },
                    )
                }
            }

            if (state.hasAudioTracks) {
                item(key = "tracks") {
                    OsdActionPill(
                        iconRes = R.drawable.ic_baseline_equalizer_24,
                        label = stringResource(R.string.tracks),
                        onClick = { onEvent(PlayerOverlayUiEvent.OpenAudioTracks) },
                    )
                }
            }

            item(key = "speed") {
                val speedText = if (state.playbackSpeed == 1.0f) {
                    "1x"
                } else {
                    "${state.playbackSpeed}x"
                }
                OsdActionPill(
                    iconRes = R.drawable.ic_baseline_speed_24,
                    label = speedText,
                    onClick = { onEvent(PlayerOverlayUiEvent.OpenPlaybackSpeed) },
                )
            }

            item(key = "resize") {
                OsdActionPill(
                    iconRes = R.drawable.ic_baseline_aspect_ratio_24,
                    label = state.resizeModeLabel ?: stringResource(R.string.video_aspect_ratio_resize),
                    onClick = { onEvent(PlayerOverlayUiEvent.CycleResize) },
                )
            }

            if (state.hasCompressor) {
                item(key = "compressor") {
                    OsdActionPill(
                        iconRes = R.drawable.ic_compressor_24,
                        label = stringResource(R.string.compressor),
                        onClick = { onEvent(PlayerOverlayUiEvent.OpenCompressor) },
                    )
                }
            }

            if (!isTv && state.hasRotate) {
                item(key = "rotate") {
                    OsdActionPill(
                        iconRes = R.drawable.screen_rotation,
                        label = stringResource(R.string.rotate_video),
                        onClick = { onEvent(PlayerOverlayUiEvent.Rotate) },
                    )
                }
            }

            if (state.isSkipOpVisible) {
                item(key = "skip_op") {
                    OsdActionPill(
                        iconRes = R.drawable.ic_baseline_fast_forward_24,
                        label = stringResource(R.string.video_skip_op),
                        onClick = { onEvent(PlayerOverlayUiEvent.SkipOp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    seekStepSeconds: Int,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val trackHeight by animateDpAsState(
        targetValue = if (isFocused || isDragging) 8.dp else 4.dp,
        label = "seekbarTrackHeight",
    )

    BoxWithConstraints(
        modifier = modifier
            .height(28.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val stepMs = seekStepSeconds * 1000L
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            onSeekTo((positionMs - stepMs).coerceAtLeast(0L))
                            true
                        }

                        Key.DirectionRight -> {
                            onSeekTo((positionMs + stepMs).coerceAtMost(safeDuration))
                            true
                        }

                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekTo((fraction * safeDuration).toLong())
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeekTo((dragFraction * safeDuration).toLong())
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val thumbRadiusPx = with(density) { 7.dp.toPx() }

        // Background track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CloudStreamTheme.shapes.pill)
                .background(Color.White.copy(alpha = 0.24f)),
        ) {
            // Buffered segment
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(bufferedFraction)
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(Color.White.copy(alpha = 0.42f)),
            )

            // Active segment
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(currentFraction)
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(colors.primary),
            )
        }

        // Thumb
        val thumbSize = if (isFocused || isDragging) 16.dp else 12.dp
        val thumbX = ((widthPx * currentFraction) - thumbRadiusPx)
            .coerceIn(0f, (widthPx - thumbRadiusPx * 2).coerceAtLeast(0f))
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbX.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(Color.White)
                .then(
                    if (isFocused) {
                        Modifier.border(2.dp, colors.primary, CircleShape)
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Composable
private fun OsdActionPill(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val shape = CloudStreamTheme.shapes.pill

    Row(
        modifier = Modifier
            .height(if (isTv) 38.dp else 34.dp)
            .tvFocus(
                shape = shape,
                focusedScale = if (isTv) 1.04f else 1.01f,
            )
            .clip(shape)
            .background(colors.playerScrim.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun GestureHudPill(
    iconRes: Int,
    label: String,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = modifier
            .clip(CloudStreamTheme.shapes.dialog)
            .background(colors.playerScrim)
            .border(1.dp, colors.border, CloudStreamTheme.shapes.dialog)
            .padding(horizontal = spacing.sm, vertical = spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(80.dp)
                .clip(CloudStreamTheme.shapes.pill)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(progress.coerceIn(0f, 1f))
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(colors.primary),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = Color.White,
        )
    }
}

@Composable
private fun UpNextCountdownOverlay(
    state: PlayerOverlayUiState,
    activeDialog: PlayerDialogState?,
    onPlayNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dismissed by remember(state.title, state.episodeLabel) { mutableStateOf(false) }
    val remainingMs = (state.durationMs - state.currentTimeMs).coerceAtLeast(0L)
    val shouldShow = state.hasNextEpisode &&
        !state.isLive &&
        !state.isLocked &&
        activeDialog == null &&
        !dismissed &&
        state.durationMs > 90_000L &&
        remainingMs in 1_000L..35_000L

    AnimatedVisibility(
        visible = shouldShow,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                end = 16.dp,
                bottom = if (state.isControlsVisible) 130.dp else 20.dp,
            ),
    ) {
        val remainingSec = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
        Row(
            modifier = Modifier
                .clip(CloudStreamTheme.shapes.pill)
                .background(Color(0xD916181E), CloudStreamTheme.shapes.pill)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CloudStreamTheme.shapes.pill)
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Up Next in ${remainingSec}s",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = Color.White,
            )
            PlayerCompactButton(
                text = stringResource(R.string.next_episode),
                primary = true,
                onClick = onPlayNext,
            )
            PlayerCompactIconButton(
                onClick = { dismissed = true },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_close_24),
                    contentDescription = stringResource(R.string.cancel),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
