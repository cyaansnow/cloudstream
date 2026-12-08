package com.lagradost.cloudstream3.utils

import android.app.Activity
import android.app.Dialog
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.text.Spanned
import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.LoadingState
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme

/**
 * Shared Compose dialog/sheet host helpers replacing legacy XML AlertDialog/BottomSheetDialog inflations.
 */
object ComposeDialogHelper {

    data class PreviewPopupState(
        val isLoading: Boolean = true,
        val title: String = "",
        val posterUrl: String? = null,
        val metaType: String? = null,
        val metaYear: String? = null,
        val metaDuration: String? = null,
        val metaRating: String? = null,
        val description: String = "",
        val bookmarkLabel: String = "",
        val bookmarkIconRes: Int = R.drawable.ic_baseline_bookmark_border_24,
        val bookmarkEnabled: Boolean = true,
        val isSubscribed: Boolean? = null,
        val isFavorite: Boolean? = null,
        val onBookmarkClick: () -> Unit = {},
        val onSubscribeClick: () -> Unit = {},
        val onFavoriteClick: () -> Unit = {},
        val onMoreInfoClick: () -> Unit = {},
    )

    fun Activity.showComposeHostDialog(
        cancelable: Boolean = true,
        onDismiss: () -> Unit = {},
        content: @Composable (dismiss: () -> Unit) -> Unit,
    ): Dialog {
        val dialog = ComponentDialog(this, android.R.style.Theme_Translucent_NoTitleBar)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        dialog.setCancelable(cancelable)
        dialog.setCanceledOnTouchOutside(cancelable)
        dialog.setOnDismissListener { onDismiss() }

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CloudStreamThemeAppSettings {
                    content { dialog.dismissSafe(this@showComposeHostDialog) }
                }
            }
        }
        dialog.setContentView(composeView)
        dialog.show()
        return dialog
    }

    fun Activity.showSelectionDialogOrSheet(
        items: List<String>,
        selectedIndices: List<Int>,
        title: String,
        showApply: Boolean,
        isMultiSelect: Boolean,
        useCenteredDialog: Boolean,
        showCheckmark: Boolean = true,
        dismissCallback: () -> Unit,
        callback: (List<Int>) -> Unit,
    ): Dialog {
        return showComposeHostDialog(onDismiss = dismissCallback) { dismiss ->
            val realShowApply = showApply || isMultiSelect
            if (useCenteredDialog || CloudStreamTheme.isTv) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CloudStreamTheme.colors.scrim)
                        .clickable(onClick = dismiss)
                        .padding(CloudStreamTheme.spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassSurface(
                        shape = CloudStreamTheme.shapes.dialog,
                        alpha = 0.92f,
                        modifier = Modifier
                            .widthIn(max = if (CloudStreamTheme.isTv) 560.dp else 440.dp)
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .clickable(enabled = false, onClick = {}),
                    ) {
                        Box(modifier = Modifier.padding(CloudStreamTheme.spacing.lg)) {
                            SelectionSheetBody(
                                items = items,
                                selectedIndices = selectedIndices,
                                title = title,
                                realShowApply = realShowApply,
                                isMultiSelect = isMultiSelect,
                                showCheckmark = showCheckmark,
                                onDismiss = dismiss,
                                onConfirm = { chosen ->
                                    callback(chosen)
                                    dismiss()
                                },
                            )
                        }
                    }
                }
            } else {
                GlassModalSheet(
                    onDismissRequest = dismiss,
                    title = title.takeIf { it.isNotBlank() },
                ) {
                    SelectionSheetBody(
                        items = items,
                        selectedIndices = selectedIndices,
                        title = "", // Handled by GlassModalSheet header
                        realShowApply = realShowApply,
                        isMultiSelect = isMultiSelect,
                        showCheckmark = showCheckmark,
                        onDismiss = dismiss,
                        onConfirm = { chosen ->
                            callback(chosen)
                            dismiss()
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun SelectionSheetBody(
        items: List<String>,
        selectedIndices: List<Int>,
        title: String,
        realShowApply: Boolean,
        isMultiSelect: Boolean,
        showCheckmark: Boolean,
        onDismiss: () -> Unit,
        onConfirm: (List<Int>) -> Unit,
    ) {
        val colors = CloudStreamTheme.colors
        val spacing = CloudStreamTheme.spacing
        val isTv = CloudStreamTheme.isTv

        var singleSelected by remember {
            mutableIntStateOf(selectedIndices.firstOrNull() ?: -1)
        }
        val multiSelected = remember {
            mutableStateListOf<Int>().apply { addAll(selectedIndices) }
        }
        val listState = rememberLazyListState()

        LaunchedEffect(selectedIndices) {
            val firstIdx = selectedIndices.minOrNull() ?: -1
            if (firstIdx in items.indices) {
                listState.scrollToItem(firstIdx)
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground,
                    modifier = Modifier.padding(bottom = spacing.sm),
                )
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 420.dp),
            ) {
                itemsIndexed(items) { index, label ->
                    val isSelected = if (isMultiSelect) {
                        multiSelected.contains(index)
                    } else {
                        singleSelected == index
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
                            .clickable {
                                if (isMultiSelect) {
                                    if (multiSelected.contains(index)) {
                                        multiSelected.remove(index)
                                    } else {
                                        multiSelected.add(index)
                                    }
                                } else if (realShowApply) {
                                    singleSelected = index
                                } else {
                                    onConfirm(listOf(index))
                                }
                            }
                            .padding(horizontal = spacing.sm, vertical = spacing.sm),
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
                            Spacer(modifier = Modifier.width(spacing.sm))
                        } else if (showCheckmark) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primary,
                                    unselectedColor = colors.onSurfaceVariant,
                                ),
                            )
                            Spacer(modifier = Modifier.width(spacing.sm))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) colors.onBackground else colors.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (realShowApply) {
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
                            if (isMultiSelect) {
                                onConfirm(multiSelected.toList())
                            } else if (singleSelected >= 0) {
                                onConfirm(listOf(singleSelected))
                            } else {
                                onDismiss()
                            }
                        },
                    )
                }
            }
        }
    }

    fun Activity.showTextInputSheet(
        title: String,
        initialValue: String,
        textInputType: Int?,
        dismissCallback: () -> Unit,
        callback: (String) -> Unit,
    ): Dialog {
        return showComposeHostDialog(onDismiss = dismissCallback) { dismiss ->
            GlassModalSheet(
                onDismissRequest = dismiss,
                title = title.takeIf { it.isNotBlank() },
            ) {
                var value by remember { mutableStateOf(initialValue) }
                val colors = CloudStreamTheme.colors
                val spacing = CloudStreamTheme.spacing

                val keyboardType = when (textInputType) {
                    InputType.TYPE_TEXT_VARIATION_URI,
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI -> KeyboardType.Uri
                    InputType.TYPE_CLASS_NUMBER -> KeyboardType.Number
                    else -> KeyboardType.Text
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    shape = CloudStreamTheme.shapes.searchBar,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            callback(value)
                            dismiss()
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.onBackground,
                        unfocusedTextColor = colors.onBackground,
                        cursorColor = colors.primary,
                    ),
                    trailingIcon = {
                        if (value.isNotEmpty()) {
                            IconButton(onClick = { value = "" }) {
                                Icon(
                                    painter = painterResource(R.drawable.close_24px),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(spacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.End),
                ) {
                    AppButton(
                        text = stringResource(R.string.cancel),
                        style = AppButtonStyle.Secondary,
                        onClick = dismiss,
                    )
                    AppButton(
                        text = stringResource(R.string.ok),
                        style = AppButtonStyle.Primary,
                        onClick = {
                            callback(value)
                            dismiss()
                        },
                    )
                }
            }
        }
    }

    fun Activity.showTextSheet(
        title: String,
        text: Spanned,
        dismissCallback: () -> Unit,
    ): Dialog {
        return showComposeHostDialog(onDismiss = dismissCallback) { dismiss ->
            GlassModalSheet(
                onDismissRequest = dismiss,
                title = title.takeIf { it.isNotBlank() },
            ) {
                val colors = CloudStreamTheme.colors
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = text.toString(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }

    fun Activity.showConfirmExitComposeDialog(
        onConfirm: (dontShowAgain: Boolean) -> Unit,
    ): Dialog {
        return showComposeHostDialog { dismiss ->
            val colors = CloudStreamTheme.colors
            val spacing = CloudStreamTheme.spacing
            var dontShowAgain by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(onClick = dismiss)
                    .padding(spacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                GlassSurface(
                    shape = CloudStreamTheme.shapes.dialog,
                    alpha = 0.92f,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false, onClick = {}),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Text(
                            text = stringResource(R.string.confirm_exit_dialog),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onBackground,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocus(
                                    shape = CloudStreamTheme.shapes.button,
                                    focusedScale = if (CloudStreamTheme.isTv) 1.02f else 1.0f,
                                )
                                .clip(CloudStreamTheme.shapes.button)
                                .clickable { dontShowAgain = !dontShowAgain }
                                .padding(vertical = spacing.xs),
                        ) {
                            Checkbox(
                                checked = dontShowAgain,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.primary,
                                    uncheckedColor = colors.onSurfaceVariant,
                                    checkmarkColor = Color.White,
                                ),
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            Text(
                                text = stringResource(R.string.dont_show_again),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.End),
                        ) {
                            AppButton(
                                text = stringResource(R.string.no),
                                style = AppButtonStyle.Secondary,
                                onClick = dismiss,
                            )
                            AppButton(
                                text = stringResource(R.string.yes),
                                style = AppButtonStyle.Primary,
                                onClick = {
                                    dismiss()
                                    onConfirm(dontShowAgain)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    fun Activity.showPreviewPopupComposeDialog(
        state: State<PreviewPopupState>,
        onDismiss: () -> Unit,
    ): Dialog {
        return showComposeHostDialog(onDismiss = onDismiss) { dismiss ->
            val currentState by state
            val isTv = CloudStreamTheme.isTv
            if (isTv) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CloudStreamTheme.colors.scrim)
                        .clickable(onClick = dismiss)
                        .padding(
                            horizontal = CloudStreamTheme.spacing.tvOverscanHorizontal,
                            vertical = CloudStreamTheme.spacing.tvOverscanVertical,
                        ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    GlassSurface(
                        shape = CloudStreamTheme.shapes.dialog,
                        alpha = 0.94f,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .clickable(enabled = false, onClick = {})
                            .padding(CloudStreamTheme.spacing.lg),
                    ) {
                        PreviewPopupContent(state = currentState)
                    }
                }
            } else {
                GlassModalSheet(onDismissRequest = dismiss) {
                    PreviewPopupContent(state = currentState)
                }
            }
        }
    }

    @Composable
    private fun PreviewPopupContent(state: PreviewPopupState) {
        val colors = CloudStreamTheme.colors
        val spacing = CloudStreamTheme.spacing
        val isTv = CloudStreamTheme.isTv

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                LoadingState(showShimmer = false)
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                if (!state.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = state.posterUrl,
                        contentDescription = state.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(if (isTv) 120.dp else 96.dp)
                            .aspectRatio(2f / 3f)
                            .clip(CloudStreamTheme.shapes.cardFor(isTv))
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.border, CloudStreamTheme.shapes.cardFor(isTv)),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val metaItems = listOfNotNull(
                        state.metaType?.takeIf { it.isNotBlank() },
                        state.metaYear?.takeIf { it.isNotBlank() },
                        state.metaDuration?.takeIf { it.isNotBlank() },
                        state.metaRating?.takeIf { it.isNotBlank() },
                    )
                    if (metaItems.isNotEmpty()) {
                        Text(
                            text = metaItems.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (state.description.isNotBlank()) {
                        Text(
                            text = state.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppButton(
                    text = state.bookmarkLabel.ifBlank { stringResource(R.string.action_add_to_bookmarks) },
                    style = AppButtonStyle.Secondary,
                    enabled = state.bookmarkEnabled,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(state.bookmarkIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = state.onBookmarkClick,
                    modifier = Modifier.weight(1f),
                )

                if (state.isSubscribed != null) {
                    AppIconButton(
                        onClick = state.onSubscribeClick,
                        containerColor = colors.surfaceVariant.copy(alpha = 0.6f),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (state.isSubscribed) {
                                    R.drawable.ic_baseline_notifications_active_24
                                } else {
                                    R.drawable.baseline_notifications_none_24
                                },
                            ),
                            contentDescription = null,
                            tint = if (state.isSubscribed) colors.primary else colors.onBackground,
                        )
                    }
                }

                if (state.isFavorite != null) {
                    AppIconButton(
                        onClick = state.onFavoriteClick,
                        containerColor = colors.surfaceVariant.copy(alpha = 0.6f),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (state.isFavorite) {
                                    R.drawable.ic_baseline_favorite_24
                                } else {
                                    R.drawable.ic_baseline_favorite_border_24
                                },
                            ),
                            contentDescription = null,
                            tint = if (state.isFavorite) colors.ongoing else colors.onBackground,
                        )
                    }
                }
            }

            AppButton(
                text = stringResource(R.string.home_more_info),
                style = AppButtonStyle.Primary,
                onClick = state.onMoreInfoClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
