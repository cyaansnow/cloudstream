package com.lagradost.cloudstream3.ui.player.source_priority

import android.app.Dialog
import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.StyleRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.player.PlayerCompactButton
import com.lagradost.cloudstream3.ui.player.PlayerCompactIconButton
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream3.utils.txt
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

class SourcePriorityDialog(
    val ctx: Context,
    @StyleRes val themeRes: Int,
    val links: List<LinkSource>,
    private val profile: QualityDataHelper.QualityProfile,
    /**
     * Notify that the profile overview should be updated, for example if the name has been updated
     * Should not be called excessively.
     **/
    private val updatedCallback: () -> Unit
) : Dialog(ctx, themeRes) {
    override fun show() {
        val activity = ctx.getActivity() as? ComponentActivity
        window?.apply {
            setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            if (activity != null) {
                decorView.setViewTreeLifecycleOwner(activity)
                decorView.setViewTreeViewModelStoreOwner(activity)
                decorView.setViewTreeSavedStateRegistryOwner(activity)
            }
        }
        setCancelable(true)
        setCanceledOnTouchOutside(true)

        val composeView = ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            if (activity != null) {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
            }
            setContent {
                CloudStreamThemeAppSettings {
                    SourcePriorityDialogContent(
                        links = links,
                        profile = profile,
                        onOpenSettings = {
                            SourceProfileSettingsDialog(ctx, themeRes, profile.id).show()
                        },
                        onUpdated = updatedCallback,
                        onDismiss = { dismissSafe() },
                    )
                }
            }
        }

        setContentView(composeView)
        super.show()
    }
}

@Composable
private fun SourcePriorityDialogContent(
    links: List<LinkSource>,
    profile: QualityDataHelper.QualityProfile,
    onOpenSettings: () -> Unit,
    onUpdated: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = CloudStreamTheme.colors
    val typography = MaterialTheme.typography
    val spacing = CloudStreamTheme.spacing

    var profileName by remember(profile.id) {
        mutableStateOf(QualityDataHelper.getProfileName(profile.id).asString(context))
    }
    val profileNameHint = remember(profile.id) {
        txt(R.string.profile_number, profile.id).asString(context)
    }

    var sources by remember(profile.id, links) {
        mutableStateOf(
            links.map { link ->
                SourcePriority<Nothing?>(
                    null,
                    link.source,
                    QualityDataHelper.getSourcePriority(profile.id, link.source),
                )
            }.distinctBy { it.name }.sortedBy { -it.priority }
        )
    }

    var qualities by remember(profile.id) {
        mutableStateOf(
            Qualities.entries.mapNotNull { q ->
                val label = Qualities.getStringByIntFull(q.value).ifBlank { return@mapNotNull null }
                SourcePriority(
                    q,
                    label,
                    QualityDataHelper.getQualityPriority(profile.id, q),
                )
            }.sortedBy { -it.priority }
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showHelpOverlay by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .navigationBarsPadding()
            .imePadding()
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            shape = CloudStreamTheme.shapes.dialog,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .fillMaxHeight(0.92f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.source_priority),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(CloudStreamTheme.shapes.squircle)
                            .glassSurface(shape = CloudStreamTheme.shapes.squircle, alpha = 0.65f, borderAlpha = 0.16f)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (profileName.isEmpty()) {
                            Text(
                                text = profileNameHint,
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = profileName,
                            onValueChange = { profileName = it },
                            singleLine = true,
                            textStyle = typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                color = colors.onBackground,
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PlayerCompactIconButton(onClick = { showHelpOverlay = true }) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_help_outline_24),
                            contentDescription = stringResource(R.string.help),
                            tint = colors.onBackground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    PlayerCompactIconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.settings_icon_outline),
                            contentDescription = stringResource(R.string.title_settings),
                            tint = colors.onBackground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    PlayerCompactIconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_close_24),
                            contentDescription = stringResource(R.string.sort_close),
                            tint = colors.onBackground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PriorityTabChip(
                        label = stringResource(R.string.pick_source),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f),
                    )
                    PriorityTabChip(
                        label = stringResource(R.string.qualities),
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (selectedTab == 0) {
                        itemsIndexed(sources, key = { _, item -> item.name }) { index, item ->
                            PriorityStepperRow(
                                name = item.name,
                                priority = item.priority,
                                onDecrement = {
                                    sources = sources.toMutableList().also { list ->
                                        list[index] = item.copy(priority = item.priority - 1)
                                    }
                                },
                                onIncrement = {
                                    sources = sources.toMutableList().also { list ->
                                        list[index] = item.copy(priority = item.priority + 1)
                                    }
                                },
                            )
                        }
                    } else {
                        itemsIndexed(qualities, key = { _, item -> item.data.value }) { index, item ->
                            PriorityStepperRow(
                                name = item.name,
                                priority = item.priority,
                                onDecrement = {
                                    qualities = qualities.toMutableList().also { list ->
                                        list[index] = item.copy(priority = item.priority - 1)
                                    }
                                },
                                onIncrement = {
                                    qualities = qualities.toMutableList().also { list ->
                                        list[index] = item.copy(priority = item.priority + 1)
                                    }
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                ) {
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_close),
                        primary = false,
                        onClick = onDismiss,
                    )
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_save),
                        primary = true,
                        onClick = {
                            qualities.forEach {
                                QualityDataHelper.setQualityPriority(profile.id, it.data, it.priority)
                            }
                            sources.forEach {
                                QualityDataHelper.setSourcePriority(profile.id, it.name, it.priority)
                            }
                            qualities = qualities.sortedBy { -it.priority }
                            sources = sources.sortedBy { -it.priority }

                            val trimmed = profileName
                            if (trimmed.isBlank()) {
                                QualityDataHelper.setProfileName(profile.id, null)
                            } else {
                                QualityDataHelper.setProfileName(profile.id, trimmed)
                            }
                            onUpdated()
                        },
                    )
                }
            }
        }

        if (showHelpOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showHelpOverlay = false },
                    )
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.sheet,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Text(
                            text = stringResource(R.string.help),
                            style = typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.quality_profile_help),
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            PlayerCompactButton(
                                text = stringResource(R.string.sort_close),
                                primary = true,
                                onClick = { showHelpOverlay = false },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CloudStreamTheme.colors

    Box(
        modifier = modifier
            .height(30.dp)
            .clip(CloudStreamTheme.shapes.pill)
            .tvFocus(focusedScale = 1.02f, shape = CloudStreamTheme.shapes.pill)
            .background(
                if (selected) colors.primary.copy(alpha = 0.24f)
                else colors.surfaceVariant.copy(alpha = 0.35f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PriorityStepperRow(
    name: String,
    priority: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val colors = CloudStreamTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CloudStreamTheme.shapes.squircle)
            .background(colors.surfaceVariant.copy(alpha = 0.32f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = name,
            fontSize = 12.5.sp,
            color = colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant.copy(alpha = 0.6f))
                .clickable(onClick = onDecrement),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_remove_24),
                contentDescription = null,
                tint = colors.onBackground,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = priority.toString(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (priority > 0) colors.primary else if (priority < 0) colors.error else colors.onBackground,
            modifier = Modifier.widthIn(min = 24.dp),
        )
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant.copy(alpha = 0.6f))
                .clickable(onClick = onIncrement),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baseline_add_24),
                contentDescription = null,
                tint = colors.onBackground,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
