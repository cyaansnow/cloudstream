package com.mihon.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.mihon.presentation.settings.widget.PreferenceGroupHeader
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val state = rememberLazyListState()
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = items.findHighlightedIndex(highlightKey)
            if (i >= 0) {
                delay(0.5.seconds)
                state.animateScrollToItem(i)
            }
            SearchableSettings.highlightKey = null
        }
    }

    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val cardShape = CloudStreamTheme.shapes.card
    val layoutDirection = LocalLayoutDirection.current
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection),
        top = contentPadding.calculateTopPadding(),
        end = contentPadding.calculateEndPadding(layoutDirection),
        bottom = contentPadding.calculateBottomPadding() + if (isTv) spacing.tvOverscanVertical else spacing.xxl,
    )

    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = resolvedPadding,
    ) {
        items.fastForEachIndexed { i, preference ->
            when (preference) {
                // Create Preference Group inside a styled surfaceContainer card
                is Preference.PreferenceGroup -> {
                    if (!preference.enabled) return@fastForEachIndexed
                    val visibleItems = preference.preferenceItems.filter { it.enabled }
                    if (visibleItems.isEmpty()) return@fastForEachIndexed

                    item {
                        PreferenceGroupHeader(title = preference.title)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal(isTv))
                                .glassSurface(shape = cardShape),
                        ) {
                            visibleItems.fastForEachIndexed { itemIdx, item ->
                                PreferenceItem(
                                    item = item,
                                    highlightKey = highlightKey,
                                )
                                if (itemIdx < visibleItems.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = colors.border,
                                        modifier = Modifier.padding(horizontal = spacing.md),
                                    )
                                }
                            }
                        }
                        if (i < items.lastIndex) {
                            Spacer(modifier = Modifier.height(spacing.xs))
                        }
                    }
                }

                // Create Standalone Preference Item inside a styled glass card
                is Preference.PreferenceItem<*, *> -> item {
                    if (!preference.enabled) return@item
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = spacing.screenHorizontal(isTv),
                                vertical = spacing.xxs,
                            )
                            .glassSurface(shape = cardShape),
                    ) {
                        PreferenceItem(
                            item = preference,
                            highlightKey = highlightKey,
                        )
                    }
                }
            }
        }
    }
}

private fun List<Preference>.findHighlightedIndex(highlightKey: String): Int {
    var index = 0
    for (pref in this) {
        when (pref) {
            is Preference.PreferenceGroup -> {
                if (!pref.enabled) continue
                val visibleItems = pref.preferenceItems.filter { it.enabled }
                if (visibleItems.isEmpty()) continue
                if (visibleItems.any { it.title == highlightKey }) {
                    return index
                }
                index++
            }
            is Preference.PreferenceItem<*, *> -> {
                if (!pref.enabled) continue
                if (pref.title == highlightKey) {
                    return index
                }
                index++
            }
        }
    }
    return -1
}
