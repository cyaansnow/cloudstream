package com.lagradost.cloudstream3.ui.library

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.ErrorState
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.components.PosterCard
import com.lagradost.cloudstream4.compose.components.SearchBar
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Immutable
data class LibraryPageTab(
    val title: String,
    val items: List<SyncAPI.LibraryItem>,
)

@Immutable
sealed interface LibraryContentState {
    data object Loading : LibraryContentState
    data class Success(val tabs: List<LibraryPageTab>) : LibraryContentState
    data class Failure(val errorText: String) : LibraryContentState
}

@Immutable
data class LibraryUiState(
    val currentApiName: String = "",
    val canSwitchList: Boolean = false,
    val canOpenWithSettings: Boolean = true,
    val showRandomButton: Boolean = false,
    val hasAccounts: Boolean = false,
    val searchQuery: String = "",
    val selectedTabIndex: Int = 0,
    val contentState: LibraryContentState = LibraryContentState.Loading,
)

sealed interface LibraryUiEvent {
    data object SwitchLibrary : LibraryUiEvent
    data object OpenWithSettings : LibraryUiEvent
    data object OpenSort : LibraryUiEvent
    data object OpenRandom : LibraryUiEvent
    data class QueryChanged(val query: String) : LibraryUiEvent
    data class SubmitSearch(val query: String) : LibraryUiEvent
    data object ClearQuery : LibraryUiEvent
    data class SelectTab(val index: Int) : LibraryUiEvent
    data class ClickItem(val item: SyncAPI.LibraryItem) : LibraryUiEvent
    data class ShowItemMetadata(val item: SyncAPI.LibraryItem) : LibraryUiEvent
    data object Retry : LibraryUiEvent
}

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onEvent: (LibraryUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Spacer(modifier = Modifier.height(if (isTv) spacing.tvOverscanVertical else spacing.sm))

        LibraryHeaderBar(
            state = state,
            onEvent = onEvent,
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        SearchBar(
            query = state.searchQuery,
            onQueryChange = { onEvent(LibraryUiEvent.QueryChanged(it)) },
            placeholder = stringResource(R.string.search_hint),
            onSearch = { onEvent(LibraryUiEvent.SubmitSearch(state.searchQuery)) },
            onClear = { onEvent(LibraryUiEvent.ClearQuery) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.search_icon),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal(isTv)),
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        AnimatedContent(
            targetState = state.contentState,
            contentKey = { it::class },
            label = "libraryContentState",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { content ->
            when (content) {
                is LibraryContentState.Loading -> {
                    LoadingState(showShimmer = true)
                }

                is LibraryContentState.Failure -> {
                    ErrorState(
                        message = content.errorText,
                        retryLabel = stringResource(R.string.reload_error),
                        onRetry = { onEvent(LibraryUiEvent.Retry) },
                    )
                }

                is LibraryContentState.Success -> {
                    val tabs = content.tabs
                    val allEmpty = tabs.all { it.items.isEmpty() }

                    if (tabs.isEmpty() || allEmpty) {
                        val emptyMsgRes = if (state.hasAccounts) {
                            R.string.empty_library_logged_in_message
                        } else {
                            R.string.empty_library_no_accounts_message
                        }
                        EmptyState(
                            title = stringResource(R.string.library),
                            subtitle = stringResource(emptyMsgRes),
                            actionLabel = if (state.canSwitchList) {
                                stringResource(R.string.select_library)
                            } else {
                                null
                            },
                            onActionClick = if (state.canSwitchList) {
                                { onEvent(LibraryUiEvent.SwitchLibrary) }
                            } else {
                                null
                            },
                        )
                    } else {
                        val safeIndex = state.selectedTabIndex.coerceIn(0, tabs.lastIndex)
                        Column(modifier = Modifier.fillMaxSize()) {
                            LibraryTabsRow(
                                tabs = tabs,
                                selectedIndex = safeIndex,
                                onSelectTab = { onEvent(LibraryUiEvent.SelectTab(it)) },
                            )

                            Spacer(modifier = Modifier.height(spacing.sm))

                            val currentTab = tabs[safeIndex]
                            if (currentTab.items.isEmpty()) {
                                EmptyState(
                                    title = currentTab.title,
                                    subtitle = stringResource(R.string.empty_library_logged_in_message),
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                LibraryItemsGrid(
                                    items = currentTab.items,
                                    onClick = { onEvent(LibraryUiEvent.ClickItem(it)) },
                                    onShowMetadata = { onEvent(LibraryUiEvent.ShowItemMetadata(it)) },
                                    modifier = Modifier.weight(1f),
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
private fun LibraryHeaderBar(
    state: LibraryUiState,
    onEvent: (LibraryUiEvent) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    val currentTabHasItems = (state.contentState as? LibraryContentState.Success)?.let { success ->
        val safeIdx = state.selectedTabIndex.coerceIn(0, (success.tabs.size - 1).coerceAtLeast(0))
        success.tabs.getOrNull(safeIdx)?.items?.isNotEmpty() == true
    } ?: false

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal(isTv)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.library),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (state.currentApiName.isNotBlank()) {
                val pillShape = CloudStreamTheme.shapes.pill
                Row(
                    modifier = Modifier
                        .tvFocus(
                            shape = pillShape,
                            focusedScale = if (isTv) 1.03f else 1.01f,
                        )
                        .clip(pillShape)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, pillShape)
                        .clickable { onEvent(LibraryUiEvent.SwitchLibrary) }
                        .padding(horizontal = spacing.sm, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = state.currentApiName,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_keyboard_arrow_down_24),
                        contentDescription = stringResource(R.string.select_library),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            if (state.showRandomButton && currentTabHasItems) {
                AppIconButton(onClick = { onEvent(LibraryUiEvent.OpenRandom) }) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle_24px),
                        contentDescription = stringResource(R.string.home_random),
                        tint = colors.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (state.canOpenWithSettings) {
                AppIconButton(onClick = { onEvent(LibraryUiEvent.OpenWithSettings) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_open_in_new_24),
                        contentDescription = stringResource(R.string.open_with),
                        tint = colors.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AppIconButton(onClick = { onEvent(LibraryUiEvent.OpenSort) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_sort_24),
                    contentDescription = stringResource(R.string.sort_by),
                    tint = colors.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LibraryTabsRow(
    tabs: List<LibraryPageTab>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val chipShape = CloudStreamTheme.shapes.chip

    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        itemsIndexed(
            items = tabs,
            key = { index, tab -> "${index}_${tab.title}" },
        ) { index, tab ->
            val selected = index == selectedIndex
            FilterChip(
                selected = selected,
                onClick = { onSelectTab(index) },
                label = {
                    Text(
                        text = "${tab.title} (${tab.items.size})",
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
private fun LibraryItemsGrid(
    items: List<SyncAPI.LibraryItem>,
    onClick: (SyncAPI.LibraryItem) -> Unit,
    onShowMetadata: (SyncAPI.LibraryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val gutter = spacing.gridGutter(isTv)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTv) 150.dp else 112.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal(isTv),
            end = spacing.screenHorizontal(isTv),
            bottom = if (isTv) spacing.tvOverscanVertical + spacing.xl else navBarBottom + 96.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(gutter),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        items(
            items = items,
            key = { "${it.syncId}_${it.url}_${it.name}" },
        ) { item ->
            val completed = item.episodesCompleted
            val total = item.episodesTotal
            val progress = if (completed != null && total != null && total > 0) {
                (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
            val epBadge = completed?.let { done ->
                if (total != null && total > 0) "$done/$total" else "EP $done"
            }

            Box {
                PosterCard(
                    title = item.name,
                    imageUrl = item.posterUrl,
                    onClick = { onClick(item) },
                    topStartBadge = epBadge,
                    progress = progress,
                )

                AppIconButton(
                    onClick = { onShowMetadata(item) },
                    containerColor = colors.scrim,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_outline_info_24),
                        contentDescription = stringResource(R.string.home_more_info),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
