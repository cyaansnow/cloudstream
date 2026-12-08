package com.lagradost.cloudstream3.ui.home

import android.widget.TextClock
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.HorizontalMediaRow
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.PosterCardVariant
import com.lagradost.cloudstream4.compose.components.SectionHeader
import com.lagradost.cloudstream4.compose.components.ShimmerBox
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Immutable
sealed interface HomePreviewState {
    data object Loading : HomePreviewState
    data class Success(
        val items: List<LoadResponse>,
        val hasMoreItems: Boolean = false,
    ) : HomePreviewState

    data object Empty : HomePreviewState
}

@Immutable
sealed interface HomePageState {
    data object Loading : HomePageState
    data class Success(
        val lists: List<HomeViewModel.ExpandableHomepageList>,
    ) : HomePageState

    data class Failure(
        val errorText: String,
        val isNetworkError: Boolean,
        val hasNoNetworkConnection: Boolean,
        val canOpenInBrowser: Boolean,
    ) : HomePageState
}

@Immutable
data class HomeUiState(
    val apiName: String = "",
    val displayApiName: String = "",
    val providerIconUrl: String? = null,
    val isNoneApi: Boolean = false,
    val hasProviderSettings: Boolean = false,
    val showRandomButton: Boolean = false,
    val showTvClock: Boolean = false,
    val accountName: String? = null,
    val accountImageUrl: String? = null,
    @DrawableRes val accountImageRes: Int? = null,
    val previewState: HomePreviewState = HomePreviewState.Loading,
    val pageState: HomePageState = HomePageState.Loading,
    val resumeWatching: List<SearchResponse> = emptyList(),
    val bookmarks: List<SearchResponse> = emptyList(),
    val availableWatchTypes: Set<WatchType> = emptySet(),
    val selectedWatchTypes: Set<WatchType> = emptySet(),
    val bookmarkedUrls: Set<String> = emptySet(),
)

sealed interface HomeUiEvent {
    data object SwitchProvider : HomeUiEvent
    data object ReloadProvider : HomeUiEvent
    data object OpenSearch : HomeUiEvent
    data object OpenRandom : HomeUiEvent
    data object OpenProviderSettings : HomeUiEvent
    data object OpenAccountSelect : HomeUiEvent
    data class PlayHero(val item: LoadResponse) : HomeUiEvent
    data class BookmarkHero(val item: LoadResponse) : HomeUiEvent
    data class InfoHero(val item: LoadResponse) : HomeUiEvent
    data class ClickMedia(val item: SearchResponse) : HomeUiEvent
    data class LongClickMedia(val item: SearchResponse) : HomeUiEvent
    data class RemoveResumeWatching(val item: SearchResponse) : HomeUiEvent
    data class ToggleWatchType(val watchType: WatchType) : HomeUiEvent
    data class ExpandSection(val section: HomeViewModel.ExpandableHomepageList) : HomeUiEvent
    data object Retry : HomeUiEvent
    data object OpenInBrowser : HomeUiEvent
    data object GoToDownloads : HomeUiEvent
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val rowGap = spacing.rowGap(isTv)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = if (isTv) spacing.tvOverscanVertical + spacing.xl else navBarBottom + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(rowGap),
        ) {
            if (!state.isNoneApi) {
                when (val preview = state.previewState) {
                    is HomePreviewState.Loading -> {
                        item(key = "hero_loading") {
                            ShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTv) 460.dp else 420.dp),
                                shape = CloudStreamTheme.shapes.heroCard,
                            )
                        }
                    }

                    is HomePreviewState.Success -> {
                        if (preview.items.isNotEmpty()) {
                            item(key = "hero_banner") {
                                HomeHeroBanner(
                                    items = preview.items,
                                    bookmarkedUrls = state.bookmarkedUrls,
                                    onPlay = { onEvent(HomeUiEvent.PlayHero(it)) },
                                    onBookmark = { onEvent(HomeUiEvent.BookmarkHero(it)) },
                                    onInfo = { onEvent(HomeUiEvent.InfoHero(it)) },
                                )
                            }
                        } else {
                            item(key = "hero_top_spacer") {
                                Spacer(
                                    modifier = Modifier
                                        .statusBarsPadding()
                                        .height(if (isTv) 72.dp else 64.dp),
                                )
                            }
                        }
                    }

                    is HomePreviewState.Empty -> {
                        item(key = "hero_top_spacer") {
                            Spacer(
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .height(if (isTv) 72.dp else 64.dp),
                            )
                        }
                    }
                }
            } else {
                item(key = "none_top_spacer") {
                    Spacer(
                        modifier = Modifier
                            .statusBarsPadding()
                            .height(if (isTv) 72.dp else 64.dp),
                    )
                }
            }

            if (state.resumeWatching.isNotEmpty()) {
                item(key = "continue_watching") {
                    ContinueWatchingSection(
                        items = state.resumeWatching,
                        onClick = { onEvent(HomeUiEvent.ClickMedia(it)) },
                        onRemove = { onEvent(HomeUiEvent.RemoveResumeWatching(it)) },
                    )
                }
            }

            if (state.availableWatchTypes.isNotEmpty()) {
                item(key = "bookmarks") {
                    BookmarksSection(
                        items = state.bookmarks,
                        availableWatchTypes = state.availableWatchTypes,
                        selectedWatchTypes = state.selectedWatchTypes,
                        onToggleWatchType = { onEvent(HomeUiEvent.ToggleWatchType(it)) },
                        onClick = { onEvent(HomeUiEvent.ClickMedia(it)) },
                    )
                }
            }

            when (val page = state.pageState) {
                is HomePageState.Loading -> {
                    item(key = "page_loading") {
                        LoadingState(showShimmer = true)
                    }
                }

                is HomePageState.Failure -> {
                    item(key = "page_error") {
                        HomeErrorSection(
                            failure = page,
                            onRetry = { onEvent(HomeUiEvent.Retry) },
                            onOpenInBrowser = { onEvent(HomeUiEvent.OpenInBrowser) },
                            onGoToDownloads = { onEvent(HomeUiEvent.GoToDownloads) },
                        )
                    }
                }

                is HomePageState.Success -> {
                    if (
                        page.lists.isEmpty() &&
                        state.resumeWatching.isEmpty() &&
                        state.bookmarks.isEmpty()
                    ) {
                        item(key = "page_empty") {
                            EmptyState(
                                title = state.displayApiName.ifBlank { stringResource(R.string.app_name) },
                                subtitle = stringResource(R.string.none),
                                actionLabel = stringResource(R.string.reload_provider),
                                onActionClick = { onEvent(HomeUiEvent.SwitchProvider) },
                            )
                        }
                    } else {
                        items(
                            items = page.lists,
                            key = { section -> section.list.name },
                        ) { section ->
                            val hasItems = section.list.list.isNotEmpty()
                            val variant = if (section.list.isHorizontalImages) {
                                PosterCardVariant.Landscape
                            } else {
                                PosterCardVariant.Poster
                            }
                            HorizontalMediaRow(
                                title = section.list.name,
                                actionText = if (hasItems) stringResource(R.string.home_more_info) else null,
                                onActionClick = if (hasItems) {
                                    { onEvent(HomeUiEvent.ExpandSection(section)) }
                                } else {
                                    null
                                },
                                items = section.list.list,
                                key = { item -> "${section.list.name}_${item.url}_${item.name}" },
                            ) { item ->
                                MediaPosterItem(
                                    item = item,
                                    variant = variant,
                                    onClick = { onEvent(HomeUiEvent.ClickMedia(item)) },
                                )
                            }
                        }
                    }
                }
            }
        }

        HomeTopOverlayBar(
            state = state,
            onEvent = onEvent,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun HomeTopOverlayBar(
    state: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background.copy(alpha = 0.88f),
                        colors.background.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(
                horizontal = spacing.screenHorizontal(isTv),
                vertical = if (isTv) spacing.tvOverscanVertical else spacing.xs,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ProviderSwitcherPill(
                label = state.displayApiName,
                iconUrl = state.providerIconUrl,
                onClick = { onEvent(HomeUiEvent.SwitchProvider) },
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                if (!state.isNoneApi) {
                    AppIconButton(onClick = { onEvent(HomeUiEvent.OpenSearch) }) {
                        Icon(
                            painter = painterResource(R.drawable.search_icon),
                            contentDescription = stringResource(R.string.search),
                            tint = colors.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    AppIconButton(onClick = { onEvent(HomeUiEvent.ReloadProvider) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.reload_provider),
                            tint = colors.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (state.showRandomButton) {
                    AppIconButton(onClick = { onEvent(HomeUiEvent.OpenRandom) }) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle_24px),
                            contentDescription = stringResource(R.string.home_random),
                            tint = colors.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (state.hasProviderSettings) {
                    AppIconButton(onClick = { onEvent(HomeUiEvent.OpenProviderSettings) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_outline_settings_24),
                            contentDescription = stringResource(R.string.title_settings),
                            tint = colors.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                AccountAvatarButton(
                    imageUrl = state.accountImageUrl,
                    imageRes = state.accountImageRes,
                    contentDescription = state.accountName,
                    onClick = { onEvent(HomeUiEvent.OpenAccountSelect) },
                )

                if (isTv && state.showTvClock) {
                    val clockColor = colors.onBackground.toArgb()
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
}

@Composable
private fun ProviderSwitcherPill(
    label: String,
    iconUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val shape = CloudStreamTheme.shapes.pill

    Row(
        modifier = modifier
            .tvFocus(
                shape = shape,
                focusedScale = if (isTv) 1.03f else 1.01f,
            )
            .clip(shape)
            .background(colors.surfaceVariant.copy(alpha = 0.85f))
            .border(width = 1.dp, color = colors.border, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        ProviderLogoIcon(
            iconUrl = iconUrl,
            size = 18.dp,
            fallbackTint = colors.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = if (isTv) 260.dp else 160.dp),
        )
        Icon(
            painter = painterResource(R.drawable.ic_baseline_keyboard_arrow_down_24),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AccountAvatarButton(
    imageUrl: String?,
    @DrawableRes imageRes: Int?,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors

    AppIconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(if (isTv) 34.dp else 30.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .border(1.dp, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                !imageUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                imageRes != null -> {
                    Icon(
                        painter = painterResource(imageRes),
                        contentDescription = contentDescription,
                        tint = Color.Unspecified,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    Icon(
                        painter = painterResource(R.drawable.cloud_2),
                        contentDescription = contentDescription,
                        tint = colors.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeroBanner(
    items: List<LoadResponse>,
    bookmarkedUrls: Set<String>,
    onPlay: (LoadResponse) -> Unit,
    onBookmark: (LoadResponse) -> Unit,
    onInfo: (LoadResponse) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val pagerState = rememberPagerState(pageCount = { items.size })
    val heroHeight = if (isTv) 480.dp else 440.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            val backdrop = item.backgroundPosterUrl ?: item.posterUrl
            val isBookmarked = item.url in bookmarkedUrls

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = backdrop,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Multi-stop bottom gradient scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.35f to Color.Transparent,
                                0.75f to colors.background.copy(alpha = 0.72f),
                                1.0f to colors.background,
                            ),
                        ),
                )

                // Left gradient scrim for 10-foot legibility on TV
                if (isTv) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to colors.background.copy(alpha = 0.92f),
                                    0.45f to colors.background.copy(alpha = 0.55f),
                                    0.80f to Color.Transparent,
                                ),
                            ),
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(if (isTv) 0.62f else 1f)
                        .padding(
                            horizontal = spacing.screenHorizontal(isTv),
                            vertical = spacing.lg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    if (!item.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.logoUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .height(if (isTv) 76.dp else 58.dp)
                                .widthIn(max = if (isTv) 320.dp else 240.dp),
                        )
                    } else {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val metadataParts = buildList {
                        add(item.type.name)
                        item.year?.let { add(it.toString()) }
                        item.score?.toStringNull(minScore = 0.1, maxScore = 10, decimals = 1)?.let {
                            add("★ $it")
                        }
                        item.tags?.take(2)?.let { addAll(it) }
                    }
                    if (metadataParts.isNotEmpty()) {
                        Text(
                            text = metadataParts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        AppButton(
                            text = stringResource(R.string.action_open_play),
                            onClick = { onPlay(item) },
                            style = AppButtonStyle.Primary,
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_play_arrow_24),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )

                        AppButton(
                            text = stringResource(
                                if (isBookmarked) {
                                    R.string.action_remove_from_bookmarks
                                } else {
                                    R.string.action_add_to_bookmarks
                                },
                            ),
                            onClick = { onBookmark(item) },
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

                        AppIconButton(
                            onClick = { onInfo(item) },
                            containerColor = colors.surfaceVariant.copy(alpha = 0.72f),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_info_24),
                                contentDescription = stringResource(R.string.home_more_info),
                                tint = colors.onBackground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = spacing.screenHorizontal(isTv),
                        bottom = spacing.md,
                    ),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(items.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(width = if (isSelected) 16.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    colors.primary
                                } else {
                                    colors.onBackground.copy(alpha = 0.35f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<SearchResponse>,
    onClick: (SearchResponse) -> Unit,
    onRemove: (SearchResponse) -> Unit,
) {
    HorizontalMediaRow(
        title = stringResource(R.string.continue_watching),
        items = items,
        key = { item -> "resume_${item.id}_${item.url}" },
    ) { item ->
        val resume = item as? DataStoreHelper.ResumeWatchingResult
        val progress = resume?.watchPos?.let { pos ->
            if (pos.duration > 0L) (pos.position.toFloat() / pos.duration.toFloat()).coerceIn(0f, 1f) else null
        }
        val subtitle = resume?.episode?.let { ep ->
            if (resume.season != null) "S${resume.season} · E$ep" else "E$ep"
        }

        Box {
            PosterCard(
                title = item.name,
                imageUrl = item.posterUrl,
                onClick = { onClick(item) },
                variant = PosterCardVariant.Poster,
                subtitle = subtitle,
                progress = progress,
            )

            AppIconButton(
                onClick = { onRemove(item) },
                containerColor = CloudStreamTheme.colors.scrim,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_close_24),
                    contentDescription = stringResource(R.string.action_remove_watching),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun BookmarksSection(
    items: List<SearchResponse>,
    availableWatchTypes: Set<WatchType>,
    selectedWatchTypes: Set<WatchType>,
    onToggleWatchType: (WatchType) -> Unit,
    onClick: (SearchResponse) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val chipShape = CloudStreamTheme.shapes.chip

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        SectionHeader(title = stringResource(R.string.error_bookmarks_text))

        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            items(
                items = availableWatchTypes.toList(),
                key = { it.name },
            ) { watchType ->
                val selected = watchType in selectedWatchTypes
                FilterChip(
                    selected = selected,
                    onClick = { onToggleWatchType(watchType) },
                    label = {
                        Text(
                            text = stringResource(watchType.stringRes),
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

        if (items.isNotEmpty()) {
            HorizontalMediaRow(
                items = items,
                key = { item -> "bookmark_${item.id}_${item.url}" },
            ) { item ->
                MediaPosterItem(
                    item = item,
                    variant = PosterCardVariant.Poster,
                    onClick = { onClick(item) },
                )
            }
        }
    }
}

@Composable
private fun MediaPosterItem(
    item: SearchResponse,
    variant: PosterCardVariant,
    onClick: () -> Unit,
) {
    val dubBadge = (item as? AnimeSearchResponse)?.dubStatus?.let { statuses ->
        when {
            DubStatus.Subbed in statuses && DubStatus.Dubbed in statuses -> "SUB/DUB"
            DubStatus.Dubbed in statuses -> "DUB"
            DubStatus.Subbed in statuses -> "SUB"
            else -> null
        }
    }
    val scoreBadge = item.score?.toStringNull(minScore = 0.1, maxScore = 10, decimals = 1)?.let {
        "★ $it"
    }

    PosterCard(
        title = item.name,
        imageUrl = item.posterUrl,
        onClick = onClick,
        variant = variant,
        topStartBadge = dubBadge,
        topEndBadge = scoreBadge,
    )
}

@Composable
private fun HomeErrorSection(
    failure: HomePageState.Failure,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onGoToDownloads: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ErrorState(
            message = failure.errorText,
            retryLabel = stringResource(R.string.reload_error),
            onRetry = onRetry,
        )

        if (
            (!failure.hasNoNetworkConnection && failure.canOpenInBrowser) ||
            failure.hasNoNetworkConnection ||
            failure.isNetworkError
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal(isTv)),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (!failure.hasNoNetworkConnection && failure.canOpenInBrowser) {
                    AppButton(
                        text = stringResource(R.string.result_open_in_browser),
                        onClick = onOpenInBrowser,
                        style = AppButtonStyle.Secondary,
                    )
                }
                if (failure.hasNoNetworkConnection || failure.isNetworkError) {
                    AppButton(
                        text = stringResource(R.string.title_downloads),
                        onClick = onGoToDownloads,
                        style = AppButtonStyle.Secondary,
                    )
                }
            }
        }
    }
}
