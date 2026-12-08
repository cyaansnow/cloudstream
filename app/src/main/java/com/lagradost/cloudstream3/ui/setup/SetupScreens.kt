package com.lagradost.cloudstream3.ui.setup

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.GlassCard
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.theme.CloudStreamTheme

@Immutable
data class SetupChoiceItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
)

@Composable
fun SetupStepScaffold(
    step: Int,
    totalSteps: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes headerIconRes: Int? = null,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.screenHorizontal(isTv),
                    vertical = if (isTv) spacing.tvOverscanVertical else spacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            if (totalSteps > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    for (idx in 1..totalSteps) {
                        val active = idx <= step
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CloudStreamTheme.shapes.pill)
                                .background(
                                    if (active) colors.primary else colors.onBackground.copy(alpha = 0.16f),
                                ),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (headerIconRes != null) {
                    Image(
                        painter = painterResource(headerIconRes),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            content()
        }

        GlassSurface(
            shape = CloudStreamTheme.shapes.sheet,
            alpha = 0.88f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = spacing.screenHorizontal(isTv),
                        vertical = spacing.md,
                    ),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!secondaryLabel.isNullOrBlank() && onSecondary != null) {
                    AppButton(
                        text = secondaryLabel,
                        onClick = onSecondary,
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                AppButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    style = AppButtonStyle.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun SetupSingleSelectScreen(
    step: Int,
    totalSteps: Int,
    title: String,
    items: List<SetupChoiceItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    subtitle: String? = null,
    @DrawableRes headerIconRes: Int? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    SetupStepScaffold(
        step = step,
        totalSteps = totalSteps,
        title = title,
        subtitle = subtitle,
        headerIconRes = headerIconRes,
        primaryLabel = primaryLabel,
        onPrimary = onPrimary,
        secondaryLabel = secondaryLabel,
        onSecondary = onSecondary,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal(isTv),
                vertical = spacing.xs,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            itemsIndexed(
                items = items,
                key = { index, item -> "${index}_${item.id}" },
            ) { index, item ->
                val isSelected = index == selectedIndex
                GlassCard(
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = colors.primary,
                                    shape = CloudStreamTheme.shapes.card,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!item.subtitle.isNullOrBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_check_24_listview),
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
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
fun SetupMultiSelectScreen(
    step: Int,
    totalSteps: Int,
    title: String,
    items: List<SetupChoiceItem>,
    selectedIndices: Set<Int>,
    onToggle: (Int) -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    subtitle: String? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    SetupStepScaffold(
        step = step,
        totalSteps = totalSteps,
        title = title,
        subtitle = subtitle,
        primaryLabel = primaryLabel,
        onPrimary = onPrimary,
        secondaryLabel = secondaryLabel,
        onSecondary = onSecondary,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal(isTv),
                vertical = spacing.xs,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            itemsIndexed(
                items = items,
                key = { index, item -> "${index}_${item.id}" },
            ) { index, item ->
                val isSelected = index in selectedIndices
                GlassCard(
                    onClick = { onToggle(index) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = colors.primary,
                                    shape = CloudStreamTheme.shapes.card,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggle(index) },
                            colors = CheckboxDefaults.colors(checkedColor = colors.primary),
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SetupExtensionsScreen(
    step: Int,
    totalSteps: Int,
    repositories: List<RepositoryData>,
    onDownloadRepo: (RepositoryData) -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    SetupStepScaffold(
        step = step,
        totalSteps = totalSteps,
        title = stringResource(R.string.extensions),
        subtitle = stringResource(R.string.setup_extensions_subtext),
        primaryLabel = primaryLabel,
        onPrimary = onPrimary,
        secondaryLabel = secondaryLabel,
        onSecondary = onSecondary,
    ) {
        if (repositories.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.extensions),
                subtitle = stringResource(R.string.blank_repo_message),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = spacing.screenHorizontal(isTv),
                    vertical = spacing.xs,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                itemsIndexed(
                    items = repositories,
                    key = { index, repo -> "${index}_${repo.url}" },
                ) { _, repo ->
                    GlassCard(
                        onClick = { onDownloadRepo(repo) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = repo.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = repo.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            AppIconButton(
                                onClick = { onDownloadRepo(repo) },
                                containerColor = colors.primary.copy(alpha = 0.16f),
                                contentColor = colors.primary,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_circle_down_24px),
                                    contentDescription = null,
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
