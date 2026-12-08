package com.lagradost.cloudstream3.utils

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.GlassCard
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream4.theme.tabular
import kotlinx.coroutines.flow.StateFlow

object ComposeUtilityDialogs {
    private fun showUtilityDialog(
        context: Context,
        cancelable: Boolean = true,
        onDismiss: () -> Unit = {},
        content: @Composable (dismiss: () -> Unit) -> Unit,
    ): Dialog {
        val dialog = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar)
        val activity = context.getActivity() as? ComponentActivity
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            if (activity != null) {
                decorView.setViewTreeLifecycleOwner(activity)
                decorView.setViewTreeViewModelStoreOwner(activity)
                decorView.setViewTreeSavedStateRegistryOwner(activity)
            }
        }
        dialog.setCancelable(cancelable)
        dialog.setCanceledOnTouchOutside(cancelable)
        dialog.setOnCancelListener { onDismiss() }
        dialog.setOnDismissListener { onDismiss() }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            if (activity != null) {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
            }
            setContent {
                CloudStreamThemeAppSettings {
                    content {
                        if (dialog.isShowing) {
                            dialog.dismiss()
                        }
                    }
                }
            }
        }
        dialog.setContentView(composeView)
        dialog.show()
        return dialog
    }

    fun showAddSiteDialog(
        context: Context,
        providerName: String,
        onApply: (name: String, url: String, lang: String, dismiss: () -> Unit) -> Unit,
    ): Dialog {
        return showUtilityDialog(context) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing
            var name by remember { mutableStateOf("") }
            var url by remember { mutableStateOf("") }
            var lang by remember { mutableStateOf("") }

            GlassModalSheet(
                onDismissRequest = dismiss,
                title = providerName,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.example_site_name)) },
                        singleLine = true,
                        shape = CloudStreamTheme.shapes.searchBar,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.onBackground,
                            unfocusedTextColor = colors.onBackground,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.example_site_url)) },
                        singleLine = true,
                        shape = CloudStreamTheme.shapes.searchBar,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.onBackground,
                            unfocusedTextColor = colors.onBackground,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = lang,
                        onValueChange = { lang = it },
                        label = { Text(stringResource(R.string.example_lang_name)) },
                        singleLine = true,
                        shape = CloudStreamTheme.shapes.searchBar,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.onBackground,
                            unfocusedTextColor = colors.onBackground,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        AppButton(
                            text = stringResource(R.string.cancel),
                            onClick = dismiss,
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = stringResource(R.string.setup_done),
                            onClick = { onApply(name, url, lang, dismiss) },
                            style = AppButtonStyle.Primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    fun showAddOrDeleteSiteDialog(
        context: Context,
        onAdd: () -> Unit,
        onRemove: () -> Unit,
    ): Dialog {
        return showUtilityDialog(context) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing

            GlassModalSheet(
                onDismissRequest = dismiss,
                title = stringResource(R.string.add_site_pref),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    GlassCard(
                        onClick = {
                            dismiss()
                            onAdd()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.add_site_pref),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onBackground,
                            modifier = Modifier.padding(spacing.md),
                        )
                    }
                    GlassCard(
                        onClick = {
                            dismiss()
                            onRemove()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.remove_site_pref),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.error,
                            modifier = Modifier.padding(spacing.md),
                        )
                    }
                }
            }
        }
    }

    fun showDeviceAuthDialog(
        activity: Activity,
        userCode: String,
        verificationMessage: String,
        qrBitmap: Bitmap,
        countdownFlow: StateFlow<String>,
        showAuthLocally: Boolean,
        onAuthLocally: () -> Unit,
        onDismiss: () -> Unit,
    ): Dialog {
        return showUtilityDialog(
            context = activity,
            onDismiss = onDismiss,
        ) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing
            val countdown by countdownFlow.collectAsState()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .imePadding()
                    .clickable(onClick = dismiss),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.dialog,
                    alpha = 0.94f,
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .padding(spacing.md)
                        .clickable(enabled = false, onClick = {}),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = userCode,
                            modifier = Modifier
                                .size(180.dp)
                                .clip(CloudStreamTheme.shapes.card),
                        )

                        GlassSurface(
                            shape = CloudStreamTheme.shapes.pill,
                            alpha = 0.72f,
                        ) {
                            Text(
                                text = userCode,
                                style = MaterialTheme.typography.headlineMedium.tabular().copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.primary,
                                modifier = Modifier.padding(
                                    horizontal = spacing.lg,
                                    vertical = spacing.xs,
                                ),
                            )
                        }

                        Text(
                            text = verificationMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        if (countdown.isNotBlank()) {
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = colors.onBackground,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            AppButton(
                                text = stringResource(R.string.cancel),
                                onClick = dismiss,
                                style = AppButtonStyle.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                            if (showAuthLocally) {
                                AppButton(
                                    text = stringResource(R.string.auth_locally),
                                    onClick = {
                                        dismiss()
                                        onAuthLocally()
                                    },
                                    style = AppButtonStyle.Primary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun showConfirmGlassDialog(
        context: Context,
        title: String? = null,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        neutralText: String? = null,
        onPositive: () -> Unit,
        onNegative: (() -> Unit)? = null,
        onNeutral: (() -> Unit)? = null,
        onDismiss: () -> Unit = {},
    ): Dialog {
        return showUtilityDialog(
            context = context,
            onDismiss = onDismiss,
        ) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(onClick = dismiss),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.dialog,
                    alpha = 0.94f,
                    modifier = Modifier
                        .widthIn(max = if (CloudStreamTheme.isTv) 520.dp else 420.dp)
                        .fillMaxWidth()
                        .padding(spacing.md)
                        .clickable(enabled = false, onClick = {}),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        if (!title.isNullOrBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                            )
                        }

                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                if (!negativeText.isNullOrBlank()) {
                                    AppButton(
                                        text = negativeText,
                                        onClick = {
                                            dismiss()
                                            onNegative?.invoke()
                                        },
                                        style = AppButtonStyle.Secondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                AppButton(
                                    text = positiveText,
                                    onClick = {
                                        dismiss()
                                        onPositive()
                                    },
                                    style = AppButtonStyle.Primary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (!neutralText.isNullOrBlank() && onNeutral != null) {
                                AppButton(
                                    text = neutralText,
                                    onClick = {
                                        dismiss()
                                        onNeutral()
                                    },
                                    style = AppButtonStyle.Text,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun showInfoGlassDialog(
        context: Context,
        title: String? = null,
        message: String,
        onDismiss: () -> Unit = {},
    ): Dialog {
        return showUtilityDialog(
            context = context,
            onDismiss = onDismiss,
        ) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing

            if (CloudStreamTheme.isTv) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.scrim)
                        .clickable(onClick = dismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassSurface(
                        shape = CloudStreamTheme.shapes.dialog,
                        alpha = 0.94f,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .padding(spacing.md)
                            .clickable(enabled = false, onClick = {}),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            if (!title.isNullOrBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onBackground,
                                )
                            }
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .heightIn(max = 360.dp)
                                    .verticalScroll(rememberScrollState()),
                            )
                            AppButton(
                                text = stringResource(R.string.ok),
                                onClick = dismiss,
                                style = AppButtonStyle.Primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                GlassModalSheet(
                    onDismissRequest = dismiss,
                    title = title,
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }

    fun showLoadingGlassSheet(
        context: Context,
        skipTextFlow: StateFlow<String?>,
        onSkip: () -> Unit,
        onDismiss: () -> Unit,
    ): Dialog {
        return showUtilityDialog(
            context = context,
            onDismiss = onDismiss,
        ) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing
            val skipText by skipTextFlow.collectAsState()

            GlassModalSheet(
                onDismissRequest = dismiss,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        trackColor = colors.onBackground.copy(alpha = 0.16f),
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp),
                    )
                    if (!skipText.isNullOrBlank()) {
                        AppButton(
                            text = skipText.orEmpty(),
                            onClick = onSkip,
                            style = AppButtonStyle.Secondary,
                        )
                    }
                }
            }
        }
    }

    fun showTvOptionsGlassDialog(
        context: Context,
        posterUrl: String?,
        options: List<String>,
        onSelect: (Int) -> Unit,
    ): Dialog {
        return showUtilityDialog(context = context) { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(onClick = dismiss),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.dialog,
                    alpha = 0.94f,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(spacing.md)
                        .clickable(enabled = false, onClick = {}),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = posterUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(120.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(CloudStreamTheme.shapes.card),
                            )
                        }
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            itemsIndexed(options) { index, label ->
                                GlassCard(
                                    onClick = {
                                        dismiss()
                                        onSelect(index)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onBackground,
                                        modifier = Modifier.padding(spacing.sm),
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
