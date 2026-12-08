package com.lagradost.cloudstream3.ui.account

import android.app.Dialog
import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.UiImage
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.GlassCard
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import kotlinx.coroutines.launch

internal fun showComposeHostDialog(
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
        decorView.let { decor ->
            if (activity != null) {
                decor.setViewTreeLifecycleOwner(activity)
                decor.setViewTreeViewModelStoreOwner(activity)
                decor.setViewTreeSavedStateRegistryOwner(activity)
            }
        }
    }
    dialog.setCancelable(cancelable)
    dialog.setCanceledOnTouchOutside(cancelable)
    dialog.setOnCancelListener { onDismiss() }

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

@Composable
fun AccountSwitcherSheet(
    accounts: List<DataStoreHelper.Account>,
    selectedKeyIndex: Int,
    onSelectAccount: (DataStoreHelper.Account) -> Unit,
    onManageAccounts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing

    GlassModalSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.select_an_account),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                items(
                    items = accounts,
                    key = { it.keyIndex },
                ) { account ->
                    val isSelected = account.keyIndex == selectedKeyIndex
                    GlassCard(
                        onClick = { onSelectAccount(account) },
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
                                .padding(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            AccountAvatar(
                                image = account.image,
                                name = account.name,
                                size = 44.dp,
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isSelected) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                    )
                                }
                            }

                            if (account.lockPin != null) {
                                Icon(
                                    painter = painterResource(R.drawable.video_locked),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_check_24_listview),
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            AppButton(
                text = stringResource(R.string.manage_accounts),
                onClick = onManageAccounts,
                style = AppButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun AccountEditComposeDialog(
    account: DataStoreHelper.Account,
    isNewAccount: Boolean,
    isDefaultAccount: Boolean,
    onSave: (DataStoreHelper.Account) -> Unit,
    onDelete: (DataStoreHelper.Account) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentAccount by remember(account) {
        mutableStateOf(
            if (isDefaultAccount && account.lockPin != null) {
                account.copy(lockPin = null)
            } else {
                account
            },
        )
    }
    var showUrlSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pinPromptMode by remember { mutableStateOf<PinPromptMode?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .imePadding()
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            shape = CloudStreamTheme.shapes.dialog,
            alpha = 0.94f,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(spacing.md)
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(if (isNewAccount) R.string.add_account else R.string.edit_account),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onBackground,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .tvFocus(shape = CircleShape, focusedScale = 1.05f)
                            .clip(CircleShape)
                            .clickable {
                                val nextIndex = (currentAccount.defaultImageIndex + 1) % DataStoreHelper.profileImages.size
                                currentAccount = currentAccount.copy(
                                    customImage = null,
                                    defaultImageIndex = nextIndex,
                                )
                            },
                    ) {
                        AccountAvatar(
                            image = currentAccount.image,
                            name = currentAccount.name,
                            size = 76.dp,
                        )
                    }

                    AppIconButton(
                        onClick = { showUrlSheet = true },
                        containerColor = colors.surfaceVariant,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.edit_24px),
                            contentDescription = stringResource(R.string.edit_profile_image_title),
                            tint = colors.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = currentAccount.name,
                    onValueChange = { currentAccount = currentAccount.copy(name = it) },
                    label = { Text(stringResource(R.string.account)) },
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

                if (!isDefaultAccount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.lock_profile),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onBackground,
                        )
                        Switch(
                            checked = currentAccount.lockPin != null,
                            onCheckedChange = { checked ->
                                pinPromptMode = if (checked) {
                                    PinPromptMode.SetNewPin
                                } else {
                                    PinPromptMode.VerifyToRemovePin
                                }
                            },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    if (!isNewAccount) {
                        AppButton(
                            text = stringResource(R.string.delete),
                            onClick = { showDeleteConfirm = true },
                            style = AppButtonStyle.Text,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    AppButton(
                        text = stringResource(R.string.cancel),
                        onClick = onDismiss,
                        style = AppButtonStyle.Secondary,
                    )
                    AppButton(
                        text = stringResource(R.string.setup_done),
                        onClick = {
                            if (currentAccount.lockPin != null) {
                                pinPromptMode = PinPromptMode.VerifyToSave
                            } else {
                                onSave(currentAccount)
                            }
                        },
                        style = AppButtonStyle.Primary,
                    )
                }
            }
        }
    }

    if (showUrlSheet) {
        var imageUrl by remember { mutableStateOf(currentAccount.customImage.orEmpty()) }
        var isChecking by remember { mutableStateOf(false) }

        GlassModalSheet(
            onDismissRequest = { showUrlSheet = false },
            title = stringResource(R.string.edit_profile_image_title),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text(stringResource(R.string.edit_profile_image_hint)) },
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
                        onClick = { showUrlSheet = false },
                        style = AppButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    AppButton(
                        text = stringResource(R.string.setup_done),
                        enabled = !isChecking,
                        onClick = {
                            val trimmed = imageUrl.trim()
                            if (trimmed.isEmpty()) {
                                showToast(R.string.edit_profile_image_error_empty, Toast.LENGTH_SHORT)
                                return@AppButton
                            }
                            isChecking = true
                            scope.launch {
                                val request = ImageRequest.Builder(context)
                                    .data(trimmed)
                                    .build()
                                val result = ImageLoader(context).execute(request)
                                isChecking = false
                                if (result.image != null) {
                                    currentAccount = currentAccount.copy(customImage = trimmed)
                                    showToast(R.string.edit_profile_image_success, Toast.LENGTH_SHORT)
                                    showUrlSheet = false
                                } else {
                                    showToast(R.string.edit_profile_image_error_invalid, Toast.LENGTH_SHORT)
                                }
                            }
                        },
                        style = AppButtonStyle.Primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        Dialog(onDismissRequest = { showDeleteConfirm = false }) {
            GlassSurface(shape = CloudStreamTheme.shapes.dialog, alpha = 0.94f) {
                Column(
                    modifier = Modifier.padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.delete_message).format(currentAccount.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        AppButton(
                            text = stringResource(R.string.cancel),
                            onClick = { showDeleteConfirm = false },
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = stringResource(R.string.delete),
                            onClick = {
                                showDeleteConfirm = false
                                onDelete(account)
                            },
                            style = AppButtonStyle.Accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    pinPromptMode?.let { mode ->
        Dialog(onDismissRequest = { pinPromptMode = null }) {
            PinInputCard(
                title = stringResource(
                    if (mode == PinPromptMode.VerifyToRemovePin) R.string.enter_current_pin else R.string.enter_pin,
                ),
                currentPin = if (mode == PinPromptMode.SetNewPin) null else currentAccount.lockPin,
                isNewPin = mode == PinPromptMode.SetNewPin,
                showUseDefaultAccount = false,
                initialError = null,
                onUseDefaultAccount = null,
                onResult = { pin ->
                    pinPromptMode = null
                    if (pin != null) {
                        when (mode) {
                            PinPromptMode.SetNewPin -> currentAccount = currentAccount.copy(lockPin = pin)
                            PinPromptMode.VerifyToRemovePin -> currentAccount = currentAccount.copy(lockPin = null)
                            PinPromptMode.VerifyToSave -> onSave(currentAccount)
                        }
                    }
                },
            )
        }
    }
}

private enum class PinPromptMode {
    SetNewPin,
    VerifyToRemovePin,
    VerifyToSave,
}

@Composable
fun PinInputComposeDialog(
    title: String,
    currentPin: String?,
    isNewPin: Boolean,
    showUseDefaultAccount: Boolean,
    initialError: String?,
    onUseDefaultAccount: (() -> Unit)?,
    onResult: (String?) -> Unit,
) {
    val colors = CloudStreamTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        PinInputCard(
            title = title,
            currentPin = currentPin,
            isNewPin = isNewPin,
            showUseDefaultAccount = showUseDefaultAccount,
            initialError = initialError,
            onUseDefaultAccount = onUseDefaultAccount,
            onResult = onResult,
        )
    }
}

@Composable
private fun PinInputCard(
    title: String,
    currentPin: String?,
    isNewPin: Boolean,
    showUseDefaultAccount: Boolean,
    initialError: String?,
    onUseDefaultAccount: (() -> Unit)?,
    onResult: (String?) -> Unit,
) {
    val colors = CloudStreamTheme.colors
    val spacing = CloudStreamTheme.spacing
    val focusRequester = remember { FocusRequester() }
    var pinValue by remember { mutableStateOf("") }
    var errorText by remember(initialError) { mutableStateOf(initialError) }
    val isPinSet = currentPin != null
    val pinLengthError = stringResource(R.string.pin_error_length)
    val pinIncorrectError = stringResource(R.string.pin_error_incorrect)

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    GlassSurface(
        shape = CloudStreamTheme.shapes.dialog,
        alpha = 0.94f,
        modifier = Modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .padding(spacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
            )

            OutlinedTextField(
                value = pinValue,
                onValueChange = { next ->
                    val digits = next.filter { it.isDigit() }.take(4)
                    pinValue = digits
                    if (digits.length == 4) {
                        if (isPinSet) {
                            if (digits != currentPin) {
                                errorText = pinIncorrectError
                                pinValue = ""
                            } else {
                                errorText = null
                                onResult(digits)
                            }
                        } else {
                            errorText = null
                        }
                    } else if (isNewPin) {
                        errorText = pinLengthError
                    }
                },
                label = { Text("4-digit PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (pinValue.length == 4 && (!isPinSet || pinValue == currentPin)) {
                            onResult(pinValue)
                        }
                    },
                ),
                shape = CloudStreamTheme.shapes.searchBar,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.onBackground,
                    unfocusedTextColor = colors.onBackground,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (showUseDefaultAccount && onUseDefaultAccount != null) {
                    AppButton(
                        text = stringResource(R.string.use_default_account),
                        onClick = onUseDefaultAccount,
                        style = AppButtonStyle.Text,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                AppButton(
                    text = stringResource(R.string.cancel),
                    onClick = { onResult(null) },
                    style = AppButtonStyle.Secondary,
                )
                if (isNewPin) {
                    AppButton(
                        text = stringResource(R.string.setup_done),
                        enabled = pinValue.length == 4,
                        onClick = { onResult(pinValue) },
                        style = AppButtonStyle.Primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountAvatar(
    image: UiImage,
    name: String,
    size: androidx.compose.ui.unit.Dp,
) {
    val colors = CloudStreamTheme.colors
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when (image) {
            is UiImage.Image -> {
                AsyncImage(
                    model = image.url,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            is UiImage.Drawable -> {
                Image(
                    painter = painterResource(image.resId),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> Unit
        }
    }
}
