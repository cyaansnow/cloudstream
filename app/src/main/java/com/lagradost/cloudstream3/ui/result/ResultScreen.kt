package com.lagradost.cloudstream3.ui.result

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.lagradost.cloudstream3.ActorData
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.utils.AppContextUtils.html
import com.lagradost.cloudstream3.utils.UIHelper
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.HorizontalMediaRow
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.PosterCardVariant
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.compose.components.SectionHeader
import com.lagradost.cloudstream4.compose.components.ShimmerBox
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

enum class EpisodeDownloadStatus {
    None,
    Downloading,
    Paused,
    Downloaded,
}

@Immutable
data class EpisodeDownloadInfo(
    val status: EpisodeDownloadStatus = EpisodeDownloadStatus.None,
    val progress: Float = 0f,
)

@Immutable
sealed interface ResultPageState {
    data object Loading : ResultPageState
    data class Success(val data: ResultData) : ResultPageState
    data class Failure(
        val errorText: String,
        val canOpenInBrowser: Boolean = true,
    ) : ResultPageState
}

@Immutable
sealed interface ResultEpisodesState {
    data object Loading : ResultEpisodesState
    data class Success(val episodes: List<ResultEpisode>) : ResultEpisodesState
    data class Failure(val errorText: String) : ResultEpisodesState
    data object Empty : ResultEpisodesState
}

@Immutable
data class ResultSelectionOption(
    val label: String,
    val index: Int,
)

@Immutable
data class ResultUiState(
    val pageState: ResultPageState = ResultPageState.Loading,
    val movieEpisode: ResultEpisode? = null,
    val moviePlayLabel: String? = null,
    val episodesState: ResultEpisodesState = ResultEpisodesState.Loading,
    val episodesCountText: String? = null,
    val resumeWatching: ResumeWatchingStatus? = null,
    val watchStatus: WatchType = WatchType.NONE,
    val isSubscribed: Boolean? = null,
    val isFavorite: Boolean? = null,
    val hasTrailers: Boolean = false,
    val trailers: List<ExtractedTrailerData> = emptyList(),
    val dubSubOptions: List<ResultSelectionOption> = emptyList(),
    val selectedDubSubIndex: Int = -1,
    val seasonOptions: List<ResultSelectionOption> = emptyList(),
    val selectedSeasonIndex: Int = -1,
    val rangeOptions: List<ResultSelectionOption> = emptyList(),
    val selectedRangeIndex: Int = -1,
    val sortOptions: List<ResultSelectionOption> = emptyList(),
    val selectedSortIndex: Int = 0,
    val recommendations: List<SearchResponse> = emptyList(),
    val episodeDownloads: Map<Int, EpisodeDownloadInfo> = emptyMap(),
    val movieDownloadInfo: EpisodeDownloadInfo? = null,
    val hasSyncAccounts: Boolean = false,
    val isSynced: Boolean = false,
    val linkLoadingProgress: LinkProgress? = null,
)

sealed interface ResultUiEvent {
    data object Back : ResultUiEvent
    data object Retry : ResultUiEvent
    data object PlayPrimary : ResultUiEvent
    data object DownloadMovie : ResultUiEvent
    data object CycleWatchStatus : ResultUiEvent
    data object ToggleSubscribe : ResultUiEvent
    data object ToggleFavorite : ResultUiEvent
    data object PlayTrailer : ResultUiEvent
    data object Share : ResultUiEvent
    data object OpenInBrowser : ResultUiEvent
    data object OpenSync : ResultUiEvent
    data class SelectDubSub(val index: Int) : ResultUiEvent
    data class SelectSeason(val index: Int) : ResultUiEvent
    data class SelectRange(val index: Int) : ResultUiEvent
    data class SelectSort(val index: Int) : ResultUiEvent
    data class ClickEpisode(val episode: ResultEpisode) : ResultUiEvent
    data class LongClickEpisode(val episode: ResultEpisode) : ResultUiEvent
    data class DownloadEpisode(val episode: ResultEpisode) : ResultUiEvent
    data class ClickRecommendation(val item: SearchResponse) : ResultUiEvent
    data class ClickActor(val actor: ActorData) : ResultUiEvent
    data class ClickTag(val tag: String) : ResultUiEvent
}

@Composable
fun ResultScreen(
    state: ResultUiState,
    onEvent: (ResultUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        AnimatedContent(
            targetState = state.pageState,
            contentKey = { it::class },
            label = "resultPageState",
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                is ResultPageState.Loading -> {
                    ResultLoadingContent()
                }

                is ResultPageState.Failure -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ErrorState(
                            message = page.errorText,
                            retryLabel = stringResource(R.string.reload_error),
                            onRetry = { onEvent(ResultUiEvent.Retry) },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (page.canOpenInBrowser) {
                            Spacer(modifier = Modifier.height(spacing.sm))
                            AppButton(
                                text = stringResource(R.string.result_open_in_browser),
                                onClick = { onEvent(ResultUiEvent.OpenInBrowser) },
                                style = AppButtonStyle.Secondary,
                            )
                        }
                    }
                }

                is ResultPageState.Success -> {
                    ResultSuccessContent(
                        data = page.data,
                        state = state,
                        onEvent = onEvent,
                    )
                }
            }
        }

        // Floating back button top-start
        AppIconButton(
            onClick = { onEvent(ResultUiEvent.Back) },
            containerColor = Color.Transparent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(
                    horizontal = spacing.screenHorizontal(isTv),
                    vertical = if (isTv) spacing.tvOverscanVertical else spacing.sm,
                )
                .glassSurface(shape = CloudStreamTheme.shapes.pill, alpha = 0.72f),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                contentDescription = stringResource(R.string.cancel),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ResultLoadingContent() {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing
    val shapes = CloudStreamTheme.shapes
    val hPad = spacing.screenHorizontal(isTv)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        // Hero backdrop skeleton
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 400.dp else 320.dp),
            shape = shapes.heroCard,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            // Title & metadata
            ShimmerBox(
                modifier = Modifier
                    .width(210.dp)
                    .height(30.dp),
                shape = shapes.squircle,
            )
            ShimmerBox(
                modifier = Modifier
                    .width(250.dp)
                    .height(14.dp),
                shape = shapes.pill,
            )

            // Tag chips
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                ShimmerBox(modifier = Modifier.width(72.dp).height(28.dp), shape = shapes.pill)
                ShimmerBox(modifier = Modifier.width(86.dp).height(28.dp), shape = shapes.pill)
                ShimmerBox(modifier = Modifier.width(96.dp).height(28.dp), shape = shapes.pill)
            }

            Spacer(modifier = Modifier.height(spacing.xxs))

            // Primary action pills (Play, Watch status, Subscribe)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                ShimmerBox(modifier = Modifier.width(110.dp).height(44.dp), shape = shapes.pill)
                ShimmerBox(modifier = Modifier.width(160.dp).height(44.dp), shape = shapes.pill)
                ShimmerBox(modifier = Modifier.size(44.dp), shape = CircleShape)
            }

            Spacer(modifier = Modifier.height(spacing.xs))

            // Synopsis lines
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp), shape = shapes.pill)
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp), shape = shapes.pill)

            Spacer(modifier = Modifier.height(spacing.xs))

            // Episode row placeholders
            repeat(2) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    shape = shapes.card,
                )
            }
        }
    }
}

@Composable
private fun ResultSuccessContent(
    data: ResultData,
    state: ResultUiState,
    onEvent: (ResultUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val isMovie = state.movieEpisode != null
    val actors = data.actors
    val hasEpisodesTab = !isMovie
    val hasRecsTab = state.recommendations.isNotEmpty()
    val hasCastTab = !actors.isNullOrEmpty()
    val availableTabs = remember(hasEpisodesTab, hasRecsTab, hasCastTab) {
        buildList {
            if (hasEpisodesTab) add("episodes")
            if (hasRecsTab) add("recs")
            if (hasCastTab) add("cast")
        }
    }
    var selectedTab by remember(availableTabs) {
        mutableStateOf(availableTabs.firstOrNull() ?: "episodes")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            bottom = if (isTv) spacing.tvOverscanVertical + spacing.xl else spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.rowGap(isTv)),
    ) {
        item(key = "hero") {
            ResultHeroSection(
                data = data,
                state = state,
                onEvent = onEvent,
            )
        }

        val plotText = data.plotText.asStringNull(context)?.html()?.toString()?.trim().orEmpty()
        if (plotText.isNotEmpty()) {
            item(key = "synopsis") {
                SynopsisSection(
                    header = data.plotHeaderText.asStringNull(context) ?: "",
                    plot = plotText,
                )
            }
        }

        if (availableTabs.size >= 2) {
            item(key = "detail_section_tabs") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    if (hasEpisodesTab) {
                        item(key = "tab_episodes") {
                            DetailSectionTabPill(
                                label = state.episodesCountText ?: stringResource(R.string.episodes),
                                selected = selectedTab == "episodes",
                                onClick = { selectedTab = "episodes" },
                            )
                        }
                    }
                    if (hasRecsTab) {
                        item(key = "tab_recs") {
                            DetailSectionTabPill(
                                label = stringResource(R.string.recommended),
                                selected = selectedTab == "recs",
                                onClick = { selectedTab = "recs" },
                            )
                        }
                    }
                    if (hasCastTab) {
                        item(key = "tab_cast") {
                            DetailSectionTabPill(
                                label = data.actorsText?.asStringNull(context) ?: "Cast & Crew",
                                selected = selectedTab == "cast",
                                onClick = { selectedTab = "cast" },
                            )
                        }
                    }
                }
            }
        }

        if (hasEpisodesTab && (availableTabs.size < 2 || selectedTab == "episodes")) {
            item(key = "episodes_header_and_filters") {
                EpisodesFilterSection(
                    episodesCountText = state.episodesCountText,
                    dubSubOptions = state.dubSubOptions,
                    selectedDubSubIndex = state.selectedDubSubIndex,
                    seasonOptions = state.seasonOptions,
                    selectedSeasonIndex = state.selectedSeasonIndex,
                    rangeOptions = state.rangeOptions,
                    selectedRangeIndex = state.selectedRangeIndex,
                    sortOptions = state.sortOptions,
                    selectedSortIndex = state.selectedSortIndex,
                    onEvent = onEvent,
                )
            }

            when (val epState = state.episodesState) {
                is ResultEpisodesState.Loading -> {
                    item(key = "episodes_loading") {
                        LoadingState(
                            showShimmer = false,
                            modifier = Modifier.height(160.dp),
                        )
                    }
                }

                is ResultEpisodesState.Failure -> {
                    item(key = "episodes_error") {
                        ErrorState(
                            message = epState.errorText,
                            retryLabel = stringResource(R.string.reload_error),
                            onRetry = { onEvent(ResultUiEvent.Retry) },
                        )
                    }
                }

                is ResultEpisodesState.Empty -> {
                    item(key = "episodes_empty") {
                        EmptyState(
                            title = stringResource(R.string.no_episodes_found),
                        )
                    }
                }

                is ResultEpisodesState.Success -> {
                    items(
                        items = epState.episodes,
                        key = { ep -> "ep_${ep.id}_${ep.season}_${ep.episode}" },
                    ) { episode ->
                        EpisodeRowItem(
                            episode = episode,
                            downloadInfo = state.episodeDownloads[episode.id],
                            onClick = { onEvent(ResultUiEvent.ClickEpisode(episode)) },
                            onDownloadClick = { onEvent(ResultUiEvent.DownloadEpisode(episode)) },
                        )
                    }
                }
            }
        }

        if (hasCastTab && (availableTabs.size < 2 || selectedTab == "cast")) {
            item(key = "cast_and_crew") {
                CastSection(
                    title = data.actorsText?.asStringNull(context) ?: "Cast & Crew",
                    actors = actors!!,
                    onActorClick = { onEvent(ResultUiEvent.ClickActor(it)) },
                )
            }
        }

        if (hasRecsTab && (availableTabs.size < 2 || selectedTab == "recs")) {
            item(key = "recommendations") {
                HorizontalMediaRow(
                    title = stringResource(R.string.recommended),
                    items = state.recommendations,
                    key = { rec -> "rec_${rec.url}_${rec.name}" },
                ) { rec ->
                    PosterCard(
                        title = rec.name,
                        imageUrl = rec.posterUrl,
                        onClick = { onEvent(ResultUiEvent.ClickRecommendation(rec)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultHeroSection(
    data: ResultData,
    state: ResultUiState,
    onEvent: (ResultUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current

    val backdrop = data.backgroundPosterUrl ?: data.posterBackgroundImage ?: data.posterImage
    val heroHeight = if (isTv) 440.dp else 390.dp
    var rawAmbientColor by remember(backdrop) { mutableStateOf(Color.Transparent) }
    val ambientColor by animateColorAsState(targetValue = rawAmbientColor, label = "heroAmbient")

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(backdrop)
                    .allowHardware(false)
                    .build(),
                onSuccess = { success ->
                    val url = backdrop ?: return@AsyncImage
                    val bmp = success.result.image.toBitmap()
                    UIHelper.createPaletteAsync(url, bmp) { palette ->
                        val extracted = palette.getVibrantColor(
                            palette.getMutedColor(palette.getDominantColor(0))
                        )
                        if (extracted != 0) {
                            rawAmbientColor = Color(extracted)
                        }
                    }
                },
                contentDescription = data.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = 0.35f),
                            0.38f to Color.Transparent,
                            0.72f to if (ambientColor != Color.Transparent) {
                                ambientColor.copy(alpha = 0.28f)
                            } else {
                                colors.background.copy(alpha = 0.72f)
                            },
                            1.0f to colors.background,
                        ),
                    ),
            )

            if (isTv) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to colors.background.copy(alpha = 0.92f),
                                0.50f to colors.background.copy(alpha = 0.50f),
                                0.85f to Color.Transparent,
                            ),
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(if (isTv) 0.68f else 1f)
                    .padding(horizontal = spacing.screenHorizontal(isTv), vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (!data.logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = data.logoUrl,
                        contentDescription = data.title,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart,
                        modifier = Modifier
                            .height(if (isTv) 76.dp else 56.dp)
                            .widthIn(max = if (isTv) 320.dp else 240.dp),
                    )
                } else {
                    Text(
                        text = data.titleText.asStringNull(context) ?: data.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val metaItems = listOfNotNull(
                    data.apiName.asStringNull(context),
                    data.typeText.asStringNull(context),
                    data.yearText?.asStringNull(context),
                    data.durationText?.asStringNull(context),
                    data.ratingText?.asStringNull(context),
                    data.contentRatingText?.asStringNull(context),
                    data.onGoingText?.asStringNull(context),
                ).filter { it.isNotBlank() }

                if (metaItems.isNotEmpty()) {
                    Text(
                        text = metaItems.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal(isTv)),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            // Genre / Tag chips
            if (data.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    data.tags.take(8).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .tvFocus(
                                    shape = CloudStreamTheme.shapes.pill,
                                    focusedScale = if (isTv) 1.03f else 1.0f,
                                )
                                .glassSurface(shape = CloudStreamTheme.shapes.pill, alpha = 0.72f)
                                .clickable { onEvent(ResultUiEvent.ClickTag(tag)) }
                                .padding(horizontal = spacing.sm, vertical = 6.dp),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Resume progress bar if available
            val resumeProgress = state.resumeWatching?.progress
            if (resumeProgress != null && resumeProgress.maxProgress > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = {
                            (resumeProgress.progress.toFloat() / resumeProgress.maxProgress.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        color = colors.primary,
                        trackColor = colors.onBackground.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CloudStreamTheme.shapes.pill),
                    )
                    resumeProgress.progressLeft.asStringNull(context)?.let { remaining ->
                        Text(
                            text = remaining.replace('\n', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Primary Play / Resume CTA + Secondary Actions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                val playLabel = when {
                    state.moviePlayLabel != null -> state.moviePlayLabel
                    state.resumeWatching != null -> stringResource(R.string.resume)
                    else -> stringResource(R.string.action_open_play)
                }

                if (!data.comingSoon) {
                    AppButton(
                        text = playLabel,
                        onClick = { onEvent(ResultUiEvent.PlayPrimary) },
                        style = AppButtonStyle.Primary,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }

                if (state.movieEpisode != null && !data.comingSoon) {
                    val downloadLabel = when (state.movieDownloadInfo?.status) {
                        EpisodeDownloadStatus.Downloaded -> "Downloaded"
                        EpisodeDownloadStatus.Downloading -> "Downloading"
                        EpisodeDownloadStatus.Paused -> stringResource(R.string.popup_resume_download)
                        else -> stringResource(R.string.title_downloads)
                    }
                    AppButton(
                        text = downloadLabel,
                        onClick = { onEvent(ResultUiEvent.DownloadMovie) },
                        style = AppButtonStyle.Secondary,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.arrow_circle_down_24px),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }

                val isBookmarked = state.watchStatus != WatchType.NONE
                AppButton(
                    text = if (isBookmarked) {
                        stringResource(state.watchStatus.stringRes)
                    } else {
                        stringResource(R.string.action_add_to_bookmarks)
                    },
                    onClick = { onEvent(ResultUiEvent.CycleWatchStatus) },
                    style = AppButtonStyle.Secondary,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(
                                if (isBookmarked) {
                                    R.drawable.ic_baseline_bookmark_24
                                } else {
                                    R.drawable.ic_baseline_bookmark_border_24
                                },
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )

                if (state.hasTrailers || state.trailers.isNotEmpty()) {
                    AppButton(
                        text = stringResource(R.string.trailer),
                        onClick = { onEvent(ResultUiEvent.PlayTrailer) },
                        style = AppButtonStyle.Secondary,
                    )
                }

                if (state.isSubscribed != null) {
                    AppIconButton(
                        onClick = { onEvent(ResultUiEvent.ToggleSubscribe) },
                        containerColor = colors.surfaceVariant,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (state.isSubscribed) {
                                    R.drawable.ic_baseline_notifications_active_24
                                } else {
                                    R.drawable.baseline_notifications_none_24
                                },
                            ),
                            contentDescription = stringResource(R.string.action_subscribe),
                            tint = if (state.isSubscribed) colors.primary else colors.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (state.isFavorite != null) {
                    AppIconButton(
                        onClick = { onEvent(ResultUiEvent.ToggleFavorite) },
                        containerColor = colors.surfaceVariant,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (state.isFavorite) {
                                    R.drawable.ic_baseline_favorite_24
                                } else {
                                    R.drawable.ic_baseline_favorite_border_24
                                },
                            ),
                            contentDescription = null,
                            tint = if (state.isFavorite) colors.ongoing else colors.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (state.hasSyncAccounts) {
                    AppIconButton(
                        onClick = { onEvent(ResultUiEvent.OpenSync) },
                        containerColor = colors.surfaceVariant,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_sync_24),
                            contentDescription = stringResource(R.string.upload_sync),
                            tint = if (state.isSynced) colors.primary else colors.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                AppIconButton(
                    onClick = { onEvent(ResultUiEvent.Share) },
                    containerColor = colors.surfaceVariant,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_share_24),
                        contentDescription = stringResource(R.string.result_share),
                        tint = colors.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }

                AppIconButton(
                    onClick = { onEvent(ResultUiEvent.OpenInBrowser) },
                    containerColor = colors.surfaceVariant,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_open_in_new_24),
                        contentDescription = stringResource(R.string.result_open_in_browser),
                        tint = colors.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SynopsisSection(
    header: String,
    plot: String,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal(isTv))
            .animateContentSize()
            .tvFocus(
                shape = CloudStreamTheme.shapes.chip,
                focusedScale = if (isTv) 1.01f else 1.0f,
            )
            .clip(CloudStreamTheme.shapes.chip)
            .clickable { expanded = !expanded }
            .padding(vertical = spacing.xxs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        if (header.isNotBlank()) {
            Text(
                text = header,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
            )
        }
        Text(
            text = plot,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EpisodesFilterSection(
    episodesCountText: String?,
    dubSubOptions: List<ResultSelectionOption>,
    selectedDubSubIndex: Int,
    seasonOptions: List<ResultSelectionOption>,
    selectedSeasonIndex: Int,
    rangeOptions: List<ResultSelectionOption>,
    selectedRangeIndex: Int,
    sortOptions: List<ResultSelectionOption>,
    selectedSortIndex: Int,
    onEvent: (ResultUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        SectionHeader(
            title = episodesCountText?.takeIf { it.isNotBlank() } ?: stringResource(R.string.episodes),
        )

        if (dubSubOptions.size > 1) {
            SelectionChipRow(
                options = dubSubOptions,
                selectedIndex = selectedDubSubIndex,
                onSelect = { onEvent(ResultUiEvent.SelectDubSub(it)) },
            )
        }

        if (seasonOptions.size > 1) {
            SelectionChipRow(
                options = seasonOptions,
                selectedIndex = selectedSeasonIndex,
                onSelect = { onEvent(ResultUiEvent.SelectSeason(it)) },
            )
        }

        if (rangeOptions.size > 1) {
            SelectionChipRow(
                options = rangeOptions,
                selectedIndex = selectedRangeIndex,
                onSelect = { onEvent(ResultUiEvent.SelectRange(it)) },
            )
        }

        if (sortOptions.size > 1) {
            SelectionChipRow(
                options = sortOptions,
                selectedIndex = selectedSortIndex,
                onSelect = { onEvent(ResultUiEvent.SelectSort(it)) },
            )
        }
    }
}

@Composable
private fun SelectionChipRow(
    options: List<ResultSelectionOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val chipShape = CloudStreamTheme.shapes.chip

    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        items(
            items = options,
            key = { "${it.index}_${it.label}" },
        ) { option ->
            val selected = option.index == selectedIndex
            FilterChip(
                selected = selected,
                onClick = { onSelect(option.index) },
                label = {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                shape = chipShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.surfaceContainer,
                    labelColor = colors.onSurfaceVariant,
                    selectedContainerColor = colors.onBackground,
                    selectedLabelColor = colors.background,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = colors.border,
                    selectedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.tvFocus(
                    shape = chipShape,
                    focusedScale = if (isTv) 1.03f else 1.01f,
                ),
            )
        }
    }
}

@Composable
private fun EpisodeRowItem(
    episode: ResultEpisode,
    downloadInfo: EpisodeDownloadInfo?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val cardShape = CloudStreamTheme.shapes.cardFor(isTv)

    val progress = if (episode.duration > 0L) {
        (episode.position.toFloat() / episode.duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal(isTv))
            .tvFocus(
                shape = cardShape,
                focusedScale = if (isTv) 1.02f else 1.0f,
            )
            .glassSurface(shape = cardShape)
            .clickable(onClick = onClick)
            .padding(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        // Episode thumbnail
        Box(
            modifier = Modifier
                .width(if (isTv) 160.dp else 124.dp)
                .aspectRatio(16f / 9f)
                .clip(CloudStreamTheme.shapes.chip)
                .background(colors.surface),
        ) {
            if (!episode.poster.isNullOrBlank()) {
                AsyncImage(
                    model = episode.poster,
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.scrim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (progress > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.onBackground.copy(alpha = 0.25f)),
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

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val epPrefix = if (episode.season != null) {
                "S${episode.season} · E${episode.episode}"
            } else {
                "E${episode.episode}"
            }
            Text(
                text = if (!episode.name.isNullOrBlank()) "$epPrefix — ${episode.name}" else episode.headerName,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val subMeta = buildList {
                episode.runTime?.let { add("${it}m") }
                episode.score?.toStringNull(minScore = 0.1, maxScore = 10, decimals = 1)?.let {
                    add("★ $it")
                }
                if (episode.videoWatchState == VideoWatchState.Watched) add("Watched")
            }
            if (subMeta.isNotEmpty()) {
                Text(
                    text = subMeta.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            if (!episode.description.isNullOrBlank()) {
                Text(
                    text = episode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppIconButton(onClick = onDownloadClick) {
            when (downloadInfo?.status) {
                EpisodeDownloadStatus.Downloading -> {
                    CircularProgressIndicator(
                        progress = { downloadInfo.progress.coerceIn(0f, 1f) },
                        color = colors.primary,
                        trackColor = colors.onBackground.copy(alpha = 0.2f),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }

                EpisodeDownloadStatus.Downloaded -> {
                    Icon(
                        painter = painterResource(R.drawable.download_icon_done),
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(22.dp),
                    )
                }

                EpisodeDownloadStatus.Paused -> {
                    Icon(
                        painter = painterResource(R.drawable.download_icon_pause),
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(22.dp),
                    )
                }

                else -> {
                    Icon(
                        painter = painterResource(R.drawable.arrow_circle_down_24px),
                        contentDescription = stringResource(R.string.title_downloads),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CastSection(
    title: String,
    actors: List<ActorData>,
    onActorClick: (ActorData) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        SectionHeader(title = title)

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap(isTv)),
        ) {
            items(
                items = actors,
                key = { "${it.actor.name}_${it.roleString}" },
            ) { actorData ->
                Column(
                    modifier = Modifier
                        .width(if (isTv) 104.dp else 88.dp)
                        .tvFocus(
                            shape = CloudStreamTheme.shapes.chip,
                            focusedScale = if (isTv) 1.04f else 1.01f,
                        )
                        .clip(CloudStreamTheme.shapes.chip)
                        .clickable { onActorClick(actorData) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AsyncImage(
                        model = actorData.actor.image,
                        contentDescription = actorData.actor.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (isTv) 80.dp else 68.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.border, CircleShape),
                    )
                    Text(
                        text = actorData.actor.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    actorData.roleString?.takeIf { it.isNotBlank() }?.let { role ->
                        Text(
                            text = role,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val shapes = CloudStreamTheme.shapes

    Box(
        modifier = Modifier
            .clip(shapes.pill)
            .then(
                if (selected) {
                    Modifier.background(colors.primary, shapes.pill)
                } else {
                    Modifier.glassSurface(shape = shapes.pill, alpha = 0.65f, borderAlpha = 0.14f)
                }
            )
            .tvFocus(shape = shapes.pill, focusedScale = if (isTv) 1.03f else 1.0f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                if (colors.primary.luminance() > 0.45f) Color(0xFF0D0E11) else Color.White
            } else {
                colors.onBackground
            },
            maxLines = 1,
        )
    }
}
