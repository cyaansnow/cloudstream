package com.lagradost.cloudstream3.ui.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.lagradost.cloudstream3.APIHolder.apis
import com.lagradost.cloudstream3.MainActivity.Companion.afterRepositoryLoadedEvent
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.plugins.RepositoryManager.PREBUILT_REPOSITORIES
import com.lagradost.cloudstream3.ui.settings.extensions.PluginsViewModel
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow

class SetupFragmentExtensions : Fragment() {
    companion object {
        const val SETUP_EXTENSION_BUNDLE_IS_SETUP = "isSetup"

        /**
         * If false then this is treated a singular screen with a done button
         */
        fun newInstance(isSetup: Boolean): Bundle {
            return Bundle().apply {
                putBoolean(SETUP_EXTENSION_BUNDLE_IS_SETUP, isSetup)
            }
        }
    }

    private val repositoriesState = MutableStateFlow<List<RepositoryData>>(emptyList())

    override fun onResume() {
        super.onResume()
        afterRepositoryLoadedEvent += ::setRepositories
    }

    override fun onStop() {
        super.onStop()
        afterRepositoryLoadedEvent -= ::setRepositories
    }

    private fun setRepositories(success: Boolean = true) {
        repositoriesState.value = (RepositoryManager.getRepositories() + PREBUILT_REPOSITORIES).toList()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val isSetup = arguments?.getBoolean(SETUP_EXTENSION_BUNDLE_IS_SETUP) ?: false
        setRepositories()

        return ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val repositories by repositoriesState.collectAsState()
                CloudStreamThemeAppSettings {
                    SetupExtensionsScreen(
                        step = 2,
                        totalSteps = if (isSetup) 5 else 1,
                        repositories = repositories,
                        onDownloadRepo = { repo ->
                            PluginsViewModel.downloadAll(activity, repo, null)
                        },
                        primaryLabel = stringResource(if (isSetup) R.string.next else R.string.setup_done),
                        onPrimary = {
                            if (isSetup) {
                                if (apis.distinctBy { it.lang }.size > 1) {
                                    findNavController().navigate(
                                        R.id.action_navigation_setup_extensions_to_navigation_setup_provider_languages,
                                    )
                                } else {
                                    findNavController().navigate(
                                        R.id.action_navigation_setup_extensions_to_navigation_setup_media,
                                    )
                                }
                            } else {
                                findNavController().navigate(R.id.navigation_home)
                            }
                        },
                        secondaryLabel = if (isSetup) stringResource(R.string.previous) else null,
                        onSecondary = if (isSetup) {
                            { findNavController().navigate(R.id.navigation_setup_language) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixSystemBarsPadding(view, padTop = false, padBottom = false)
    }
}
