package com.lagradost.cloudstream3.ui.settings

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import androidx.annotation.UiThread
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreference
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.CloudStreamApp.Companion.openBrowser
import com.lagradost.cloudstream3.CommonActivity.onDialogDismissedEvent
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.ErrorLoadingException
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.ComposeDialogHelper
import com.lagradost.cloudstream3.utils.ComposeUtilityDialogs
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.GlassModalSheet
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.components.glassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import kotlinx.coroutines.flow.MutableStateFlow
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.aniListApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.animeSkipApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.kitsuApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.malApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.openSubtitlesApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.simklApi
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.subDlApi
import com.lagradost.cloudstream3.syncproviders.AuthLoginResponse
import com.lagradost.cloudstream3.syncproviders.AuthRepo
import com.lagradost.cloudstream3.syncproviders.AuthUser
import com.lagradost.cloudstream3.syncproviders.PlainAuthRepo
import com.lagradost.cloudstream3.syncproviders.SubtitleRepo
import com.lagradost.cloudstream3.syncproviders.SyncRepo
import com.lagradost.cloudstream3.ui.BasePreferenceFragmentCompat
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.ui.settings.SettingsFragment.Companion.getPref
import com.lagradost.cloudstream3.ui.settings.SettingsFragment.Companion.hideOn
import com.lagradost.cloudstream3.ui.settings.SettingsFragment.Companion.setPaddingBottom
import com.lagradost.cloudstream3.ui.settings.SettingsFragment.Companion.setToolBarScrollFlags
import com.lagradost.cloudstream3.ui.settings.SettingsFragment.Companion.setUpToolbar
import com.lagradost.cloudstream3.utils.AppContextUtils.html
import com.lagradost.cloudstream3.utils.BackupUtils
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.BiometricCallback
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.authCallback
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.biometricPrompt
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.deviceHasPasswordPinLock
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.isAuthEnabled
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.promptInfo
import com.lagradost.cloudstream3.utils.BiometricAuthenticator.startBiometricAuthentication
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.ImageLoader.loadImage
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showBottomDialogText
import com.lagradost.cloudstream3.utils.UIHelper.colorFromAttribute
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.utils.UIHelper.hideKeyboard
import com.lagradost.cloudstream3.utils.UIHelper.hideProgress
import com.lagradost.cloudstream3.utils.UIHelper.showProgress
import com.lagradost.cloudstream3.utils.setText
import com.lagradost.cloudstream3.utils.txt
import qrcode.QRCode

class SettingsAccount : BasePreferenceFragmentCompat(), BiometricCallback {
    companion object {
        /** Used by nginx plugin too */
        @SuppressLint("StringFormatInvalid")
        fun showLoginInfo(
            activity: Activity?,
            api: AuthRepo,
            info: AuthUser?,
            index: Int,
        ) {
            if (activity == null) return
            ComposeDialogHelper.run {
                activity.showComposeHostDialog { dismiss ->
                    val colors = CloudStreamTheme.colors
                    val spacing = CloudStreamTheme.spacing
                    val accountName = if (info != null) {
                        info.name ?: "%s %d".format(
                            activity.getString(R.string.account),
                            index + 1
                        )
                    } else {
                        activity.getString(R.string.no_account)
                    }

                    GlassModalSheet(
                        onDismissRequest = dismiss,
                        title = api.name,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (!info?.profilePicture.isNullOrEmpty()) {
                                AsyncImage(
                                    model = info?.profilePicture,
                                    contentDescription = accountName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, colors.border, CircleShape),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = accountName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onBackground,
                                )
                                Text(
                                    text = api.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            if (info != null) {
                                AppButton(
                                    text = stringResource(R.string.logout),
                                    style = AppButtonStyle.Secondary,
                                    onClick = {
                                        ioSafe { api.logout(info) }
                                        dismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            AppButton(
                                text = stringResource(R.string.switch_account),
                                style = AppButtonStyle.Primary,
                                onClick = {
                                    dismiss()
                                    showAccountSwitch(activity, api)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        private fun showAccountSwitch(activity: Activity, api: AuthRepo) {
            val accounts = api.accounts.toList()
            ComposeDialogHelper.run {
                activity.showComposeHostDialog { dismiss ->
                    val colors = CloudStreamTheme.colors
                    val spacing = CloudStreamTheme.spacing
                    val isTv = CloudStreamTheme.isTv

                    GlassModalSheet(
                        onDismissRequest = dismiss,
                        title = api.name,
                    ) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                        ) {
                            items(accounts) { account ->
                                val isCurrent = account.user.id == api.accountId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocus(
                                            shape = CloudStreamTheme.shapes.card,
                                            focusedScale = if (isTv) 1.02f else 1.0f,
                                        )
                                        .glassSurface(shape = CloudStreamTheme.shapes.card)
                                        .clickable {
                                            api.accountId = account.user.id
                                            dismiss()
                                        }
                                        .padding(spacing.sm),
                                ) {
                                    if (!account.user.profilePicture.isNullOrBlank()) {
                                        AsyncImage(
                                            model = account.user.profilePicture,
                                            contentDescription = account.user.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape),
                                        )
                                    }
                                    Text(
                                        text = account.user.name ?: stringResource(R.string.account),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) colors.primary else colors.onBackground,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.md))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            AppButton(
                                text = stringResource(R.string.none),
                                style = AppButtonStyle.Secondary,
                                onClick = {
                                    api.accountId = -1
                                    dismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            AppButton(
                                text = stringResource(R.string.add_account),
                                style = AppButtonStyle.Primary,
                                onClick = {
                                    dismiss()
                                    addAccount(activity, api)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }


        @UiThread
        fun showPin(activity: Activity, api: AuthRepo) {
            ioSafe {
                val pinCodeData = try {
                    api.pinRequest()
                } catch (e: ErrorLoadingException) {
                    if (e.message != null) {
                        showToast(e.message)
                        null
                    } else {
                        throw e
                    }
                } catch (t: Throwable) {
                    logError(t)
                    null
                }
                if (pinCodeData == null) {
                    if (api.hasOAuth2) {
                        showToast(R.string.device_pin_error_message)
                        api.openOAuth2PageWithToast()
                    } else {
                        showToast(
                            txt(
                                R.string.authenticated_user_fail,
                                api.name
                            )
                        )
                    }
                    return@ioSafe
                }

                val qrCodeImage = QRCode.ofRoundedSquares()
                    .withColor(activity.colorFromAttribute(R.attr.textColor))
                    .withBackgroundColor(activity.colorFromAttribute(R.attr.primaryBlackBackground))
                    .build(pinCodeData.verificationUrl)
                    .render().nativeImage() as Bitmap

                val countdownFlow = MutableStateFlow("")
                var timer: CountDownTimer? = null

                activity.runOnUiThread {
                    val dialog = ComposeUtilityDialogs.showDeviceAuthDialog(
                        activity = activity,
                        userCode = pinCodeData.userCode,
                        verificationMessage = txt(
                            R.string.device_pin_url_message,
                            pinCodeData.verificationUrl,
                        ).asString(activity),
                        qrBitmap = qrCodeImage,
                        countdownFlow = countdownFlow,
                        showAuthLocally = api.hasOAuth2,
                        onAuthLocally = { api.openOAuth2PageWithToast() },
                        onDismiss = { timer?.cancel() },
                    )

                    val expirationMillis = pinCodeData.expiresIn.times(1000).toLong()
                    timer = object : CountDownTimer(expirationMillis, 1000) {
                        override fun onTick(millisUntilFinished: Long) {
                            val secondsUntilFinished = millisUntilFinished.div(1000).toInt()
                            countdownFlow.value = txt(
                                R.string.device_pin_counter_text,
                                secondsUntilFinished.div(60),
                                secondsUntilFinished.rem(60),
                            ).asString(activity)

                            ioSafe {
                                if (secondsUntilFinished.rem(pinCodeData.interval) == 0 && api.login(
                                        pinCodeData
                                    )
                                ) {
                                    showToast(
                                        txt(
                                            R.string.authenticated_user,
                                            api.name
                                        )
                                    )
                                    dialog.dismissSafe(activity)
                                    cancel()
                                }
                            }
                        }

                        override fun onFinish() {
                            showToast(R.string.device_pin_expired_message)
                            dialog.dismissSafe(activity)
                        }
                    }.start()
                }
            }
        }


        fun showAppLogin(activity: Activity, api: AuthRepo) {
            val req =
                api.inAppLoginRequirement ?: throw ErrorLoadingException("Missing LoginRequirement")

            ComposeDialogHelper.run {
                activity.showComposeHostDialog { dismiss ->
                    val colors = CloudStreamTheme.colors
                    val spacing = CloudStreamTheme.spacing
                    var username by remember { mutableStateOf("") }
                    var email by remember { mutableStateOf("") }
                    var server by remember { mutableStateOf("") }
                    var password by remember { mutableStateOf("") }
                    var isLoggingIn by remember { mutableStateOf(false) }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.onBackground,
                        unfocusedTextColor = colors.onBackground,
                        cursorColor = colors.primary,
                    )

                    GlassModalSheet(
                        onDismissRequest = dismiss,
                        title = api.name,
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding(),
                        ) {
                            if (req.username) {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(stringResource(R.string.example_username)) },
                                    singleLine = true,
                                    shape = CloudStreamTheme.shapes.searchBar,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (req.email) {
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text(stringResource(R.string.example_email)) },
                                    singleLine = true,
                                    shape = CloudStreamTheme.shapes.searchBar,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next,
                                    ),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (req.server) {
                                OutlinedTextField(
                                    value = server,
                                    onValueChange = { server = it },
                                    label = { Text(stringResource(R.string.example_ip)) },
                                    singleLine = true,
                                    shape = CloudStreamTheme.shapes.searchBar,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Next,
                                    ),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (req.password) {
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.example_password)) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    shape = CloudStreamTheme.shapes.searchBar,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (!api.createAccountUrl.isNullOrBlank()) {
                                AppButton(
                                    text = stringResource(R.string.create_account),
                                    style = AppButtonStyle.Text,
                                    onClick = {
                                        openBrowser(api.createAccountUrl ?: return@AppButton, activity)
                                        dismiss()
                                    },
                                )
                            }

                            if (isLoggingIn) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }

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
                                    text = stringResource(R.string.login),
                                    style = AppButtonStyle.Primary,
                                    enabled = !isLoggingIn,
                                    onClick = {
                                        isLoggingIn = true
                                        val loginData = AuthLoginResponse(
                                            username = if (req.username) username else null,
                                            password = if (req.password) password else null,
                                            email = if (req.email) email else null,
                                            server = if (req.server) server else null,
                                        )
                                        ioSafe {
                                            try {
                                                if (api.login(loginData)) {
                                                    showToast(txt(R.string.authenticated_user, api.name))
                                                    activity.runOnUiThread { dismiss() }
                                                } else {
                                                    showToast(txt(R.string.authenticated_user_fail, api.name))
                                                }
                                            } catch (t: Throwable) {
                                                if (t is ErrorLoadingException && t.message != null) {
                                                    showToast(t.message)
                                                } else {
                                                    showToast(txt(R.string.authenticated_user_fail, api.name))
                                                }
                                            } finally {
                                                activity.runOnUiThread { isLoggingIn = false }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        @UiThread
        fun addAccount(activity: Activity, api: AuthRepo) {
            try {
                if (api.hasPin && !isLayout(PHONE)) {
                    showPin(activity, api)
                } else if (api.hasOAuth2) {
                    api.openOAuth2PageWithToast()
                } else if (api.hasInApp) {
                    showAppLogin(activity, api)
                } else {
                    throw NotImplementedError("The api ${api.name} has no login")
                }
            } catch (t: Throwable) {
                showToast(txt(R.string.authenticated_user_fail, api.name))
                logError(t)
            }
        }
    }

    private fun updateAuthPreference(enabled: Boolean) {
        val biometricKey = getString(R.string.biometric_key)

        PreferenceManager.getDefaultSharedPreferences(context ?: return).edit {
            putBoolean(biometricKey, enabled)
        }
        findPreference<SwitchPreference>(biometricKey)?.isChecked = enabled
    }

    override fun onAuthenticationError() {
        updateAuthPreference(!isAuthEnabled(context ?: return))
    }

    override fun onAuthenticationSuccess() {
        if (isAuthEnabled(context ?: return)) {
            updateAuthPreference(true)
            BackupUtils.backup(activity)
            activity?.showBottomDialogText(
                getString(R.string.biometric_setting),
                getString(R.string.biometric_warning).html()
            ) { onDialogDismissedEvent }
        } else {
            updateAuthPreference(false)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpToolbar(R.string.category_account)
        setPaddingBottom()
        setToolBarScrollFlags()
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        hideKeyboard()
        setPreferencesFromResource(R.xml.settings_account, rootKey)

        //Hides the security  category on TV as it's only Biometric for now
        getPref(R.string.pref_category_security_key)?.hideOn(TV or EMULATOR)

        getPref(R.string.biometric_key)?.hideOn(TV or EMULATOR)?.setOnPreferenceClickListener {
            val ctx = context ?: return@setOnPreferenceClickListener false

            if (deviceHasPasswordPinLock(ctx)) {
                startBiometricAuthentication(
                    activity ?: return@setOnPreferenceClickListener false,
                    R.string.biometric_authentication_title,
                    false
                )
                promptInfo?.let {
                    authCallback = this
                    biometricPrompt?.authenticate(it)
                }
            }

            false
        }

        val syncApis =
            listOf(
                R.string.mal_key to SyncRepo(malApi),
                R.string.kitsu_key to SyncRepo(kitsuApi),
                R.string.anilist_key to SyncRepo(aniListApi),
                R.string.simkl_key to SyncRepo(simklApi),
                R.string.opensubtitles_key to SubtitleRepo(openSubtitlesApi),
                R.string.subdl_key to SubtitleRepo(subDlApi),
                R.string.animeskip_key to PlainAuthRepo(animeSkipApi),
            )

        for ((key, api) in syncApis) {
            getPref(key)?.apply {
                title = api.name
                setOnPreferenceClickListener {
                    val activity = activity ?: return@setOnPreferenceClickListener false
                    val info = api.authUser()
                    val index = api.accounts.indexOfFirst { account -> account.user.id == info?.id }
                    if (api.accounts.isNotEmpty()) {
                        showLoginInfo(activity, api, info, index)
                    } else {
                        addAccount(activity, api)
                    }
                    return@setOnPreferenceClickListener true
                }
            }
        }
    }
}
