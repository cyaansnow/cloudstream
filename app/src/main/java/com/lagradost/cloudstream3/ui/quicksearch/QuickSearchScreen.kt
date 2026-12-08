package com.lagradost.cloudstream3.ui.quicksearch

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.HorizontalMediaRow
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.SearchBar
import com.lagradost.cloudstream4.theme.CloudStreamTheme

data class QuickSearchUiState(
    val query: String = "",
    val placeholder: String = "",
    val isSingleProvider: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val singleProviderItems: List<SearchResponse> = emptyList(),
    val hasNextPage: Boolean = false,
    val multiProviderSections: List<HomeViewModel.ExpandableHomepageList> = emptyList(),
)

sealed interface QuickSearchUiEvent {
    data class QueryChanged(val query: String) : QuickSearchUiEvent
    data class SubmitSearch(val query: String) : QuickSearchUiEvent
    data object Back : QuickSearchUiEvent
    data class ClickResult(val item: SearchResponse) : QuickSearchUiEvent
    data class ExpandSection(val list: HomeViewModel.ExpandableHomepageList) : QuickSearchUiEvent
    data object LoadMoreSingleProvider : QuickSearchUiEvent
}

@Composable
fun QuickSearchScreen(
    state: QuickSearchUiState,
    onEvent: (QuickSearchUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val navBottomPadding = if (isTv) spacing.tvOverscanVertical
    else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + spacing.lg

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Spacer(modifier = Modifier.height(if (isTv) spacing.tvOverscanVertical else spacing.sm))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal(isTv)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            if (!isTv) {
                AppIconButton(onClick = { onEvent(QuickSearchUiEvent.Back) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            SearchBar(
                query = state.query,
                onQueryChange = { onEvent(QuickSearchUiEvent.QueryChanged(it)) },
                onSearch = { onEvent(QuickSearchUiEvent.SubmitSearch(state.query)) },
                placeholder = state.placeholder.ifBlank { stringResource(R.string.search_hint) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search_icon),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }

        if (state.isLoading) {
            Spacer(modifier = Modifier.height(spacing.xs))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = colors.primary,
                trackColor = colors.surfaceVariant,
            )
        } else {
            Spacer(modifier = Modifier.height(spacing.sm))
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.errorMessage != null && state.singleProviderItems.isEmpty() && state.multiProviderSections.isEmpty() -> {
                    ErrorState(
                        message = state.errorMessage,
                        onRetry = { onEvent(QuickSearchUiEvent.SubmitSearch(state.query)) },
                    )
                }

                state.isLoading && state.singleProviderItems.isEmpty() && state.multiProviderSections.isEmpty() -> {
                    LoadingState(showShimmer = true)
                }

                state.isSingleProvider -> {
                    if (state.singleProviderItems.isEmpty() && state.query.isNotBlank() && !state.isLoading) {
                        EmptyState(
                            title = stringResource(R.string.no_data),
                            subtitle = state.query,
                        )
                    } else {
                        val gridState = rememberLazyGridState()
                        val shouldLoadMore by remember {
                            derivedStateOf {
                                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                state.hasNextPage && lastVisible >= state.singleProviderItems.lastIndex - 4
                            }
                        }
                        LaunchedEffect(shouldLoadMore) {
                            if (shouldLoadMore) {
                                onEvent(QuickSearchUiEvent.LoadMoreSingleProvider)
                            }
                        }

                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 112.dp),
                            contentPadding = PaddingValues(
                                start = spacing.screenHorizontal(isTv),
                                end = spacing.screenHorizontal(isTv),
                                top = spacing.xs,
                                bottom = navBottomPadding,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(spacing.gridGutter(isTv)),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = state.singleProviderItems,
                                key = { idx, item -> "${item.url}_$idx" },
                            ) { _, item ->
                                PosterCard(
                                    title = item.name,
                                    imageUrl = item.posterUrl,
                                    onClick = { onEvent(QuickSearchUiEvent.ClickResult(item)) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (state.multiProviderSections.isEmpty() && state.query.isNotBlank() && !state.isLoading) {
                        EmptyState(
                            title = stringResource(R.string.no_data),
                            subtitle = state.query,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                top = spacing.xs,
                                bottom = navBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(spacing.rowGap(isTv)),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = state.multiProviderSections,
                                key = { it.list.name },
                            ) { section ->
                                HorizontalMediaRow(
                                    items = section.list.list,
                                    title = section.list.name,
                                    actionText = stringResource(R.string.home_expanded_hide),
                                    onActionClick = { onEvent(QuickSearchUiEvent.ExpandSection(section)) },
                                    key = { item -> "${section.list.name}_${item.url}" },
                                ) { item ->
                                    PosterCard(
                                        title = item.name,
                                        imageUrl = item.posterUrl,
                                        onClick = { onEvent(QuickSearchUiEvent.ClickResult(item)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
