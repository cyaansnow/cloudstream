package com.lagradost.cloudstream3.ui.search

import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.AbsListView
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.preference.PreferenceManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.lagradost.cloudstream3.APIHolder.getApiFromNameNull
import com.lagradost.cloudstream3.AllLanguagesName
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.MainActivity.Companion.afterPluginsLoadedEvent
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.ui.APIRepository
import com.lagradost.cloudstream3.ui.home.showMultiProviderSwitcherSheet
import com.lagradost.cloudstream3.utils.ComposeDialogHelper
import com.lagradost.cloudstream3.ui.home.HomeFragment.Companion.loadHomepageList
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.filterProviderByPreferredMedia
import com.lagradost.cloudstream3.utils.AppContextUtils.filterSearchResultByFilmQuality
import com.lagradost.cloudstream3.utils.AppContextUtils.getApiProviderLangSettings
import com.lagradost.cloudstream3.utils.AppContextUtils.getApiSettings
import com.lagradost.cloudstream3.utils.AppContextUtils.ownHide
import com.lagradost.cloudstream3.utils.AppContextUtils.ownShow
import com.lagradost.cloudstream3.utils.AppContextUtils.setDefaultFocus
import com.lagradost.cloudstream3.utils.Coroutines.main
import com.lagradost.cloudstream3.utils.DataStore.removeKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.DataStoreHelper.currentAccount
import com.lagradost.cloudstream3.utils.SubtitleHelper
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.hideKeyboard
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.locks.ReentrantLock

class SearchFragment : Fragment() {
    companion object {
        fun List<SearchResponse>.filterSearchResponse(): List<SearchResponse> {
            return this.filter { response ->
                if (response is AnimeSearchResponse) {
                    val status = response.dubStatus
                    (status.isNullOrEmpty()) || (status.any {
                        APIRepository.dubStatusActive.contains(it)
                    })
                } else {
                    true
                }
            }
        }

        const val SEARCH_QUERY = "search_query"

        fun newInstance(query: String): Bundle {
            return Bundle().apply {
                if (query.isNotBlank()) putString(SEARCH_QUERY, query)
            }
        }
    }

    private val searchViewModel: SearchViewModel by activityViewModels()
    private val uiState = MutableStateFlow(SearchUiState())
    private var bottomSheetDialog: BottomSheetDialog? = null

    private var isAdvancedSearch: Boolean = true
    private var isSearchSuggestionsEnabled: Boolean = true

    var selectedSearchTypes = mutableListOf<TvType>()
    var selectedApis = mutableSetOf<String>()

    private val speechRecognizerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                if (!matches.isNullOrEmpty()) {
                    val recognizedText = matches[0]
                    uiState.update { it.copy(query = recognizedText, showSuggestions = false) }
                    search(recognizedText)
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        activity?.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        )
        bottomSheetDialog?.ownShow()
        return ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by uiState.collectAsState()
                CloudStreamThemeAppSettings {
                    SearchScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        hideKeyboard()
        bottomSheetDialog?.ownHide()
        super.onDestroyView()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        view?.let { fixLayout(it) }
    }

    override fun onResume() {
        super.onResume()
        searchViewModel.clearSuggestions()
        afterPluginsLoadedEvent += ::reloadRepos
    }

    override fun onStop() {
        super.onStop()
        afterPluginsLoadedEvent -= ::reloadRepos
    }

    /**
     * Will filter all providers by preferred media and selectedSearchTypes.
     * If that results in no available providers then only filter
     * providers by preferred media
     */
    fun search(query: String?) {
        if (query == null) return
        searchViewModel.clearSuggestions()
        if (query.isBlank()) {
            searchViewModel.clearSearch()
            searchViewModel.updateHistory()
            uiState.update { it.copy(resultsState = SearchResultsState.Idle, showSuggestions = false) }
            return
        }
        uiState.update { it.copy(resultsState = SearchResultsState.Loading, showSuggestions = false) }
        context?.let { ctx ->
            val default = enumValues<TvType>().sorted().filter { it != TvType.NSFW }
                .map { it.ordinal.toString() }.toSet()
            val preferredTypes = (PreferenceManager.getDefaultSharedPreferences(ctx)
                .getStringSet(this.getString(R.string.prefer_media_type_key), default)
                ?.ifEmpty { default } ?: default)
                .mapNotNull { it.toIntOrNull() ?: return@mapNotNull null }

            val settings = ctx.getApiSettings()

            val baseApis = if (selectedApis.isNotEmpty()) {
                selectedApis.map { name ->
                    name to getApiFromNameNull(name)?.supportedTypes
                }.filter { (_, types) ->
                    types == null || types.any { preferredTypes.contains(it.ordinal) }
                }.ifEmpty {
                    selectedApis.map { it to null }
                }
            } else {
                settings.map { name ->
                    name to getApiFromNameNull(name)?.supportedTypes
                }.filter { (_, types) ->
                    types?.any { preferredTypes.contains(it.ordinal) } == true
                }
            }

            searchViewModel.searchAndCancel(
                query = query,
                providersActive = baseApis.filter { (_, types) ->
                    selectedSearchTypes.isEmpty() || types == null || types.any { selectedSearchTypes.contains(it) }
                }.ifEmpty { baseApis }.map { it.first }.toSet()
            )
        }
    }

    private fun updateProviderFilterMeta() {
        val ctx = context ?: return
        val validAPIs = ctx.filterProviderByPreferredMedia(hasHomePageIsRequired = false)
        val availableTypes = validAPIs.flatMap { it.supportedTypes }.distinct()
        val label = when {
            selectedApis.isEmpty() || selectedApis.size >= validAPIs.size -> ""
            selectedApis.size == 1 -> selectedApis.first()
            else -> "${selectedApis.size}"
        }
        uiState.update {
            it.copy(
                availableTypes = availableTypes,
                selectedTypes = selectedSearchTypes.toSet(),
                providerFilterLabel = label,
            )
        }
    }

    private fun reloadRepos(success: Boolean = false) = main {
        searchViewModel.reloadRepos()
        updateProviderFilterMeta()
    }

    private fun fixLayout(view: View) {
        fixSystemBarsPadding(
            view,
            padTop = false,
            padBottom = isLandscape(),
            padLeft = isLayout(TV or EMULATOR)
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixLayout(view)

        val settingsManager = context?.let { PreferenceManager.getDefaultSharedPreferences(it) }
        isAdvancedSearch = settingsManager?.getBoolean("advanced_search", true) ?: true
        isSearchSuggestionsEnabled = settingsManager?.getBoolean("search_suggestions_enabled", true) ?: true

        selectedSearchTypes = DataStoreHelper.searchPreferenceTags.toMutableList()
        selectedApis = DataStoreHelper.searchPreferenceProviders.toMutableSet()

        val hasVoice = context?.let { SpeechRecognizer.isRecognitionAvailable(it) } ?: false
        uiState.update { it.copy(hasVoiceSearch = hasVoice) }
        updateProviderFilterMeta()

        searchViewModel.searchResponse.observe(viewLifecycleOwner) { res ->
            if (uiState.value.query.isBlank()) {
                uiState.update { it.copy(resultsState = SearchResultsState.Idle) }
                return@observe
            }
            if (isAdvancedSearch) return@observe
            when (res) {
                is Resource.Loading -> {
                    uiState.update { it.copy(resultsState = SearchResultsState.Loading) }
                }

                is Resource.Success -> {
                    val items = res.value.list
                    uiState.update { it.copy(resultsState = SearchResultsState.Flat(items)) }
                }

                is Resource.Failure -> {
                    uiState.update { it.copy(resultsState = SearchResultsState.Failure(res.errorString)) }
                }
            }
        }

        val listLock = ReentrantLock()
        searchViewModel.currentSearch.observe(viewLifecycleOwner) { list ->
            if (uiState.value.query.isBlank() || !isAdvancedSearch) return@observe
            try {
                listLock.lock()
                val pinnedOrder = DataStoreHelper.pinnedProviders.reversedArray()
                val sortedList = list.toList().sortedWith(compareBy { (providerName, _) ->
                    val index = pinnedOrder.indexOf(providerName)
                    if (index == -1) Int.MAX_VALUE else index
                })
                val sections = sortedList.map { (providerName, providerData) ->
                    val dataList = providerData.list
                    val dataListFiltered =
                        context?.filterSearchResultByFilmQuality(dataList) ?: dataList
                    HomeViewModel.ExpandableHomepageList(
                        HomePageList(providerName, dataListFiltered),
                        providerData.currentPage,
                        providerData.hasNext
                    )
                }.filter { it.list.list.isNotEmpty() }

                uiState.update { it.copy(resultsState = SearchResultsState.Grouped(sections)) }
            } catch (e: Exception) {
                logError(e)
            } finally {
                listLock.unlock()
            }
        }

        searchViewModel.currentHistory.observe(viewLifecycleOwner) { list ->
            uiState.update { it.copy(history = list) }
        }

        searchViewModel.searchSuggestions.observe(viewLifecycleOwner) { suggestions ->
            uiState.update {
                it.copy(
                    suggestions = suggestions,
                    showSuggestions = suggestions.isNotEmpty() && isSearchSuggestionsEnabled && it.query.isNotBlank()
                )
            }
        }

        var sq = arguments?.getString(SEARCH_QUERY) ?: savedInstanceState?.getString(SEARCH_QUERY)
        if (sq.isNullOrBlank()) {
            sq = MainActivity.nextSearchQuery
        }
        sq?.let { query ->
            if (query.isNotBlank()) {
                uiState.update { it.copy(query = query, showSuggestions = false) }
                search(query)
                arguments?.remove(SEARCH_QUERY)
                savedInstanceState?.remove(SEARCH_QUERY)
                MainActivity.nextSearchQuery = null
            }
        }

        searchViewModel.updateHistory()
    }

    private fun openProviderFilterDialog() {
        val ctx = context ?: return
        val validAPIs = ctx.filterProviderByPreferredMedia(hasHomePageIsRequired = false)
        var currentValidApis = listOf<MainAPI>()
        val currentSelectedApis = if (selectedApis.isEmpty()) {
            validAPIs.map { it.name }.toMutableSet()
        } else {
            selectedApis.toMutableSet()
        }

        val previousSelectedApis = selectedApis.toSet()
        val previousSelectedSearchTypes = selectedSearchTypes.toSet()

        val isMultiLang = ctx.getApiProviderLangSettings().let { set ->
            set.size > 1 || set.contains(AllLanguagesName)
        }

        ctx.showMultiProviderSwitcherSheet(
            title = getString(R.string.search_provider_text_providers),
            availableTypes = validAPIs.flatMap { api -> api.supportedTypes }.distinct(),
            initialSelectedTypes = selectedSearchTypes.toList(),
            initialSelectedApis = currentSelectedApis,
            isMultiLang = isMultiLang,
            computeItems = { types ->
                DataStoreHelper.searchPreferenceTags = types
                if (types.isEmpty()) {
                    validAPIs.sortedBy { it.name.lowercase() }
                } else {
                    validAPIs.filter { api ->
                        api.supportedTypes.any { types.contains(it) }
                    }.sortedBy { it.name.lowercase() }
                }
            },
            onTypesChanged = { list ->
                if (selectedSearchTypes.toSet() != list.toSet()) {
                    selectedSearchTypes.clear()
                    selectedSearchTypes.addAll(list)
                }
            },
            onConfirm = { chosenApis ->
                DataStoreHelper.searchPreferenceProviders = chosenApis.toList()
                selectedApis = chosenApis.toMutableSet()
                updateProviderFilterMeta()
                if (previousSelectedApis != selectedApis.toSet() || previousSelectedSearchTypes != selectedSearchTypes.toSet()) {
                    val currentQuery = uiState.value.query
                    if (currentQuery.isNotBlank()) {
                        search(currentQuery)
                    }
                }
            },
        )
    }

    private fun handleEvent(event: SearchUiEvent) {
        val anchorView = view ?: return
        when (event) {
            is SearchUiEvent.QueryChanged -> {
                val newText = event.query
                val showHistory = newText.isBlank()
                uiState.update {
                    it.copy(
                        query = newText,
                        showSuggestions = !showHistory && isSearchSuggestionsEnabled,
                        resultsState = if (showHistory) SearchResultsState.Idle else it.resultsState,
                    )
                }
                if (showHistory) {
                    searchViewModel.clearSearch()
                    searchViewModel.updateHistory()
                    searchViewModel.clearSuggestions()
                } else if (isSearchSuggestionsEnabled) {
                    searchViewModel.fetchSuggestions(newText)
                }
            }

            is SearchUiEvent.SubmitSearch -> {
                val q = event.query
                uiState.update { it.copy(query = q, showSuggestions = false) }
                search(q)
                hideKeyboard(anchorView)
            }

            SearchUiEvent.ClearQuery -> {
                uiState.update {
                    it.copy(
                        query = "",
                        showSuggestions = false,
                        resultsState = SearchResultsState.Idle,
                    )
                }
                searchViewModel.clearSearch()
                searchViewModel.updateHistory()
                searchViewModel.clearSuggestions()
            }

            SearchUiEvent.StartVoiceSearch -> {
                val ctx = context ?: return
                try {
                    if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
                        showToast(R.string.speech_recognition_unavailable)
                    } else {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, ctx.getString(R.string.begin_speaking))
                        }
                        speechRecognizerLauncher.launch(intent)
                    }
                } catch (_: Throwable) {
                    showToast(R.string.speech_recognition_unavailable)
                }
            }

            SearchUiEvent.OpenProviderFilter -> {
                openProviderFilterDialog()
            }

            is SearchUiEvent.ToggleTvType -> {
                if (selectedSearchTypes.contains(event.type)) {
                    selectedSearchTypes.remove(event.type)
                } else {
                    selectedSearchTypes.add(event.type)
                }
                DataStoreHelper.searchPreferenceTags = selectedSearchTypes.toList()
                updateProviderFilterMeta()
                val currentQuery = uiState.value.query
                if (currentQuery.isNotBlank()) {
                    search(currentQuery)
                }
            }

            is SearchUiEvent.ClickHistory -> {
                val item = event.item
                searchViewModel.clearSearch()
                if (item.type.isNotEmpty()) {
                    selectedSearchTypes.clear()
                    selectedSearchTypes.addAll(item.type)
                    DataStoreHelper.searchPreferenceTags = selectedSearchTypes.toList()
                    updateProviderFilterMeta()
                }
                uiState.update { it.copy(query = item.searchText, showSuggestions = false) }
                search(item.searchText)
            }

            is SearchUiEvent.DeleteHistory -> {
                context?.removeKey("$currentAccount/$SEARCH_HISTORY_KEY", event.item.key)
                searchViewModel.updateHistory()
            }

            SearchUiEvent.ClearHistory -> {
                val ctx = activity ?: return
                ComposeDialogHelper.run {
                    ctx.showComposeHostDialog { dismiss ->
                        com.lagradost.cloudstream4.compose.ActionDialog(
                            title = ctx.getString(R.string.clear_history),
                            text = ctx.getString(R.string.delete_message).format(ctx.getString(R.string.history)),
                            confirmText = ctx.getString(R.string.sort_clear),
                            dismissText = ctx.getString(R.string.cancel),
                            dismiss = dismiss,
                            confirm = {
                                ctx.removeKeys("$currentAccount/$SEARCH_HISTORY_KEY")
                                searchViewModel.updateHistory()
                                dismiss()
                            },
                        )
                    }
                }
            }

            is SearchUiEvent.ClickSuggestion -> {
                uiState.update { it.copy(query = event.suggestion, showSuggestions = false) }
                search(event.suggestion)
                hideKeyboard(anchorView)
            }

            is SearchUiEvent.ClickMedia -> {
                SearchHelper.handleSearchClickCallback(
                    SearchClickCallback(SEARCH_ACTION_LOAD, anchorView, -1, event.item)
                )
            }

            is SearchUiEvent.ExpandProvider -> {
                bottomSheetDialog = activity?.loadHomepageList(
                    event.section,
                    dismissCallback = { bottomSheetDialog = null },
                    expandCallback = { name -> searchViewModel.expandAndReturn(name) }
                )
            }

            SearchUiEvent.Retry -> {
                val currentQuery = uiState.value.query
                if (currentQuery.isNotBlank()) {
                    search(currentQuery)
                }
            }
        }
    }
}
