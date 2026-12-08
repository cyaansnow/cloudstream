package com.lagradost.cloudstream3.ui.search

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.HorizontalMediaRow
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.PosterCardVariant
import com.lagradost.cloudstream4.compose.components.SearchBar
import com.lagradost.cloudstream4.compose.components.SectionHeader
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Immutable
sealed interface SearchResultsState {
    data object Idle : SearchResultsState
    data object Loading : SearchResultsState
    data class Grouped(
        val sections: List<HomeViewModel.ExpandableHomepageList>,
    ) : SearchResultsState

    data class Flat(
        val items: List<SearchResponse>,
    ) : SearchResultsState

    data class Failure(
        val errorText: String,
    ) : SearchResultsState
}

@Immutable
data class SearchUiState(
    val query: String = "",
    val hasVoiceSearch: Boolean = true,
    val providerFilterLabel: String = "",
    val availableTypes: List<TvType> = emptyList(),
    val selectedTypes: Set<TvType> = emptySet(),
    val history: List<SearchHistoryItem> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val showSuggestions: Boolean = false,
    val resultsState: SearchResultsState = SearchResultsState.Idle,
)

sealed interface SearchUiEvent {
    data class QueryChanged(val query: String) : SearchUiEvent
    data class SubmitSearch(val query: String) : SearchUiEvent
    data object ClearQuery : SearchUiEvent
    data object StartVoiceSearch : SearchUiEvent
    data object OpenProviderFilter : SearchUiEvent
    data class ToggleTvType(val type: TvType) : SearchUiEvent
    data class ClickHistory(val item: SearchHistoryItem) : SearchUiEvent
    data class DeleteHistory(val item: SearchHistoryItem) : SearchUiEvent
    data object ClearHistory : SearchUiEvent
    data class ClickSuggestion(val suggestion: String) : SearchUiEvent
    data class ClickMedia(val item: SearchResponse) : SearchUiEvent
    data class ExpandProvider(val section: HomeViewModel.ExpandableHomepageList) : SearchUiEvent
    data object Retry : SearchUiEvent
}

private enum class SearchContentMode {
    Suggestions,
    History,
    Results,
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    onEvent: (SearchUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    val mode = when {
        state.query.isBlank() || state.resultsState is SearchResultsState.Idle -> SearchContentMode.History
        state.showSuggestions && state.suggestions.isNotEmpty() -> SearchContentMode.Suggestions
        else -> SearchContentMode.Results
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Spacer(modifier = Modifier.height(if (isTv) spacing.tvOverscanVertical else spacing.sm))

        SearchBar(
            query = state.query,
            onQueryChange = { onEvent(SearchUiEvent.QueryChanged(it)) },
            placeholder = stringResource(R.string.search_hint),
            onSearch = { onEvent(SearchUiEvent.SubmitSearch(state.query)) },
            onClear = { onEvent(SearchUiEvent.ClearQuery) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.search_icon),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            voiceSlot = if (state.hasVoiceSearch) {
                {
                    AppIconButton(onClick = { onEvent(SearchUiEvent.StartVoiceSearch) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mic),
                            contentDescription = stringResource(R.string.begin_speaking),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                null
            },
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal(isTv)),
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        SearchFilterBar(
            providerFilterLabel = state.providerFilterLabel,
            availableTypes = state.availableTypes,
            selectedTypes = state.selectedTypes,
            onOpenProviderFilter = { onEvent(SearchUiEvent.OpenProviderFilter) },
            onToggleType = { onEvent(SearchUiEvent.ToggleTvType(it)) },
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        AnimatedContent(
            targetState = mode,
            label = "searchContentMode",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { currentMode ->
            when (currentMode) {
                SearchContentMode.Suggestions -> {
                    SuggestionsList(
                        suggestions = state.suggestions,
                        onClick = { onEvent(SearchUiEvent.ClickSuggestion(it)) },
                    )
                }

                SearchContentMode.History -> {
                    HistorySection(
                        history = state.history,
                        onClick = { onEvent(SearchUiEvent.ClickHistory(it)) },
                        onDelete = { onEvent(SearchUiEvent.DeleteHistory(it)) },
                        onClearAll = { onEvent(SearchUiEvent.ClearHistory) },
                    )
                }

                SearchContentMode.Results -> {
                    SearchResultsContent(
                        resultsState = state.resultsState,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchFilterBar(
    providerFilterLabel: String,
    availableTypes: List<TvType>,
    selectedTypes: Set<TvType>,
    onOpenProviderFilter: () -> Unit,
    onToggleType: (TvType) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val chipShape = CloudStreamTheme.shapes.chip

    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "provider_filter") {
            Row(
                modifier = Modifier
                    .height(if (isTv) 36.dp else 32.dp)
                    .tvFocus(
                        shape = CloudStreamTheme.shapes.pill,
                        focusedScale = if (isTv) 1.03f else 1.01f,
                    )
                    .clip(CloudStreamTheme.shapes.pill)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.pill)
                    .clickable(onClick = onOpenProviderFilter)
                    .padding(horizontal = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_tune_24),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = providerFilterLabel.ifBlank { stringResource(R.string.category_providers) },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_keyboard_arrow_down_24),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        items(
            items = availableTypes,
            key = { it.name },
        ) { tvType ->
            val selected = tvType in selectedTypes
            FilterChip(
                selected = selected,
                onClick = { onToggleType(tvType) },
                label = {
                    Text(
                        text = tvType.name,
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
private fun SuggestionsList(
    suggestions: List<String>,
    onClick: (String) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal(isTv),
            vertical = spacing.xs,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        items(
            items = suggestions,
            key = { it },
        ) { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocus(
                        shape = CloudStreamTheme.shapes.chip,
                        focusedScale = if (isTv) 1.02f else 1.0f,
                    )
                    .clip(CloudStreamTheme.shapes.chip)
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.chip)
                    .clickable { onClick(suggestion) }
                    .padding(horizontal = spacing.sm, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Icon(
                    painter = painterResource(R.drawable.search_icon),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HistorySection(
    history: List<SearchHistoryItem>,
    onClick: (SearchHistoryItem) -> Unit,
    onDelete: (SearchHistoryItem) -> Unit,
    onClearAll: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    if (history.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.search),
            subtitle = stringResource(R.string.search_hint),
        )
        return
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = if (isTv) spacing.tvOverscanVertical else navBarBottom + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        item(key = "history_header") {
            SectionHeader(
                title = stringResource(R.string.title_search),
                actionText = stringResource(R.string.clear_history),
                onActionClick = onClearAll,
            )
            Spacer(modifier = Modifier.height(spacing.xs))
        }

        items(
            items = history,
            key = { "${it.key}_${it.searchedAt}" },
        ) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal(isTv))
                    .tvFocus(
                        shape = CloudStreamTheme.shapes.chip,
                        focusedScale = if (isTv) 1.02f else 1.0f,
                    )
                    .clip(CloudStreamTheme.shapes.chip)
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.chip)
                    .clickable { onClick(item) }
                    .padding(start = spacing.sm, end = spacing.xs, top = spacing.xs, bottom = spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Icon(
                    painter = painterResource(R.drawable.history_toggle_off_24px),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = item.searchText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AppIconButton(onClick = { onDelete(item) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_close_24),
                        contentDescription = stringResource(R.string.delete),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsContent(
    resultsState: SearchResultsState,
    onEvent: (SearchUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing

    when (resultsState) {
        is SearchResultsState.Idle -> Unit

        is SearchResultsState.Loading -> {
            LoadingState(showShimmer = true)
        }

        is SearchResultsState.Failure -> {
            ErrorState(
                message = resultsState.errorText,
                retryLabel = stringResource(R.string.reload_error),
                onRetry = { onEvent(SearchUiEvent.Retry) },
            )
        }

        is SearchResultsState.Grouped -> {
            if (resultsState.sections.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.no_episodes_found).replace("Episodes", "Results"),
                    subtitle = stringResource(R.string.search_hint),
                )
            } else {
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = if (isTv) spacing.tvOverscanVertical + spacing.xl else navBarBottom + 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.rowGap(isTv)),
                ) {
                    items(
                        items = resultsState.sections,
                        key = { it.list.name },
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
                                { onEvent(SearchUiEvent.ExpandProvider(section)) }
                            } else {
                                null
                            },
                            items = section.list.list,
                            key = { item -> "${section.list.name}_${item.url}_${item.name}" },
                        ) { item ->
                            SearchPosterCard(
                                item = item,
                                variant = variant,
                                onClick = { onEvent(SearchUiEvent.ClickMedia(item)) },
                            )
                        }
                    }
                }
            }
        }

        is SearchResultsState.Flat -> {
            if (resultsState.items.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.search),
                    subtitle = stringResource(R.string.search_hint),
                )
            } else {
                val gutter = spacing.gridGutter(isTv)
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 112.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal(isTv),
                        end = spacing.screenHorizontal(isTv),
                        bottom = if (isTv) spacing.tvOverscanVertical + spacing.xl else navBarBottom + 96.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gutter),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    items(
                        items = resultsState.items,
                        key = { "${it.apiName}_${it.url}_${it.name}" },
                    ) { item ->
                        SearchPosterCard(
                            item = item,
                            variant = PosterCardVariant.Poster,
                            onClick = { onEvent(SearchUiEvent.ClickMedia(item)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPosterCard(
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
