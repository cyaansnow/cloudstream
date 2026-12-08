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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.player.PlayerCompactButton
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

class SourceProfileSettingsDialog(
    val ctx: Context,
    @StyleRes themeRes: Int,
    val profile: Int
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
                    SourceProfileSettingsContent(
                        profile = profile,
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
private fun SourceProfileSettingsContent(
    profile: Int,
    onDismiss: () -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val typography = MaterialTheme.typography
    val spacing = CloudStreamTheme.spacing

    var hideErrorSources by remember(profile) {
        mutableStateOf(
            QualityDataHelper.getProfileSetting(profile, ProfileSettings.HideErrorSources)
        )
    }
    var hideNegativeSources by remember(profile) {
        mutableStateOf(
            QualityDataHelper.getProfileSetting(profile, ProfileSettings.HideNegativeSources)
        )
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
            .padding(spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            shape = CloudStreamTheme.shapes.dialog,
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_settings),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                )

                ProfileSettingSwitchRow(
                    label = stringResource(R.string.profile_hide_negative_sources),
                    checked = hideNegativeSources,
                    onCheckedChange = { hideNegativeSources = it },
                )

                ProfileSettingSwitchRow(
                    label = stringResource(R.string.profile_hide_error_sources),
                    checked = hideErrorSources,
                    onCheckedChange = { hideErrorSources = it },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                ) {
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_cancel),
                        primary = false,
                        onClick = onDismiss,
                    )
                    PlayerCompactButton(
                        text = stringResource(R.string.sort_apply),
                        primary = true,
                        onClick = {
                            QualityDataHelper.setProfileSetting(
                                profile,
                                ProfileSettings.HideErrorSources,
                                hideErrorSources,
                            )
                            QualityDataHelper.setProfileSetting(
                                profile,
                                ProfileSettings.HideNegativeSources,
                                hideNegativeSources,
                            )
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val typography = MaterialTheme.typography
    val spacing = CloudStreamTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CloudStreamTheme.shapes.card)
            .tvFocus(focusedScale = 1.01f, shape = CloudStreamTheme.shapes.card)
            .background(colors.surfaceVariant.copy(alpha = 0.35f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceVariant,
            ),
        )
    }
}
