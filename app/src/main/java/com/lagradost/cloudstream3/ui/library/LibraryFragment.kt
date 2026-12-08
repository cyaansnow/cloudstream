package com.lagradost.cloudstream3.ui.library

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.appcompat.widget.SearchView
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.APIHolder.allProviders
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getKey
import com.lagradost.cloudstream3.CloudStreamApp.Companion.openBrowser
import com.lagradost.cloudstream3.CloudStreamApp.Companion.setKey
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import com.lagradost.cloudstream3.ui.quicksearch.QuickSearchFragment
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.loadResult
import com.lagradost.cloudstream3.utils.AppContextUtils.loadSearchResult
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream3.utils.DataStoreHelper.currentAccount
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showBottomDialog
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.txt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val LIBRARY_FOLDER = "library_folder"

enum class LibraryOpenerType(@StringRes val stringRes: Int) {
    Default(R.string.action_default),
    Provider(R.string.none),
    Browser(R.string.browser),
    Search(R.string.search),
    None(R.string.none),
}

/** Used to store how the user wants to open said poster */
@Serializable
data class LibraryOpener(
    @JsonProperty("openType") @SerialName("openType") val openType: LibraryOpenerType,
    @JsonProperty("providerData") @SerialName("providerData") val providerData: ProviderLibraryData?,
)

@Serializable
data class ProviderLibraryData(
    @JsonProperty("apiName") @SerialName("apiName") val apiName: String,
)

class LibraryFragment : Fragment() {
    companion object {
        fun newInstance() = LibraryFragment()

        /**
         * Store which page was last seen when exiting the fragment and returning
         */
        const val VIEWPAGER_ITEM_KEY = "viewpager_item"
    }

    private val libraryViewModel: LibraryViewModel by activityViewModels()
    private val uiState = MutableStateFlow(LibraryUiState())
    private var toggleRandomButton = false
    private var searchDebounceJob: Job? = null

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(VIEWPAGER_ITEM_KEY, libraryViewModel.currentPage.value ?: 0)
        super.onSaveInstanceState(outState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by uiState.collectAsState()
                CloudStreamThemeAppSettings {
                    LibraryScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        view?.let { fixLayout(it) }
    }

    private fun fixLayout(view: View) {
        fixSystemBarsPadding(
            view,
            padTop = false,
            padBottom = isLandscape(),
            padLeft = !isLayout(PHONE),
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixLayout(view)

        context?.let { ctx ->
            val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
            toggleRandomButton = settingsManager.getBoolean(
                getString(R.string.random_button_key),
                false,
            )
        }

        uiState.update {
            it.copy(
                showRandomButton = toggleRandomButton,
                canSwitchList = libraryViewModel.availableApiNames.isNotEmpty(),
                hasAccounts = libraryViewModel.availableApiNames.size > 1,
            )
        }

        savedInstanceState?.getInt(VIEWPAGER_ITEM_KEY)?.let { savedPage ->
            if (savedPage >= 0) {
                libraryViewModel.switchPage(savedPage)
                savedInstanceState.putInt(VIEWPAGER_ITEM_KEY, -1)
            }
        }

        libraryViewModel.reloadPages(false)

        libraryViewModel.currentApiName.observe(viewLifecycleOwner) { name ->
            uiState.update {
                it.copy(
                    currentApiName = name ?: "",
                    canSwitchList = libraryViewModel.availableApiNames.isNotEmpty(),
                    hasAccounts = libraryViewModel.availableApiNames.size > 1,
                )
            }
        }

        libraryViewModel.currentPage.observe(viewLifecycleOwner) { page ->
            uiState.update { it.copy(selectedTabIndex = page ?: 0) }
        }

        libraryViewModel.pages.observe(viewLifecycleOwner) { resource ->
            val ctx = context
            val contentState = when (resource) {
                is Resource.Loading -> LibraryContentState.Loading
                is Resource.Failure -> LibraryContentState.Failure(resource.errorString)
                is Resource.Success -> {
                    val tabs = resource.value.map { page ->
                        LibraryPageTab(
                            title = page.title.asStringNull(ctx) ?: "",
                            items = page.items.toList(),
                        )
                    }
                    LibraryContentState.Success(tabs)
                }

                null -> LibraryContentState.Loading
            }
            uiState.update {
                it.copy(
                    contentState = contentState,
                    hasAccounts = libraryViewModel.availableApiNames.size > 1,
                    canSwitchList = libraryViewModel.availableApiNames.isNotEmpty(),
                )
            }
        }
    }

    private fun handleEvent(event: LibraryUiEvent) {
        when (event) {
            is LibraryUiEvent.SwitchLibrary -> {
                val ctx = context ?: return
                val items = libraryViewModel.availableApiNames
                val currentItem = libraryViewModel.currentApiName.value
                activity?.showBottomDialog(
                    items,
                    items.indexOf(currentItem),
                    txt(R.string.select_library).asString(ctx),
                    false,
                    {},
                ) { index ->
                    val selectedItem = items.getOrNull(index) ?: return@showBottomDialog
                    libraryViewModel.switchList(selectedItem)
                }
            }

            is LibraryUiEvent.OpenWithSettings -> {
                val syncName = libraryViewModel.currentSyncApi?.syncIdName ?: return
                activity?.showPluginSelectionDialog(syncName.name, syncName)
            }

            is LibraryUiEvent.OpenSort -> {
                val ctx = context ?: return
                val methods = libraryViewModel.sortingMethods.map {
                    txt(it.stringRes).asString(ctx)
                }
                activity?.showBottomDialog(
                    methods,
                    libraryViewModel.sortingMethods.indexOf(libraryViewModel.currentSortingMethod),
                    txt(R.string.sort_by).asString(ctx),
                    false,
                    {},
                ) { index ->
                    val method = libraryViewModel.sortingMethods.getOrNull(index) ?: return@showBottomDialog
                    libraryViewModel.sort(method)
                }
            }

            is LibraryUiEvent.OpenRandom -> {
                val pages = (libraryViewModel.pages.value as? Resource.Success)?.value ?: return
                val position = libraryViewModel.currentPage.value ?: 0
                val syncIdName = libraryViewModel.currentSyncApi?.syncIdName ?: return
                pages.getOrNull(position)?.items?.randomOrNull()?.let { item ->
                    loadLibraryItem(syncIdName, item.syncId, item)
                }
            }

            is LibraryUiEvent.QueryChanged -> {
                uiState.update { it.copy(searchQuery = event.query) }
                searchDebounceJob?.cancel()
                searchDebounceJob = viewLifecycleOwner.lifecycleScope.launch {
                    delay(400)
                    libraryViewModel.sort(ListSorting.Query, event.query)
                }
            }

            is LibraryUiEvent.SubmitSearch -> {
                searchDebounceJob?.cancel()
                libraryViewModel.sort(ListSorting.Query, event.query)
            }

            is LibraryUiEvent.ClearQuery -> {
                searchDebounceJob?.cancel()
                uiState.update { it.copy(searchQuery = "") }
                libraryViewModel.sort(ListSorting.Query, "")
            }

            is LibraryUiEvent.SelectTab -> {
                libraryViewModel.switchPage(event.index)
            }

            is LibraryUiEvent.ClickItem -> {
                val syncName = libraryViewModel.currentSyncApi?.syncIdName ?: return
                loadLibraryItem(syncName, event.item.syncId, event.item)
            }

            is LibraryUiEvent.ShowItemMetadata -> {
                (activity as? MainActivity)?.loadPopup(event.item, load = false)
            }

            is LibraryUiEvent.Retry -> {
                libraryViewModel.reloadPages(true)
            }
        }
    }

    private fun Activity.showPluginSelectionDialog(
        key: String,
        syncId: SyncIdName,
        apiName: String? = null,
    ) {
        val availableProviders = allProviders.filter {
            it.supportedSyncNames.contains(syncId)
        }.map { it.name } +
            (APIHolder.getApiFromNameNull(apiName)?.let { listOf(it.name) } ?: emptyList())

        val baseOptions = listOf(
            LibraryOpenerType.Default,
            LibraryOpenerType.None,
            LibraryOpenerType.Browser,
            LibraryOpenerType.Search,
        )

        val items = baseOptions.map { txt(it.stringRes).asString(this) } + availableProviders
        val savedSelection = getKey<LibraryOpener>("$currentAccount/$LIBRARY_FOLDER", key)
        val selectedIndex = when {
            savedSelection == null -> 0
            savedSelection.openType == LibraryOpenerType.Provider &&
                savedSelection.providerData?.apiName != null -> {
                availableProviders.indexOf(savedSelection.providerData.apiName)
                    .takeIf { it != -1 }
                    ?.plus(baseOptions.size) ?: 0
            }

            else -> baseOptions.indexOf(savedSelection.openType)
        }

        this.showBottomDialog(
            items,
            selectedIndex,
            txt(R.string.open_with).asString(this),
            false,
            {},
        ) {
            val savedData = if (it < baseOptions.size) {
                LibraryOpener(baseOptions[it], null)
            } else {
                LibraryOpener(LibraryOpenerType.Provider, ProviderLibraryData(items[it]))
            }
            setKey("$currentAccount/$LIBRARY_FOLDER", key, savedData)
        }
    }

    private fun loadLibraryItem(
        syncName: SyncIdName,
        syncId: String,
        card: SearchResponse,
    ) {
        val savedListSelection =
            getKey<LibraryOpener>("$currentAccount/$LIBRARY_FOLDER", syncName.name)

        val savedSelection = getKey<LibraryOpener>(
            "$currentAccount/$LIBRARY_FOLDER",
            syncId,
        ).takeIf {
            it?.openType != LibraryOpenerType.Default
        } ?: savedListSelection

        when (savedSelection?.openType) {
            null, LibraryOpenerType.Default -> {
                if (APIHolder.getApiFromNameNull(card.apiName) != null) {
                    activity?.loadSearchResult(card)
                } else {
                    QuickSearchFragment.pushSearch(activity, card.name)
                }
            }

            LibraryOpenerType.None -> {}
            LibraryOpenerType.Provider ->
                savedSelection.providerData?.apiName?.let { apiName ->
                    activity?.loadResult(card.url, apiName, card.name)
                }

            LibraryOpenerType.Browser -> openBrowser(card.url)
            LibraryOpenerType.Search -> QuickSearchFragment.pushSearch(activity, card.name)
        }
    }
}

class MenuSearchView(context: Context) : SearchView(context)
