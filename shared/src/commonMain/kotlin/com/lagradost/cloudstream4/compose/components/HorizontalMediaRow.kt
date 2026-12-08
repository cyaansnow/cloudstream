package com.lagradost.cloudstream4.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Composable
fun HorizontalMediaRow(
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val spacing = CloudStreamTheme.spacing

    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            SectionHeader(
                title = title,
                actionText = actionText,
                onActionClick = onActionClick,
            )
            Spacer(modifier = Modifier.height(spacing.sm))
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
            horizontalArrangement = Arrangement.spacedBy(spacing.cardGap(isTv)),
            content = content,
        )
    }
}

@Composable
fun <T> HorizontalMediaRow(
    items: List<T>,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    key: ((item: T) -> Any)? = null,
    itemContent: @Composable (item: T) -> Unit,
) {
    HorizontalMediaRow(
        modifier = modifier,
        title = title,
        actionText = actionText,
        onActionClick = onActionClick,
    ) {
        items(
            items = items,
            key = key,
        ) { item ->
            itemContent(item)
        }
    }
}
