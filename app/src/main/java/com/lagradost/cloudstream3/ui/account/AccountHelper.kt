package com.lagradost.cloudstream3.ui.account

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.DataStoreHelper.getDefaultAccount
import com.lagradost.cloudstream3.utils.UIHelper.navigate

object AccountHelper {
    fun showAccountEditDialog(
        context: Context,
        account: DataStoreHelper.Account,
        isNewAccount: Boolean,
        accountEditCallback: (DataStoreHelper.Account) -> Unit,
        accountDeleteCallback: (DataStoreHelper.Account) -> Unit,
    ) {
        val isDefaultAccount = account.keyIndex == getDefaultAccount(context).keyIndex
        showComposeHostDialog(context = context) { dismiss ->
            AccountEditComposeDialog(
                account = account,
                isNewAccount = isNewAccount,
                isDefaultAccount = isDefaultAccount,
                onSave = { updated ->
                    accountEditCallback.invoke(updated)
                    dismiss()
                },
                onDelete = { toDelete ->
                    accountDeleteCallback.invoke(toDelete)
                    dismiss()
                },
                onDismiss = dismiss,
            )
        }
    }

    fun showPinInputDialog(
        context: Context,
        currentPin: String?,
        editAccount: Boolean,
        forStartup: Boolean = false,
        errorText: String? = null,
        callback: (String?) -> Unit,
    ) {
        val isPinSet = currentPin != null
        val isNewPin = editAccount && !isPinSet
        val isEditPin = editAccount && isPinSet

        val title = if (forStartup) {
            val currentAccount = DataStoreHelper.accounts.firstOrNull {
                it.keyIndex == DataStoreHelper.selectedKeyIndex
            }
            context.getString(R.string.enter_pin_with_name, currentAccount?.name)
        } else {
            context.getString(if (isEditPin) R.string.enter_current_pin else R.string.enter_pin)
        }

        var completed = false
        showComposeHostDialog(
            context = context,
            cancelable = false,
            onDismiss = {
                if (!completed) {
                    if (forStartup) {
                        context.getActivity()?.finish()
                    } else {
                        callback.invoke(null)
                    }
                }
            },
        ) { dismiss ->
            PinInputComposeDialog(
                title = title,
                currentPin = currentPin,
                isNewPin = isNewPin,
                showUseDefaultAccount = forStartup,
                initialError = errorText,
                onUseDefaultAccount = if (forStartup) {
                    {
                        val activity = context.getActivity()
                        if (activity is AccountSelectActivity) {
                            completed = true
                            activity.accountViewModel.handleAccountSelect(
                                getDefaultAccount(context),
                                activity,
                            )
                            dismiss()
                        }
                    }
                } else {
                    null
                },
                onResult = { pin ->
                    completed = true
                    if (pin == null && forStartup) {
                        context.getActivity()?.finish()
                    } else {
                        callback.invoke(pin)
                    }
                    dismiss()
                },
            )
        }
    }

    fun Activity?.showAccountSelectLinear() {
        val activity = this as? MainActivity ?: return
        val viewModel = ViewModelProvider(activity)[AccountViewModel::class.java]
        val currentAccount = DataStoreHelper.accounts.firstOrNull {
            it.keyIndex == DataStoreHelper.selectedKeyIndex
        } ?: getDefaultAccount(activity)

        viewModel.handleAccountSelect(
            currentAccount,
            activity,
            reloadForActivity = true,
        )

        val accountsList = DataStoreHelper.accounts.ifEmpty { arrayOf(currentAccount) }.toList()
        val selectedIndex = DataStoreHelper.selectedKeyIndex

        showComposeHostDialog(context = activity) { dismiss ->
            AccountSwitcherSheet(
                accounts = accountsList,
                selectedKeyIndex = selectedIndex,
                onSelectAccount = { account ->
                    if (account.lockPin != null) {
                        dismiss()
                        showPinInputDialog(activity, account.lockPin, editAccount = false) { pin ->
                            if (pin != null) {
                                viewModel.handleAccountSelect(account, activity)
                            }
                        }
                    } else {
                        viewModel.handleAccountSelect(account, activity)
                        dismiss()
                    }
                },
                onManageAccounts = {
                    dismiss()
                    activity.navigate(
                        R.id.accountSelectActivity,
                        Bundle().apply {
                            putBoolean(AccountSelectActivity2.IS_EDITING_FROM_MAIN_ACTIVITY, true)
                        },
                    )
                },
                onDismiss = dismiss,
            )
        }
    }
}
