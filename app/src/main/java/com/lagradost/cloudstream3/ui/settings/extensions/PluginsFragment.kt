package com.lagradost.cloudstream3.ui.settings.extensions

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.lagradost.cloudstream3.AllLanguagesName
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.mvvm.observe
import com.lagradost.cloudstream3.plugins.PluginWrapper
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.getApiProviderLangSettings
import com.lagradost.cloudstream3.utils.AppUtils.toJson
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showMultiDialog
import com.lagradost.cloudstream3.utils.SubtitleHelper.getNameNextToFlagEmoji
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

const val PLUGINS_BUNDLE_DATA = "data"
const val PLUGINS_BUNDLE_LOCAL = "isLocal"

class PluginsFragment : Fragment() {
    private lateinit var pluginViewModel: PluginsViewModel
    private var queryState by mutableStateOf("")
    private var selectedTypesState by mutableStateOf<Set<String>>(emptySet())
    private var pluginsState by mutableStateOf<List<PluginViewData>>(emptyList())
    private var scrollToTopTrigger by mutableIntStateOf(0)

    override fun onDestroyView() {
        pluginViewModel.clear()
        super.onDestroyView()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        pluginViewModel = ViewModelProvider(this)[PluginsViewModel::class.java]
        pluginViewModel.tvTypes.clear()
        pluginViewModel.selectedLanguages = listOf()
        pluginViewModel.clear()

        activity?.let {
            val providerLangs = it.getApiProviderLangSettings().toList()
            if (!providerLangs.contains(AllLanguagesName)) {
                pluginViewModel.selectedLanguages = mutableListOf("none") + providerLangs
            }
        }

        val repositoryData = arguments?.getString(PLUGINS_BUNDLE_DATA)?.let { data ->
            tryParseJson<RepositoryData>(data)
        }
        val isLocal = arguments?.getBoolean(PLUGINS_BUNDLE_LOCAL) == true

        if (repositoryData == null) {
            activity?.popCurrentPage()
            return ComposeView(requireContext())
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CloudStreamThemeAppSettings {
                    PluginsComposeScreen(
                        title = repositoryData.name,
                        isLocal = isLocal,
                        query = queryState,
                        selectedTypes = selectedTypesState,
                        plugins = pluginsState,
                        scrollToTopTrigger = scrollToTopTrigger,
                        showDownloadAll = !isLocal && BuildConfig.DEBUG,
                        onBack = { activity?.popCurrentPage() },
                        onQueryChange = { newQuery ->
                            queryState = newQuery
                            pluginViewModel.search(newQuery)
                        },
                        onToggleType = { tvType ->
                            val next = selectedTypesState.toMutableSet()
                            if (next.contains(tvType.name)) next.remove(tvType.name)
                            else next.add(tvType.name)
                            selectedTypesState = next
                            pluginViewModel.tvTypes.clear()
                            pluginViewModel.tvTypes.addAll(next)
                            pluginViewModel.updateFilteredPlugins()
                        },
                        onLanguageFilter = {
                            val languagesTagName = pluginViewModel.pluginLanguages
                                .map { langTag ->
                                    Pair(langTag, getNameNextToFlagEmoji(langTag) ?: langTag)
                                }
                                .sortedBy { it.second.substringAfter("\u00a0").lowercase() }
                                .toMutableList()

                            if (languagesTagName.remove(Pair("none", "none"))) {
                                languagesTagName.add(0, Pair("none", getString(R.string.no_data)))
                            }

                            val currentIndexList = pluginViewModel.selectedLanguages.map { langTag ->
                                languagesTagName.indexOfFirst { lang -> lang.first == langTag }
                            }

                            activity?.showMultiDialog(
                                languagesTagName.map { it.second },
                                currentIndexList,
                                getString(R.string.provider_lang_settings),
                                {}
                            ) { selectedList ->
                                pluginViewModel.selectedLanguages =
                                    selectedList.map { languagesTagName[it].first }
                                pluginViewModel.updateFilteredPlugins()
                            }
                        },
                        onDownloadAll = {
                            PluginsViewModel.downloadAll(activity, repositoryData, pluginViewModel)
                        },
                        onPluginAction = { wrapper ->
                            pluginViewModel.handlePluginAction(
                                activity,
                                listOf(repositoryData),
                                wrapper,
                                isLocal
                            )
                        },
                        onPluginDetails = { data ->
                            PluginDetailsFragment(data).show(
                                parentFragmentManager,
                                "PluginDetails"
                            )
                        },
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixSystemBarsPadding(view, padTop = false, padLeft = isLayout(TV or EMULATOR))

        val repositoryData = arguments?.getString(PLUGINS_BUNDLE_DATA)?.let { data ->
            tryParseJson<RepositoryData>(data)
        } ?: return
        val isLocal = arguments?.getBoolean(PLUGINS_BUNDLE_LOCAL) == true

        pluginViewModel.filteredPlugins.observe(viewLifecycleOwner) { (scrollToTop, list) ->
            pluginsState = list
            if (scrollToTop) {
                scrollToTopTrigger++
            }
        }

        if (isLocal) {
            pluginViewModel.updatePluginListLocal()
        } else {
            pluginViewModel.updatePluginList(context, listOf(repositoryData))
        }
    }

    companion object {
        fun newInstance(repositoryData: RepositoryData): Bundle {
            return Bundle().apply {
                putString(PLUGINS_BUNDLE_DATA, repositoryData.toJson())
                putBoolean(PLUGINS_BUNDLE_LOCAL, false)
            }
        }

        fun newLocalInstance(name: String): Bundle {
            return Bundle().apply {
                putString(PLUGINS_BUNDLE_DATA, RepositoryData("", name, "").toJson())
                putBoolean(PLUGINS_BUNDLE_LOCAL, true)
            }
        }
    }
}
