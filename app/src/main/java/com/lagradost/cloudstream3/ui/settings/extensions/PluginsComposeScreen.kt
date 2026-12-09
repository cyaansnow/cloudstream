package com.lagradost.cloudstream3.ui.settings.extensions

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter.formatFileSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.PluginWrapper
import com.lagradost.cloudstream3.utils.SubtitleHelper.getNameNextToFlagEmoji
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.EmptyState
import com.lagradost.cloudstream4.compose.components.SearchBar
import com.lagradost.cloudstream4.compose.components.TopAppBar
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL

private enum class ProviderHealthStatus {
    Checking,
    Online,
    Cloudflare,
    Down,
}

private data class ProviderHealthResult(
    val status: ProviderHealthStatus,
    val mainUrl: String,
)

private fun resolvePluginMainUrl(data: PluginViewData): String? {
    val meta = data.pluginWrapper.plugin
    val apis = synchronized(APIHolder.apis) { APIHolder.apis.toList() }
    val matched = apis.firstOrNull { api ->
        val src = api.sourcePlugin
        (!src.isNullOrBlank() && (
            src.endsWith("/${meta.internalName}.cs3", ignoreCase = true) ||
                src.contains(meta.internalName, ignoreCase = true)
            )) || api.name.equals(meta.name.removeSuffix("Provider"), ignoreCase = true)
    }
    return matched?.mainUrl?.trim()?.takeIf { it.startsWith("http") }
}

private fun probeProviderUrl(url: String): ProviderHealthStatus {
    return runCatching {
        fun doRequest(method: String): Pair<Int, String?> {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                instanceFollowRedirects = true
                connectTimeout = 4_500
                readTimeout = 4_500
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
                )
            }
            val code = conn.responseCode
            val server = conn.getHeaderField("Server")
            val cfMitigated = conn.getHeaderField("cf-mitigated")
            conn.disconnect()
            return code to (cfMitigated ?: server)
        }

        var (code, headerHint) = doRequest("HEAD")
        if (code == 405 || code == 501) {
            val getRes = doRequest("GET")
            code = getRes.first
            headerHint = getRes.second
        }

        val isCf = (code == 403 || code == 503) &&
            (headerHint?.contains("cloudflare", ignoreCase = true) == true ||
                headerHint?.contains("challenge", ignoreCase = true) == true)

        when {
            isCf -> ProviderHealthStatus.Cloudflare
            code in 200..399 -> ProviderHealthStatus.Online
            code == 403 || code == 429 -> ProviderHealthStatus.Cloudflare
            else -> ProviderHealthStatus.Down
        }
    }.getOrDefault(ProviderHealthStatus.Down)
}

@Composable
fun PluginsComposeScreen(
    title: String,
    isLocal: Boolean,
    query: String,
    selectedTypes: Set<String>,
    plugins: List<PluginViewData>,
    scrollToTopTrigger: Int,
    showDownloadAll: Boolean,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleType: (TvType) -> Unit,
    onLanguageFilter: () -> Unit,
    onDownloadAll: () -> Unit,
    onPluginAction: (PluginWrapper) -> Unit,
    onPluginDetails: (PluginViewData) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val listState = rememberLazyListState()
    val navBottomPadding = if (isTv) spacing.tvOverscanVertical
    else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + spacing.lg
    val scope = rememberCoroutineScope()
    val healthResults = remember { mutableStateMapOf<String, ProviderHealthResult>() }
    var healthJob by remember { mutableStateOf<Job?>(null) }
    val isCheckingHealth = healthJob?.isActive == true

    fun toggleHealthCheck() {
        if (isCheckingHealth) {
            healthJob?.cancel()
            healthJob = null
            return
        }
        val targets = plugins.mapNotNull { item ->
            if (!item.isDownloaded) return@mapNotNull null
            val url = resolvePluginMainUrl(item) ?: return@mapNotNull null
            val key = "${item.pluginWrapper.repositoryData.url}_${item.pluginWrapper.plugin.internalName}"
            Triple(key, url, item)
        }
        if (targets.isEmpty()) return

        targets.forEach { (key, url, _) ->
            healthResults[key] = ProviderHealthResult(ProviderHealthStatus.Checking, url)
        }

        healthJob = scope.launch {
            val semaphore = Semaphore(3)
            withContext(Dispatchers.IO) {
                coroutineScope {
                    targets.mapIndexed { idx, (key, url, _) ->
                        async {
                            delay(idx * 80L)
                            semaphore.withPermit {
                                val status = withTimeoutOrNull(5_500L) {
                                    probeProviderUrl(url)
                                } ?: ProviderHealthStatus.Down
                                healthResults[key] = ProviderHealthResult(status, url)
                            }
                        }
                    }.awaitAll()
                }
            }
            healthJob = null
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TopAppBar(
            title = title,
            navigationIcon = {
                AppIconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            actions = {
                if (plugins.any { it.isDownloaded }) {
                    AppButton(
                        text = if (isCheckingHealth) "Stop" else "Check",
                        onClick = { toggleHealthCheck() },
                        style = if (isCheckingHealth) AppButtonStyle.Primary else AppButtonStyle.Secondary,
                    )
                }
                if (!isLocal) {
                    AppIconButton(onClick = onLanguageFilter) {
                        Icon(
                            painter = painterResource(R.drawable.plugin_lang),
                            contentDescription = stringResource(R.string.extension_language),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (showDownloadAll) {
                        AppIconButton(onClick = onDownloadAll) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_circle_down_24px),
                                contentDescription = stringResource(R.string.download),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            },
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        SearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.search_hint),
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

        if (!isLocal) {
            Spacer(modifier = Modifier.height(spacing.xs))
            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.screenHorizontal(isTv)),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                items(TvType.entries) { tvType ->
                    val selected = selectedTypes.contains(tvType.name)
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleType(tvType) },
                        label = { Text(text = tvType.name) },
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
        }

        Spacer(modifier = Modifier.height(spacing.xs))

        if (plugins.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.no_plugins_found_error),
                subtitle = query.takeIf { it.isNotBlank() },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal(isTv),
                    end = spacing.screenHorizontal(isTv),
                    top = spacing.xs,
                    bottom = navBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                modifier = Modifier.weight(1f),
            ) {
                items(
                    items = plugins,
                    key = { "${it.pluginWrapper.repositoryData.url}_${it.pluginWrapper.plugin.internalName}" },
                ) { item ->
                    val itemKey = "${item.pluginWrapper.repositoryData.url}_${item.pluginWrapper.plugin.internalName}"
                    PluginRowCard(
                        data = item,
                        health = healthResults[itemKey],
                        onAction = { onPluginAction(item.pluginWrapper) },
                        onClick = { onPluginDetails(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginRowCard(
    data: PluginViewData,
    health: ProviderHealthResult? = null,
    onAction: () -> Unit,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val isTv = CloudStreamTheme.isTv
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val cardShape = CloudStreamTheme.shapes.card
    val meta = data.pluginWrapper.plugin
    val iconUrl = meta.iconUrl?.replace("%size%", "128")?.replace("%exact_size%", "128")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocus(
                shape = cardShape,
                focusedScale = if (isTv) 1.02f else 1.0f,
            )
            .glassSurface(shape = cardShape)
            .clickable(onClick = onClick)
            .padding(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CloudStreamTheme.shapes.squircle)
                .background(colors.surface)
                .border(1.dp, colors.border, CloudStreamTheme.shapes.squircle),
            contentAlignment = Alignment.Center,
        ) {
            if (!iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = iconUrl,
                    contentDescription = meta.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_extension_24),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = meta.name.removeSuffix("Provider"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                meta.language?.let { lang ->
                    Text(
                        text = getNameNextToFlagEmoji(lang) ?: lang,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (!meta.description.isNullOrBlank()) {
                Text(
                    text = meta.description ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (health != null) {
                val statusColor = when (health.status) {
                    ProviderHealthStatus.Online -> Color(0xFF22C55E)
                    ProviderHealthStatus.Cloudflare -> Color(0xFFF59E0B)
                    ProviderHealthStatus.Down -> Color(0xFFEF4444)
                    ProviderHealthStatus.Checking -> colors.onSurfaceVariant
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(health.mainUrl)))
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = health.mainUrl.removePrefix("https://").removePrefix("http://").trimEnd('/'),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AppIconButton(onClick = onAction) {
            Icon(
                painter = painterResource(
                    if (data.isDownloaded) R.drawable.delete_24px
                    else R.drawable.arrow_circle_down_24px,
                ),
                contentDescription = null,
                tint = if (data.isDownloaded) colors.ongoing else colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun PluginDetailsComposeSheet(
    data: PluginViewData,
    votes: Int,
    hasVoted: Boolean,
    canVote: Boolean,
    onVote: () -> Unit,
    onOpenRepo: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val meta = data.pluginWrapper.plugin
    val iconUrl = meta.iconUrl?.replace("%size%", "128")?.replace("%exact_size%", "128")
    val statuses = stringArrayResource(R.array.extension_statuses)
    val statusText = statuses.getOrNull(meta.status) ?: ""
    val sizeText = meta.fileSize?.let { formatFileSize(context, it) }
        ?: stringResource(R.string.no_data)
    val authorsText = if (meta.authors.isEmpty()) stringResource(R.string.no_data)
    else meta.authors.joinToString(", ")
    val typesText = if (meta.tvTypes.isNullOrEmpty()) stringResource(R.string.no_data)
    else meta.tvTypes?.joinToString(", ") ?: ""
    val langText = meta.language?.let { getNameNextToFlagEmoji(it) ?: it }
        ?: stringResource(R.string.no_data)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = CloudStreamTheme.shapes.sheet, alpha = 0.94f)
            .padding(horizontal = spacing.lg)
            .padding(bottom = spacing.lg)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = spacing.sm)
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.onBackground.copy(alpha = 0.28f)),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CloudStreamTheme.shapes.squircle)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CloudStreamTheme.shapes.squircle),
                contentAlignment = Alignment.Center,
            ) {
                if (!iconUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = iconUrl,
                        contentDescription = meta.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_extension_24),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meta.name.removeSuffix("Provider"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                )
                Text(
                    text = "v${meta.version} • $statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CloudStreamTheme.shapes.pill)
                    .clickable(enabled = canVote, onClick = onVote)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_thumb_up_24),
                    contentDescription = null,
                    tint = if (hasVoted) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(spacing.xxs))
                Text(
                    text = votes.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasVoted) colors.primary else colors.onBackground,
                )
            }
        }

        Text(
            text = meta.description ?: stringResource(R.string.no_data),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        HorizontalDivider(thickness = 1.dp, color = colors.border)

        PluginDetailRow(stringResource(R.string.extension_authors), authorsText)
        PluginDetailRow(stringResource(R.string.extension_size), sizeText)
        PluginDetailRow(stringResource(R.string.extension_types), typesText)
        PluginDetailRow(stringResource(R.string.extension_language), langText)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            if (onOpenSettings != null) {
                AppButton(
                    text = stringResource(R.string.title_settings),
                    style = AppButtonStyle.Secondary,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                )
            }
            if (meta.repositoryUrl != null) {
                AppButton(
                    text = stringResource(R.string.result_open_in_browser),
                    style = AppButtonStyle.Primary,
                    onClick = onOpenRepo,
                    modifier = Modifier.weight(1f),
                )
            } else {
                AppButton(
                    text = stringResource(R.string.dismiss),
                    style = AppButtonStyle.Secondary,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PluginDetailRow(label: String, value: String) {
    val colors = CloudStreamTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(CloudStreamTheme.spacing.md))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
