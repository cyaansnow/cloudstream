package com.lagradost.cloudstream3.ui.player.source_priority

import android.app.Activity
import android.app.Dialog
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.StyleRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper.getAllSourcePriorityNames
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper.getProfileName
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper.getProfiles
import com.lagradost.cloudstream3.utils.Coroutines.ioWork
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

/** Simplified ExtractorLink for the quality profile dialog */
data class LinkSource(
    val source: String
) {
    constructor(extractorLink: ExtractorLink) : this(extractorLink.source)
}

class QualityProfileDialog private constructor(
    val activity: Activity,
    @StyleRes val themeRes: Int,
    private val links: List<LinkSource>,
    private val usedProfile: Int?,
    private val profileSelectionCallback: ((QualityDataHelper.QualityProfile) -> Unit)?,
    private val useProfileSelection: Boolean
) : Dialog(activity, themeRes) {
    constructor(
        activity: Activity,
        @StyleRes themeRes: Int,
        links: List<LinkSource>,
        usedProfile: Int,
        profileSelectionCallback: ((QualityDataHelper.QualityProfile) -> Unit),
    ) : this(activity, themeRes, links, usedProfile, profileSelectionCallback, true)

    constructor(
        activity: Activity,
        @StyleRes themeRes: Int,
        links: List<LinkSource>
    ) : this(activity, themeRes, links, null, null, false)

    companion object {
        // Run on IO as this may be a heavy operation
        suspend fun getAllDefaultSources(): List<LinkSource> = ioWork {
            getProfiles().flatMap {
                getAllSourcePriorityNames(it.id)
            }.distinct().map { LinkSource(it) }
        }
    }

    override fun show() {
        val componentActivity = activity as? ComponentActivity
        window?.apply {
            setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            if (componentActivity != null) {
                decorView.setViewTreeLifecycleOwner(componentActivity)
                decorView.setViewTreeViewModelStoreOwner(componentActivity)
                decorView.setViewTreeSavedStateRegistryOwner(componentActivity)
            }
        }
        setCancelable(true)
        setCanceledOnTouchOutside(true)

        val composeView = ComposeView(activity).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            if (componentActivity != null) {
                setViewTreeLifecycleOwner(componentActivity)
                setViewTreeViewModelStoreOwner(componentActivity)
                setViewTreeSavedStateRegistryOwner(componentActivity)
            }
            setContent {
                CloudStreamThemeAppSettings {
                    QualityProfileDialogContent(
                        usedProfile = usedProfile,
                        useProfileSelection = useProfileSelection,
                        onEditProfile = { profile, onUpdated ->
                            SourcePriorityDialog(context, themeRes, links, profile, onUpdated).show()
                        },
                        onSelectProfile = { profile ->
                            profileSelectionCallback?.invoke(profile)
                            dismissSafe()
                        },
                        onDismiss = { dismissSafe() },
                    )
                }
            }
        }

        setContentView(composeView)
        super.show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QualityProfileDialogContent(
    usedProfile: Int?,
    useProfileSelection: Boolean,
    onEditProfile: (QualityDataHelper.QualityProfile, onUpdated: () -> Unit) -> Unit,
    onSelectProfile: (QualityDataHelper.QualityProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = CloudStreamTheme.colors
    val typography = MaterialTheme.typography
    val spacing = CloudStreamTheme.spacing

    var profiles by remember { mutableStateOf(getProfiles()) }
    var selectedProfileId by remember(usedProfile) {
        mutableStateOf(usedProfile ?: profiles.firstOrNull()?.id)
    }
    var showSetDefaultSheet by remember { mutableStateOf(false) }

    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }

    fun refreshProfiles() {
        profiles = getProfiles()
    }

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
                .widthIn(max = 620.dp)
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.source_priority),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                    )
                    if (usedProfile != null) {
                        Text(
                            text = getProfileName(usedProfile).asString(context),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(profiles, key = { it.id }) { profile ->
                        val isSelected = profile.id == selectedProfileId
                        val profileName = getProfileName(profile.id).asString(context)
                        val activeTypes = profile.types.filter {
                            it != QualityDataHelper.QualityProfileType.None
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CloudStreamTheme.shapes.card)
                                .tvFocus(focusedScale = 1.01f, shape = CloudStreamTheme.shapes.card)
                                .background(
                                    if (isSelected) colors.primary.copy(alpha = 0.16f)
                                    else colors.surfaceVariant.copy(alpha = 0.35f)
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = colors.primary.copy(alpha = 0.65f),
                                            shape = CloudStreamTheme.shapes.card,
                                        )
                                    } else Modifier
                                )
                                .clickable { selectedProfileId = profile.id }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = profileName,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) colors.primary else colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (activeTypes.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                                    ) {
                                        activeTypes.forEach { type ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CloudStreamTheme.shapes.pill)
                                                    .background(colors.primary.copy(alpha = 0.2f))
                                                    .padding(horizontal = spacing.sm, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(type.stringRes),
                                                    style = typography.labelSmall,
                                                    color = colors.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_check_24),
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlayerCompactButton(
                        text = stringResource(R.string.edit),
                        primary = false,
                        onClick = {
                            selectedProfile?.let { profile ->
                                onEditProfile(profile) { refreshProfiles() }
                            }
                        },
                        enabled = selectedProfile != null,
                    )
                    PlayerCompactButton(
                        text = stringResource(R.string.set_default),
                        primary = false,
                        onClick = {
                            if (selectedProfile != null) {
                                showSetDefaultSheet = true
                            }
                        },
                        enabled = selectedProfile != null,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (useProfileSelection) {
                        PlayerCompactButton(
                            text = stringResource(R.string.sort_cancel),
                            primary = false,
                            onClick = onDismiss,
                        )
                        PlayerCompactButton(
                            text = stringResource(R.string.use),
                            primary = true,
                            onClick = {
                                selectedProfile?.let(onSelectProfile)
                            },
                            enabled = selectedProfile != null,
                        )
                    } else {
                        PlayerCompactButton(
                            text = stringResource(R.string.sort_apply),
                            primary = true,
                            onClick = onDismiss,
                        )
                    }
                }
            }
        }

        if (showSetDefaultSheet && selectedProfile != null) {
            val choices = remember {
                QualityDataHelper.QualityProfileType.entries.filter {
                    it != QualityDataHelper.QualityProfileType.None
                }
            }
            var checkedTypes by remember(selectedProfile.id, showSetDefaultSheet) {
                mutableStateOf(selectedProfile.types.toSet())
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSetDefaultSheet = false },
                    )
                    .padding(spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.sheet,
                    modifier = Modifier
                        .widthIn(max = 400.dp)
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
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.set_default),
                            style = typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                        )

                        choices.forEach { choice ->
                            val isChecked = checkedTypes.contains(choice)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CloudStreamTheme.shapes.card)
                                    .tvFocus(focusedScale = 1.01f, shape = CloudStreamTheme.shapes.card)
                                    .background(colors.surfaceVariant.copy(alpha = 0.32f))
                                    .clickable {
                                        checkedTypes = if (isChecked) {
                                            checkedTypes - choice
                                        } else {
                                            checkedTypes + choice
                                        }
                                    }
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        checkedTypes = if (checked) {
                                            checkedTypes + choice
                                        } else {
                                            checkedTypes - choice
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.primary,
                                        uncheckedColor = colors.onSurfaceVariant,
                                        checkmarkColor = Color.White,
                                    ),
                                )
                                Text(
                                    text = stringResource(choice.stringRes),
                                    style = typography.bodyLarge,
                                    color = colors.onBackground,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = spacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
                        ) {
                            AppButton(
                                text = stringResource(R.string.sort_cancel),
                                onClick = { showSetDefaultSheet = false },
                                style = AppButtonStyle.Secondary,
                            )
                            AppButton(
                                text = stringResource(R.string.sort_apply),
                                onClick = {
                                    checkedTypes.forEach { pickedChoice ->
                                        if (pickedChoice.unique) {
                                            getProfiles().filter { it.types.contains(pickedChoice) }
                                                .forEach {
                                                    QualityDataHelper.removeQualityProfileType(
                                                        it.id,
                                                        pickedChoice,
                                                    )
                                                }
                                        }
                                        QualityDataHelper.addQualityProfileType(
                                            selectedProfile.id,
                                            pickedChoice,
                                        )
                                    }
                                    refreshProfiles()
                                    showSetDefaultSheet = false
                                },
                                style = AppButtonStyle.Primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
