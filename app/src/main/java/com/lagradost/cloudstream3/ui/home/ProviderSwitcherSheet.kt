package com.lagradost.cloudstream3.ui.home

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.CommonActivity
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.ComposeDialogHelper
import com.lagradost.cloudstream3.utils.SubtitleHelper.getFlagFromIso
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

data class ProviderSwitcherOption(
    val api: MainAPI,
    val displayName: String,
    val flag: String?,
    val isPinned: Boolean,
    val plugin: Plugin?,
)

fun MainAPI?.getProviderIconUrl(size: Int = 64): String? {
    val rawUrl = this?.mainUrl?.trim()?.takeIf { it.isNotBlank() && it != "NONE" } ?: return null
    val host = runCatching { Uri.parse(rawUrl).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return "https://www.google.com/s2/favicons?domain=$host&sz=$size"
}

@Composable
fun ProviderLogoIcon(
    iconUrl: String?,
    size: Dp = 20.dp,
    fallbackTint: Color = CloudStreamTheme.colors.primary,
    modifier: Modifier = Modifier,
) {
    var isLoaded by remember(iconUrl) { mutableStateOf(false) }
    var loadFailed by remember(iconUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (!isLoaded) {
            Icon(
                painter = painterResource(R.drawable.cloud_2),
                contentDescription = null,
                tint = fallbackTint,
                modifier = Modifier.size(size),
            )
        }
        if (!iconUrl.isNullOrBlank() && !loadFailed) {
            AsyncImage(
                model = iconUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { isLoaded = true },
                onError = { loadFailed = true },
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProviderSwitcherSheet(
    title: String,
    availableTypes: List<TvType>,
    initialSelectedTypes: List<TvType>,
    isMultiSelect: Boolean,
    initialSelectedApiName: String? = null,
    initialSelectedApiNames: Set<String> = emptySet(),
    computeItems: (selectedTypes: List<TvType>) -> List<ProviderSwitcherOption>,
    onTypesChanged: (List<TvType>) -> Unit,
    onTogglePin: ((String) -> Unit)? = null,
    onSelectSingle: ((String) -> Unit)? = null,
    onConfirmMulti: ((Set<String>) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    val selectedTypes = remember {
        mutableStateListOf<TvType>().apply { addAll(initialSelectedTypes) }
    }
    var pinRevision by remember { mutableStateOf(0) }
    val items = remember(selectedTypes.toList(), pinRevision) {
        computeItems(selectedTypes.toList())
    }
    val selectedMulti = remember {
        mutableStateListOf<String>().apply { addAll(initialSelectedApiNames) }
    }

    GlassModalSheet(
        onDismissRequest = onDismiss,
        title = title,
    ) {
        if (availableTypes.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                contentPadding = PaddingValues(vertical = spacing.xxs),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(availableTypes) { type ->
                    val selected = selectedTypes.contains(type)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) selectedTypes.remove(type) else selectedTypes.add(type)
                            onTypesChanged(selectedTypes.toList())
                        },
                        label = {
                            Text(
                                text = type.name,
                                maxLines = 1,
                            )
                        },
                        shape = CloudStreamTheme.shapes.pill,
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
                            shape = CloudStreamTheme.shapes.pill,
                            focusedScale = if (isTv) 1.03f else 1.0f,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.xs))
            HorizontalDivider(thickness = 1.dp, color = colors.border)
            Spacer(modifier = Modifier.height(spacing.xs))
        }

        if (isMultiSelect && items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${selectedMulti.size}/${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                AppButton(
                    text = stringResource(R.string.select_all),
                    style = AppButtonStyle.Text,
                    onClick = {
                        selectedMulti.clear()
                        selectedMulti.addAll(items.map { it.api.name })
                    },
                )
                AppButton(
                    text = "Clear",
                    style = AppButtonStyle.Text,
                    onClick = {
                        selectedMulti.clear()
                    },
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp),
        ) {
            items(
                items = items,
                key = { it.api.name },
            ) { option ->
                val isSelected = if (isMultiSelect) {
                    selectedMulti.contains(option.api.name)
                } else {
                    option.api.name == initialSelectedApiName
                }
                val rowShape = CloudStreamTheme.shapes.button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocus(
                            shape = rowShape,
                            focusedScale = if (isTv) 1.02f else 1.0f,
                        )
                        .clip(rowShape)
                        .background(
                            if (isSelected) colors.primary.copy(alpha = 0.16f)
                            else Color.Transparent,
                        )
                        .combinedClickable(
                            onClick = {
                                if (isMultiSelect) {
                                    if (selectedMulti.contains(option.api.name)) {
                                        selectedMulti.remove(option.api.name)
                                    } else {
                                        selectedMulti.add(option.api.name)
                                    }
                                } else {
                                    onSelectSingle?.invoke(option.api.name)
                                    onDismiss()
                                }
                            },
                            onLongClick = {
                                if (onTogglePin != null) {
                                    onTogglePin(option.api.name)
                                    pinRevision++
                                }
                            },
                        )
                        .padding(horizontal = spacing.sm, vertical = spacing.xs),
                ) {
                    if (isMultiSelect) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.primary,
                                uncheckedColor = colors.onSurfaceVariant,
                                checkmarkColor = Color.White,
                            ),
                        )
                    } else {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primary,
                                unselectedColor = colors.onSurfaceVariant,
                            ),
                        )
                    }

                    Spacer(modifier = Modifier.width(spacing.xs))

                    ProviderLogoIcon(
                        iconUrl = option.api.getProviderIconUrl(),
                        size = 20.dp,
                        fallbackTint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.width(spacing.xs))

                    if (!option.flag.isNullOrBlank()) {
                        Text(
                            text = option.flag,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                    }

                    Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isSelected) colors.onBackground else colors.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (option.isPinned) {
                        Icon(
                            painter = painterResource(R.drawable.pin_ic),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                    }

                    val settingsFn = option.plugin?.openSettings
                    if (settingsFn != null && !isLayout(TV)) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        AppIconButton(
                            onClick = {
                                try {
                                    settingsFn.invoke(context)
                                } catch (_: Throwable) {
                                }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_tune_24),
                                contentDescription = stringResource(R.string.title_settings),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isMultiSelect) {
            Spacer(modifier = Modifier.height(spacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.End),
            ) {
                AppButton(
                    text = stringResource(R.string.cancel),
                    style = AppButtonStyle.Secondary,
                    onClick = onDismiss,
                )
                AppButton(
                    text = stringResource(R.string.ok),
                    style = AppButtonStyle.Primary,
                    onClick = {
                        onConfirmMulti?.invoke(selectedMulti.toSet())
                        onDismiss()
                    },
                )
            }
        }
    }
}

fun Context.showSingleProviderSwitcherSheet(
    title: String,
    validAPIs: List<MainAPI>,
    selectedApiName: String?,
    availableTypes: List<TvType>,
    initialSelectedTypes: List<TvType>,
    isMultiLang: Boolean,
    getDisplayName: (String) -> String,
    computeItems: (List<TvType>) -> Pair<List<MainAPI>, Set<String>>,
    onTypesChanged: (List<TvType>) -> Unit,
    onTogglePin: (String) -> Unit,
    onSelect: (String) -> Unit,
) {
    val act = (this as? Activity) ?: CommonActivity.activity ?: return
    ComposeDialogHelper.run {
        act.showComposeHostDialog { dismiss ->
            ProviderSwitcherSheet(
                title = title,
                availableTypes = availableTypes,
                initialSelectedTypes = initialSelectedTypes,
                isMultiSelect = false,
                initialSelectedApiName = selectedApiName,
                computeItems = { types ->
                    val (apis, pinned) = computeItems(types)
                    apis.map { api ->
                        val plugin = api.sourcePlugin?.let { PluginManager.plugins[it] } as? Plugin
                        ProviderSwitcherOption(
                            api = api,
                            displayName = getDisplayName(api.name),
                            flag = if (isMultiLang) getFlagFromIso(api.lang) else null,
                            isPinned = pinned.contains(api.name),
                            plugin = plugin,
                        )
                    }
                },
                onTypesChanged = onTypesChanged,
                onTogglePin = onTogglePin,
                onSelectSingle = onSelect,
                onDismiss = dismiss,
            )
        }
    }
}

fun Context.showMultiProviderSwitcherSheet(
    title: String,
    availableTypes: List<TvType>,
    initialSelectedTypes: List<TvType>,
    initialSelectedApis: Set<String>,
    isMultiLang: Boolean,
    computeItems: (List<TvType>) -> List<MainAPI>,
    onTypesChanged: (List<TvType>) -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    val act = (this as? Activity) ?: CommonActivity.activity ?: return
    ComposeDialogHelper.run {
        act.showComposeHostDialog { dismiss ->
            ProviderSwitcherSheet(
                title = title,
                availableTypes = availableTypes,
                initialSelectedTypes = initialSelectedTypes,
                isMultiSelect = true,
                initialSelectedApiNames = initialSelectedApis,
                computeItems = { types ->
                    computeItems(types).map { api ->
                        val plugin = api.sourcePlugin?.let { PluginManager.plugins[it] } as? Plugin
                        ProviderSwitcherOption(
                            api = api,
                            displayName = api.name,
                            flag = if (isMultiLang) getFlagFromIso(api.lang) else null,
                            isPinned = false,
                            plugin = plugin,
                        )
                    }
                },
                onTypesChanged = onTypesChanged,
                onConfirmMulti = onConfirm,
                onDismiss = dismiss,
            )
        }
    }
}
