package com.lagradost.cloudstream3.ui.quicksearch

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.lagradost.cloudstream3.APIHolder.getApiFromNameNull
import com.lagradost.cloudstream3.CommonActivity.activity
import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.observe
import com.lagradost.cloudstream3.ui.home.HomeFragment.Companion.loadHomepageList
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream3.ui.search.SEARCH_ACTION_LOAD
import com.lagradost.cloudstream3.ui.search.SearchClickCallback
import com.lagradost.cloudstream3.ui.search.SearchHelper
import com.lagradost.cloudstream3.ui.search.SearchViewModel
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.filterProviderByPreferredMedia
import com.lagradost.cloudstream3.utils.AppContextUtils.filterSearchResultByFilmQuality
import com.lagradost.cloudstream3.utils.AppContextUtils.ownShow
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.navigate
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import java.util.concurrent.locks.ReentrantLock

class QuickSearchFragment : Fragment() {
    companion object {
        const val AUTOSEARCH_KEY = "autosearch"
        const val PROVIDER_KEY = "providers"

        fun pushSearch(
            autoSearch: String? = null,
            providers: Array<String>? = null
        ) {
            pushSearch(activity, autoSearch, providers)
        }

        fun pushSearch(
            activity: Activity?,
            autoSearch: String? = null,
            providers: Array<String>? = null
        ) {
            activity.navigate(R.id.global_to_navigation_quick_search, Bundle().apply {
                providers?.let {
                    putStringArray(PROVIDER_KEY, it)
                }
                autoSearch?.let {
                    putString(
                        AUTOSEARCH_KEY,
                        it.trim()
                            .removeSuffix("(DUB)")
                            .removeSuffix("(SUB)")
                            .removeSuffix("(Dub)")
                            .removeSuffix("(Sub)").trim()
                    )
                }
            })
        }

        var clickCallback: ((SearchClickCallback) -> Unit)? = null
    }

    private var providers: Set<String>? = null
    private lateinit var searchViewModel: SearchViewModel
    private var bottomSheetDialog: BottomSheetDialog? = null
    private var uiState by mutableStateOf(QuickSearchUiState())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        activity?.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        )
        searchViewModel = ViewModelProvider(this)[SearchViewModel::class.java]
        bottomSheetDialog?.ownShow()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                CloudStreamThemeAppSettings {
                    QuickSearchScreen(
                        state = uiState,
                        onEvent = ::handleUiEvent,
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixSystemBarsPadding(view, padTop = false, padLeft = isLayout(TV or EMULATOR))

        arguments?.getStringArray(PROVIDER_KEY)?.let {
            providers = it.toSet()
        }

        val isSingleProvider = providers?.size == 1
        val firstProvider = providers?.firstOrNull()
        val isSingleProviderQuickSearch = if (isSingleProvider) {
            getApiFromNameNull(firstProvider)?.hasQuickSearch ?: false
        } else false

        val placeholder = if (isSingleProvider && firstProvider != null) {
            try {
                getString(R.string.search_hint_site).format(firstProvider)
            } catch (_: Exception) {
                getString(R.string.search_hint)
            }
        } else {
            getString(R.string.search_hint)
        }

        uiState = uiState.copy(
            isSingleProvider = isSingleProvider,
            placeholder = placeholder,
        )

        val listLock = ReentrantLock()
        searchViewModel.currentSearch.observe(viewLifecycleOwner) { list ->
            try {
                listLock.lock()
                val newItems = list.mapNotNull { ongoing ->
                    val dataList = ongoing.value.list
                    val dataListFiltered =
                        context?.filterSearchResultByFilmQuality(dataList) ?: dataList
                    if (dataListFiltered.isEmpty()) return@mapNotNull null

                    HomeViewModel.ExpandableHomepageList(
                        HomePageList(ongoing.key, dataListFiltered),
                        ongoing.value.currentPage,
                        ongoing.value.hasNext,
                    )
                }
                uiState = uiState.copy(multiProviderSections = newItems)
            } catch (e: Exception) {
                logError(e)
            } finally {
                listLock.unlock()
            }
        }

        searchViewModel.searchResponse.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Success -> {
                    val data = resource.value
                    val filtered = context?.filterSearchResultByFilmQuality(data.list) ?: data.list
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = null,
                        singleProviderItems = filtered,
                        hasNextPage = data.hasNext,
                    )
                }

                is Resource.Failure -> {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = resource.errorString,
                    )
                }

                is Resource.Loading -> {
                    uiState = uiState.copy(
                        isLoading = true,
                        errorMessage = null,
                    )
                }
            }
        }

        arguments?.getString(AUTOSEARCH_KEY)?.let { autoQuery ->
            uiState = uiState.copy(query = autoQuery)
            search(context, autoQuery, false)
            arguments?.remove(AUTOSEARCH_KEY)
        } ?: run {
            if (isSingleProviderQuickSearch && uiState.query.isNotBlank()) {
                search(context, uiState.query, true)
            }
        }
    }

    private fun handleUiEvent(event: QuickSearchUiEvent) {
        when (event) {
            is QuickSearchUiEvent.QueryChanged -> {
                uiState = uiState.copy(query = event.query)
                val firstProvider = providers?.firstOrNull()
                val isSingleProviderQuickSearch = providers?.size == 1 &&
                    (getApiFromNameNull(firstProvider)?.hasQuickSearch ?: false)
                if (isSingleProviderQuickSearch) {
                    search(context, event.query, true)
                }
            }

            is QuickSearchUiEvent.SubmitSearch -> {
                search(context, event.query, false)
            }

            QuickSearchUiEvent.Back -> {
                activity?.popCurrentPage()
            }

            is QuickSearchUiEvent.ClickResult -> {
                SearchHelper.handleSearchClickCallback(
                    SearchClickCallback(SEARCH_ACTION_LOAD, view ?: View(requireContext()), -1, event.item)
                )
            }

            is QuickSearchUiEvent.ExpandSection -> {
                bottomSheetDialog = activity?.loadHomepageList(
                    event.list,
                    dismissCallback = { bottomSheetDialog = null },
                    expandCallback = { searchViewModel.expandAndReturn(it) },
                )
            }

            QuickSearchUiEvent.LoadMoreSingleProvider -> {
                val firstProvider = providers?.firstOrNull() ?: return
                if (!uiState.hasNextPage) return
                ioSafe {
                    searchViewModel.expandAndReturn(firstProvider)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clickCallback = null
    }

    fun search(context: Context?, query: String, isQuickSearch: Boolean): Boolean {
        (providers ?: context?.filterProviderByPreferredMedia(hasHomePageIsRequired = false)
            ?.map { it.name }?.toSet())?.let { active ->
            searchViewModel.searchAndCancel(
                query = query,
                ignoreSettings = false,
                providersActive = active,
                isQuickSearch = isQuickSearch
            )
            return true
        }
        return false
    }
}
