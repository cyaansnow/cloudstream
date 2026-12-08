package com.lagradost.cloudstream3.ui.settings.extensions

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.lagradost.cloudstream3.CloudStreamApp.Companion.openBrowser
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.VotingApi.canVote
import com.lagradost.cloudstream3.plugins.VotingApi.getVotes
import com.lagradost.cloudstream3.plugins.VotingApi.hasVoted
import com.lagradost.cloudstream3.plugins.VotingApi.vote
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.Coroutines.main
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

class PluginDetailsFragment(val data: PluginViewData) : BottomSheetDialogFragment() {
    private var votesState by mutableIntStateOf(0)
    private var hasVotedState by mutableStateOf(false)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val metadata = data.pluginWrapper.plugin
        hasVotedState = metadata.hasVoted()

        val loadedPlugin = if (data.isDownloaded) {
            (PluginManager.urlPlugins[metadata.url]
                ?: PluginManager.plugins[metadata.url]) as? com.lagradost.cloudstream3.plugins.Plugin
        } else null

        val onSettings: (() -> Unit)? = loadedPlugin?.openSettings?.let { openSettings ->
            {
                try {
                    openSettings.invoke(requireContext())
                } catch (e: Throwable) {
                    Log.e(
                        "PluginAdapter",
                        "Failed to open ${metadata.name} settings: ${Log.getStackTraceString(e)}"
                    )
                }
            }
        }

        ioSafe {
            metadata.getVotes().main {
                votesState = it
                hasVotedState = metadata.hasVoted()
            }
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CloudStreamThemeAppSettings {
                    PluginDetailsComposeSheet(
                        data = data,
                        votes = votesState,
                        hasVoted = hasVotedState,
                        canVote = metadata.canVote(),
                        onVote = {
                            ioSafe {
                                metadata.vote().main {
                                    votesState = it
                                    hasVotedState = metadata.hasVoted()
                                }
                            }
                        },
                        onOpenRepo = {
                            metadata.repositoryUrl?.let { openBrowser(it) }
                        },
                        onOpenSettings = onSettings,
                        onDismiss = { dismissAllowingStateLoss() },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }
}
