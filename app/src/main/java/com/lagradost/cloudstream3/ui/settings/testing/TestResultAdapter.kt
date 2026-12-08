package com.lagradost.cloudstream3.ui.settings.testing

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.databinding.ProviderTestItemBinding
import com.lagradost.cloudstream3.mvvm.getAllMessages
import com.lagradost.cloudstream3.mvvm.getStackTracePretty
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.ui.BaseDiffCallback
import com.lagradost.cloudstream3.ui.NoStateAdapter
import com.lagradost.cloudstream3.ui.ViewHolderState
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.Coroutines.runOnMainThread
import com.lagradost.cloudstream3.utils.SubtitleHelper.getFlagFromIso
import com.lagradost.cloudstream3.utils.TestingUtils
import com.lagradost.cloudstream3.utils.TestingUtils.Logger
import com.lagradost.cloudstream4.state.LogLevel
import java.io.File

class TestResultAdapter() :
    NoStateAdapter<Triple<MainAPI, TestingUtils.TestResultProvider, Logger>>(
        diffCallback = BaseDiffCallback(
            itemSame = { a, b ->
                a.first.name == b.first.name && a.first.mainUrl == b.first.mainUrl
            },
            contentSame = { a, b ->
                a == b
            })
    ) {
    companion object {
        private fun String.lastLine(): String? {
            return this.lines().lastOrNull { it.isNotBlank() }
        }
    }

    override fun onClearView(holder: ViewHolderState<Any>) {
        val binding = holder.view as? ProviderTestItemBinding ?: return
        clearImage(binding.actionButton)
    }

    override fun onCreateContent(parent: ViewGroup): ViewHolderState<Any> {
        return ViewHolderState(
            ProviderTestItemBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindContent(
        holder: ViewHolderState<Any>,
        item: Triple<MainAPI, TestingUtils.TestResultProvider, Logger>,
        position: Int
    ) {
        val binding = holder.view as? ProviderTestItemBinding ?: return
        val (api, result, log) = item

        val itemView = holder.itemView

        val languageText: TextView = binding.langIcon
        val providerTitle: TextView = binding.mainText
        val statusText: TextView = binding.passedFailedMarker
        val failDescription: TextView = binding.failDescription
        val logButton: ImageView = binding.actionButton

        languageText.text = getFlagFromIso(api.lang)
        providerTitle.text = api.name

        val (resultText, resultColor) = if (result.success) {
            if (log.messageLog.any { it.level == LogLevel.Warning }) {
                R.string.test_warning to R.color.colorTestWarning
            } else {
                R.string.test_passed to R.color.colorTestPass
            }
        } else {
            R.string.test_failed to R.color.colorTestFail
        }

        statusText.setText(resultText)
        statusText.setTextColor(ContextCompat.getColor(itemView.context, resultColor))

        val stackTrace = result.exception?.getStackTracePretty(false)?.ifBlank { null }
        val messages = result.exception?.getAllMessages()?.ifBlank { null }
        val resultLog = log.messageLog.joinToString("\n")
        val fullLog =
            resultLog +
                    (messages?.let { "\n\nError: $it" } ?: "") +
                    (stackTrace?.let { "\n\n$it" } ?: "")

        failDescription.text = messages?.lastLine() ?: resultLog.lastLine()

        logButton.setOnClickListener { view ->
            val act = (view.context as? android.app.Activity)
                ?: com.lagradost.cloudstream3.CommonActivity.activity
                ?: return@setOnClickListener

            com.lagradost.cloudstream3.utils.ComposeDialogHelper.run {
                act.showComposeHostDialog { dismiss ->
                    val colors = com.lagradost.cloudstream4.theme.CloudStreamTheme.colors
                    val spacing = com.lagradost.cloudstream4.theme.CloudStreamTheme.spacing
                    val pluginFile = api.sourcePlugin?.let { File(it) }?.takeIf { it.exists() }

                    com.lagradost.cloudstream4.compose.components.GlassModalSheet(
                        onDismissRequest = dismiss,
                        title = act.getString(R.string.test_log),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = fullLog,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.md))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.End),
                        ) {
                            if (pluginFile != null) {
                                com.lagradost.cloudstream4.compose.components.AppButton(
                                    text = act.getString(R.string.delete_plugin),
                                    style = com.lagradost.cloudstream4.compose.components.AppButtonStyle.Secondary,
                                    onClick = {
                                        dismiss()
                                        ioSafe {
                                            val success = PluginManager.deletePlugin(pluginFile)
                                            runOnMainThread {
                                                if (success) {
                                                    showToast(R.string.plugin_deleted, Toast.LENGTH_SHORT)
                                                } else {
                                                    showToast(R.string.error, Toast.LENGTH_SHORT)
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                            com.lagradost.cloudstream4.compose.components.AppButton(
                                text = act.getString(R.string.ok),
                                style = com.lagradost.cloudstream4.compose.components.AppButtonStyle.Primary,
                                onClick = dismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}