package com.lagradost.cloudstream3.ui.home

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.net.toUri
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.lagradost.api.Log
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.APIHolder.apis
import com.lagradost.cloudstream3.APIHolder.getApiFromNameNull
import com.lagradost.cloudstream3.AllLanguagesName
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.databinding.HomeEpisodesExpandedBinding
import com.lagradost.cloudstream3.databinding.HomeSelectMainpageBinding
import com.lagradost.cloudstream3.databinding.TvtypesChipsBinding
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.observe
import com.lagradost.cloudstream3.mvvm.observeNullable
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.ui.APIRepository.Companion.noneApi
import com.lagradost.cloudstream3.ui.APIRepository.Companion.randomApi
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.ui.account.AccountHelper.showAccountSelectLinear
import com.lagradost.cloudstream3.ui.account.AccountViewModel
import com.lagradost.cloudstream3.ui.result.ResultViewModel2
import com.lagradost.cloudstream3.ui.result.START_ACTION_RESUME_LATEST
import com.lagradost.cloudstream3.ui.result.getId
import com.lagradost.cloudstream3.ui.search.SEARCH_ACTION_LOAD
import com.lagradost.cloudstream3.ui.search.SEARCH_ACTION_PLAY_FILE
import com.lagradost.cloudstream3.ui.search.SearchAdapter
import com.lagradost.cloudstream3.ui.search.SearchClickCallback
import com.lagradost.cloudstream3.ui.search.SearchHelper.handleSearchClickCallback
import com.lagradost.cloudstream3.ui.setRecycledViewPool
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.filterProviderByPreferredMedia
import com.lagradost.cloudstream3.utils.AppContextUtils.getApiProviderLangSettings
import com.lagradost.cloudstream3.utils.AppContextUtils.isNetworkAvailable
import com.lagradost.cloudstream3.utils.AppContextUtils.isRecyclerScrollable
import com.lagradost.cloudstream3.utils.AppContextUtils.loadSearchResult
import com.lagradost.cloudstream3.utils.AppContextUtils.openBrowser
import com.lagradost.cloudstream3.utils.AppContextUtils.ownHide
import com.lagradost.cloudstream3.utils.AppContextUtils.ownShow
import com.lagradost.cloudstream3.utils.AppContextUtils.setDefaultFocus
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.EmptyEvent
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showBottomDialog
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showOptionSelectStringRes
import com.lagradost.cloudstream3.utils.SubtitleHelper.getFlagFromIso
import com.lagradost.cloudstream3.utils.TvChannelUtils
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.getSpanCount
import com.lagradost.cloudstream3.utils.UIHelper.navigate
import com.lagradost.cloudstream3.utils.UIHelper.popupMenuNoIconsAndNoStringRes
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import android.content.res.Configuration

private const val TAG = "HomeFragment"

class HomeFragment : Fragment() {
    companion object {
        // Used for configuration changed events to fix any popups that are not attached to a fragment
        val configEvent = EmptyEvent()
        var currentSpan = 1

        private val errorProfilePics = listOf(
            R.drawable.monke_benene,
            R.drawable.monke_burrito,
            R.drawable.monke_coco,
            R.drawable.monke_cookie,
            R.drawable.monke_flusdered,
            R.drawable.monke_funny,
            R.drawable.monke_like,
            R.drawable.monke_party,
            R.drawable.monke_sob,
            R.drawable.monke_drink,
        )

        val errorProfilePic = errorProfilePics.random()

        fun Context.getDisplayName(apiName: String?): String? {
            return when (apiName) {
                noneApi.name -> getString(R.string.none)
                randomApi.name -> getString(R.string.home_random)
                else -> apiName
            }
        }

        //fun Activity.loadHomepageList(
        //    item: HomePageList,
        //    deleteCallback: (() -> Unit)? = null,
        //) {
        //    loadHomepageList(
        //        expand = HomeViewModel.ExpandableHomepageList(item, 1, false),
        //        deleteCallback = deleteCallback,
        //        expandCallback = null
        //    )
        //}

        // returns a BottomSheetDialog that will be hidden with OwnHidden upon hide, and must be saved to be able call ownShow in onCreateView

        fun Activity.loadHomepageList(
            expand: HomeViewModel.ExpandableHomepageList,
            deleteCallback: (() -> Unit)? = null,
            expandCallback: (suspend (String) -> HomeViewModel.ExpandableHomepageList?)? = null,
            dismissCallback: (() -> Unit),
        ): BottomSheetDialog {
            val context = this
            val bottomSheetDialogBuilder = BottomSheetDialog(context)
            val item = expand.list
            val itemsState = androidx.compose.runtime.mutableStateOf(item.list)
            val hasNextState = androidx.compose.runtime.mutableStateOf(expand.hasNext)
            var isLoadingMore = false

            val composeView = androidx.compose.ui.platform.ComposeView(context).apply {
                setViewCompositionStrategy(
                    androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindow
                )
                setContent {
                    com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings {
                        ExpandedGridScreen(
                            title = item.name,
                            items = itemsState.value,
                            isHorizontalImages = item.isHorizontalImages,
                            hasNext = hasNextState.value,
                            canDelete = deleteCallback != null,
                            onItemClick = { response ->
                                val callback = SearchClickCallback(
                                    SEARCH_ACTION_LOAD,
                                    this,
                                    -1,
                                    response
                                )
                                handleSearchClickCallback(callback)
                                bottomSheetDialogBuilder.ownHide()
                            },
                            onLoadMore = {
                                if (!isLoadingMore && hasNextState.value && expandCallback != null) {
                                    isLoadingMore = true
                                    ioSafe {
                                        try {
                                            val newExpand = expandCallback.invoke(item.name)
                                            if (newExpand != null) {
                                                itemsState.value = newExpand.list.list
                                                hasNextState.value = newExpand.hasNext
                                            }
                                        } finally {
                                            isLoadingMore = false
                                        }
                                    }
                                }
                            },
                            onDeleteAll = deleteCallback?.let { cb ->
                                {
                                    cb.invoke()
                                    bottomSheetDialogBuilder.dismissSafe(this@loadHomepageList)
                                }
                            },
                            onDismiss = {
                                bottomSheetDialogBuilder.dismissSafe(this@loadHomepageList)
                            },
                        )
                    }
                }
            }

            bottomSheetDialogBuilder.setContentView(composeView)
            bottomSheetDialogBuilder.window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            )
            bottomSheetDialogBuilder.behavior.state =
                com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
            bottomSheetDialogBuilder.behavior.skipCollapsed = true
            bottomSheetDialogBuilder.setOnDismissListener {
                dismissCallback.invoke()
            }
            bottomSheetDialogBuilder.show()
            return bottomSheetDialogBuilder
        }

        private fun getPairList(
            anime: Chip?,
            cartoons: Chip?,
            tvs: Chip?,
            docs: Chip?,
            movies: Chip?,
            asian: Chip?,
            livestream: Chip?,
            torrent: Chip?,
            nsfw: Chip?,
            others: Chip?,
        ): List<Pair<Chip?, List<TvType>>> {
            // This list should be same order as home screen to aid navigation
            return listOf(
                Pair(movies, listOf(TvType.Movie)),
                Pair(tvs, listOf(TvType.TvSeries)),
                Pair(anime, listOf(TvType.Anime, TvType.OVA, TvType.AnimeMovie)),
                Pair(asian, listOf(TvType.AsianDrama)),
                Pair(cartoons, listOf(TvType.Cartoon)),
                Pair(docs, listOf(TvType.Documentary)),
                Pair(livestream, listOf(TvType.Live)),
                Pair(torrent, listOf(TvType.Torrent)),
                Pair(nsfw, listOf(TvType.NSFW)),
                Pair(others, listOf(TvType.Others)),
            )
        }

        private fun getPairList(header: TvtypesChipsBinding) = getPairList(
            header.homeSelectAnime,
            header.homeSelectCartoons,
            header.homeSelectTvSeries,
            header.homeSelectDocumentaries,
            header.homeSelectMovies,
            header.homeSelectAsian,
            header.homeSelectLivestreams,
            header.homeSelectTorrents,
            header.homeSelectNsfw,
            header.homeSelectOthers
        )

        fun validateChips(header: TvtypesChipsBinding?, validTypes: List<TvType>) {
            if (header == null) return
            val pairList = getPairList(header)
            for ((button, types) in pairList) {
                val isValid = validTypes.any { types.contains(it) }
                button?.isVisible = isValid
            }
        }

        fun updateChips(header: TvtypesChipsBinding?, selectedTypes: List<TvType>) {
            if (header == null) return
            val pairList = getPairList(header)
            for ((button, types) in pairList) {
                button?.isChecked =
                    button.isVisible && selectedTypes.any { types.contains(it) }
            }
        }

        fun bindChips(
            header: TvtypesChipsBinding?,
            selectedTypes: List<TvType>,
            validTypes: List<TvType>,
            callback: (List<TvType>) -> Unit
        ) {
            bindChips(header, selectedTypes, validTypes, callback, null, null)
        }

        fun bindChips(
            header: TvtypesChipsBinding?,
            selectedTypes: List<TvType>,
            validTypes: List<TvType>,
            callback: (List<TvType>) -> Unit,
            nextFocusDown: Int?,
            nextFocusUp: Int?
        ) {
            if (header == null) return
            val pairList = getPairList(header)
            for ((button, types) in pairList) {
                val isValid = validTypes.any { types.contains(it) }
                button?.isVisible = isValid
                button?.isChecked = isValid && selectedTypes.any { types.contains(it) }
                button?.isFocusable = true
                if (isLayout(TV)) {
                    button?.isFocusableInTouchMode = true
                }

                if (nextFocusDown != null)
                    button?.nextFocusDownId = nextFocusDown

                if (nextFocusUp != null)
                    button?.nextFocusUpId = nextFocusUp

                button?.setOnCheckedChangeListener { _, _ ->
                    val list = ArrayList<TvType>()
                    for ((sbutton, vvalidTypes) in pairList) {
                        if (sbutton?.isChecked == true)
                            list.addAll(vvalidTypes)
                    }
                    callback(list)
                }
            }
        }

        fun Context.selectHomepage(selectedApiName: String?, callback: (String) -> Unit) {
            val validAPIs = filterProviderByPreferredMedia().toMutableList()

            validAPIs.add(0, randomApi)
            validAPIs.add(0, noneApi)
            //val builder: AlertDialog.Builder = AlertDialog.Builder(this)
            //builder.setView(R.layout.home_select_mainpage)
            val isMultiLang = getApiProviderLangSettings().let { set ->
                set.size > 1 || set.contains(AllLanguagesName)
            }
            val preSelectedTypes = DataStoreHelper.homePreference.toMutableList()

            showSingleProviderSwitcherSheet(
                title = getString(R.string.home_change_provider_img_des),
                validAPIs = validAPIs,
                selectedApiName = selectedApiName,
                availableTypes = validAPIs.flatMap { it.supportedTypes }.distinct(),
                initialSelectedTypes = preSelectedTypes,
                isMultiLang = isMultiLang,
                getDisplayName = { getDisplayName(it) ?: it },
                computeItems = { types ->
                    DataStoreHelper.homePreference = types
                    val pinnedp = DataStoreHelper.pinnedProviders.toList()
                    val pinnedSet = pinnedp.toHashSet()
                    val sortedApis = validAPIs
                        .filter {
                            val isPinned = pinnedSet.contains(it.name)
                            if (isPinned && !types.contains(TvType.NSFW)) {
                                if (it.supportedTypes.all { type -> type == TvType.NSFW }) return@filter false
                            }
                            it.hasMainPage && (isPinned || it.supportedTypes.any(types::contains))
                        }
                        .sortedBy { it.name.lowercase() }

                    val sortedApiMap = LinkedHashMap<String, MainAPI>().apply {
                        sortedApis.forEach { put(it.name, it) }
                    }
                    val pinnedApis = pinnedp.asReversed().mapNotNull { sortedApiMap[it] }
                    val remainingApis = sortedApis.filterNot { pinnedSet.contains(it.name) }

                    val list = mutableListOf<MainAPI>().apply {
                        addAll(validAPIs.take(2))
                        addAll(pinnedApis)
                        addAll(remainingApis)
                    }
                    list to pinnedSet
                },
                onTypesChanged = { types ->
                    preSelectedTypes.clear()
                    preSelectedTypes.addAll(types)
                },
                onTogglePin = { apiName ->
                    val pinnedp = DataStoreHelper.pinnedProviders.toMutableList()
                    if (pinnedp.contains(apiName)) pinnedp.remove(apiName) else pinnedp.add(apiName)
                    DataStoreHelper.pinnedProviders = pinnedp.toTypedArray()
                },
                onSelect = { apiName ->
                    callback(apiName)
                },
            )
        }
    }

    private val homeViewModel: HomeViewModel by activityViewModels()
    private val accountViewModel: AccountViewModel by activityViewModels()

    fun addMovies(cards: List<SearchResponse>) {
        val ctx = context ?: run {
            Log.e(TAG, "Context is null, aborting addMovies")
            return
        }

        try {
            val existingId = TvChannelUtils.getChannelId(ctx, getString(R.string.app_name))
            if (existingId != null) {
                Log.d(TAG, "Channel ID: $existingId")

                val programCards = cards

                TvChannelUtils.addPrograms(
                    context = ctx,
                    channelId = existingId,
                    items = programCards
                )
            } else {
                Log.d(TAG, "Channel does not exist")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error adding movies: $e")
        }
    }

    private fun deleteAll() {
        val ctx = context ?: run {
            Log.e(TAG, "Context is null, aborting deleteAll")
            return
        }

        try {
            val existingId = TvChannelUtils.getChannelId(ctx, getString(R.string.app_name))
            if (existingId != null) {
                Log.d(TAG, "Channel ID: $existingId")
                TvChannelUtils.deleteStoredPrograms(ctx)
            } else {
                Log.d(TAG, "Channel does not exist")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting programs: ${e.message}")
        }
    }

    private val uiState = MutableStateFlow(HomeUiState())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        bottomSheetDialog?.ownShow()
        return ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by uiState.collectAsState()
                CloudStreamThemeAppSettings {
                    HomeScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        bottomSheetDialog?.ownHide()
        super.onDestroyView()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        view?.let { fixLayout(it) }
    }

    private var currentApiName: String? = null
    private var toggleRandomButton = false

    private var bottomSheetDialog: BottomSheetDialog? = null

    var lastSavedHomepage: String? = null

    fun saveHomepageToTV(page: Map<String, HomeViewModel.ExpandableHomepageList>) {
        // No need to update for phone
        if (isLayout(PHONE)) {
            return
        }
        val (name, data) = page.entries.firstOrNull() ?: return
        // Modifying homepage is an expensive operation, and therefore we avoid it at all cost
        if (name == lastSavedHomepage) {
            return
        }
        Log.i(TAG, "Adding programs $name to TV")
        lastSavedHomepage = name
        ioSafe {
            // empty the channel
            deleteAll()
            // insert the program from first array
            addMovies(data.list.list)
        }
    }

    private fun fixLayout(view: View) {
        fixSystemBarsPadding(
            view,
            padTop = false,
            padBottom = isLandscape(),
            padLeft = isLayout(TV or EMULATOR)
        )

        // Fix grid
        configEvent.invoke()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixLayout(view)
        context?.let { HomeChildItemAdapter.updatePosterSize(it) }

        val ctx = context
        val settingsManager = ctx?.let { PreferenceManager.getDefaultSharedPreferences(it) }
        toggleRandomButton = settingsManager?.getBoolean(
            getString(R.string.random_button_key),
            false
        ) ?: false
        val showTvClock = isLayout(TV) && (settingsManager?.getBoolean(
            getString(R.string.tv_layout_clock_key),
            false
        ) ?: false)

        uiState.update { it.copy(showTvClock = showTvClock) }

        homeViewModel.currentAccount.observe(viewLifecycleOwner) { account ->
            uiState.update { state ->
                state.copy(
                    accountName = account?.name,
                    accountImageUrl = account?.customImage,
                    accountImageRes = account?.let { acc ->
                        if (acc.customImage == null) {
                            DataStoreHelper.profileImages.getOrNull(acc.defaultImageIndex)
                                ?: DataStoreHelper.profileImages.firstOrNull()
                        } else null
                    },
                )
            }
        }

        homeViewModel.apiName.observe(viewLifecycleOwner) { apiName ->
            currentApiName = apiName
            val displayApiName = context?.getDisplayName(apiName) ?: apiName
            val api = APIHolder.getApiFromNameNull(apiName)
            val plugin = api?.sourcePlugin?.let { PluginManager.plugins[it] } as? Plugin
            uiState.update { state ->
                state.copy(
                    apiName = apiName,
                    displayApiName = displayApiName,
                    providerIconUrl = api.getProviderIconUrl(),
                    isNoneApi = apiName == noneApi.name,
                    hasProviderSettings = plugin?.openSettings != null,
                )
            }
        }

        homeViewModel.preview.observe(viewLifecycleOwner) { data ->
            val previewState = when (data) {
                is Resource.Loading -> HomePreviewState.Loading
                is Resource.Success -> {
                    val (hasMore, items) = data.value
                    if (items.isEmpty()) HomePreviewState.Empty
                    else HomePreviewState.Success(items = items, hasMoreItems = hasMore)
                }
                is Resource.Failure -> HomePreviewState.Empty
            }
            uiState.update { it.copy(previewState = previewState) }
        }

        homeViewModel.resumeWatching.observe(viewLifecycleOwner) { list ->
            uiState.update { it.copy(resumeWatching = list) }
        }

        homeViewModel.bookmarks.observe(viewLifecycleOwner) { (_, list) ->
            uiState.update {
                it.copy(
                    bookmarks = list,
                    bookmarkedUrls = list.map { item -> item.url }.toSet(),
                )
            }
        }

        homeViewModel.availableWatchStatusTypes.observe(viewLifecycleOwner) { (selected, available) ->
            uiState.update {
                it.copy(
                    selectedWatchTypes = selected,
                    availableWatchTypes = available,
                )
            }
        }

        homeViewModel.page.observe(viewLifecycleOwner) { data ->
            val plugin = APIHolder.getApiFromNameNull(homeViewModel.apiName.value)
                ?.sourcePlugin?.let { PluginManager.plugins[it] } as? Plugin

            when (data) {
                is Resource.Success -> {
                    val d = data.value
                    saveHomepageToTV(d)
                    val hasItems = d.values.any { it.list.list.isNotEmpty() }
                    uiState.update {
                        it.copy(
                            hasProviderSettings = plugin?.openSettings != null,
                            showRandomButton = toggleRandomButton && hasItems,
                            pageState = HomePageState.Success(lists = d.values.toList()),
                        )
                    }
                }

                is Resource.Failure -> {
                    val hasNoNetworkConnection = context?.isNetworkAvailable() == false
                    val isNetworkError = data.isNetworkError
                    val errorText = if (hasNoNetworkConnection) {
                        getString(R.string.no_internet_connection)
                    } else {
                        data.errorString
                    }
                    uiState.update {
                        it.copy(
                            hasProviderSettings = plugin?.openSettings != null,
                            showRandomButton = false,
                            pageState = HomePageState.Failure(
                                errorText = errorText,
                                isNetworkError = isNetworkError,
                                hasNoNetworkConnection = hasNoNetworkConnection,
                                canOpenInBrowser = !hasNoNetworkConnection,
                            ),
                        )
                    }
                }

                is Resource.Loading -> {
                    uiState.update {
                        it.copy(
                            hasProviderSettings = plugin?.openSettings != null,
                            showRandomButton = false,
                            pageState = HomePageState.Loading,
                        )
                    }
                }
            }
        }

        homeViewModel.popup.observe(viewLifecycleOwner) { item ->
            if (item == null) {
                bottomSheetDialog?.dismissSafe()
                bottomSheetDialog = null
                return@observe
            }

            // don't recreate
            if (bottomSheetDialog != null) {
                return@observe
            }

            val (items, delete) = item

            bottomSheetDialog = activity?.loadHomepageList(items, expandCallback = {
                homeViewModel.expandAndReturn(it)
            }, dismissCallback = {
                homeViewModel.popup(null)
                bottomSheetDialog = null
            }, deleteCallback = delete)
        }

        homeViewModel.reloadStored()
        homeViewModel.loadAndCancel(DataStoreHelper.currentHomePage, false)
    }

    private fun handleEvent(event: HomeUiEvent) {
        val anchorView = view ?: return
        when (event) {
            HomeUiEvent.SwitchProvider -> {
                context?.selectHomepage(currentApiName) { api ->
                    homeViewModel.loadAndCancel(api, forceReload = true, fromUI = true)
                }
            }

            HomeUiEvent.ReloadProvider -> {
                homeViewModel.loadAndCancel(
                    homeViewModel.apiName.value ?: noneApi.name,
                    forceReload = true,
                    fromUI = true
                )
                showToast(R.string.action_reload, Toast.LENGTH_SHORT)
            }

            HomeUiEvent.OpenSearch -> {
                homeViewModel.queryTextSubmit("")
            }

            HomeUiEvent.OpenRandom -> {
                val pageData = (homeViewModel.page.value as? Resource.Success)?.value ?: return
                val distinct = pageData.values
                    .flatMap { it.list.list }
                    .distinctBy { it.url }
                distinct.randomOrNull()?.let { activity.loadSearchResult(it) }
            }

            HomeUiEvent.OpenProviderSettings -> {
                val apiName = homeViewModel.apiName.value
                val plugin = APIHolder.getApiFromNameNull(apiName)
                    ?.sourcePlugin?.let { PluginManager.plugins[it] } as? Plugin
                val openSettings = plugin?.openSettings ?: return
                try {
                    val activityContext = anchorView.context.getActivity() ?: anchorView.context
                    openSettings.invoke(activityContext)
                } catch (e: Throwable) {
                    logError(e)
                }
            }

            HomeUiEvent.OpenAccountSelect -> {
                activity?.showAccountSelectLinear()
            }

            is HomeUiEvent.PlayHero -> {
                homeViewModel.click(
                    LoadClickCallback(START_ACTION_RESUME_LATEST, anchorView, 0, event.item)
                )
            }

            is HomeUiEvent.BookmarkHero -> {
                val act = activity ?: return
                val id = event.item.getId()
                act.showBottomDialog(
                    WatchType.entries.map { act.getString(it.stringRes) }.toList(),
                    DataStoreHelper.getResultWatchState(id).ordinal,
                    act.getString(R.string.action_add_to_bookmarks),
                    showApply = false,
                    {}
                ) { selectedIndex ->
                    val newValue = WatchType.entries[selectedIndex]
                    ResultViewModel2().updateWatchStatus(newValue, act, event.item) { changed ->
                        if (changed) {
                            homeViewModel.reloadStored()
                        }
                    }
                }
            }

            is HomeUiEvent.InfoHero -> {
                homeViewModel.click(
                    LoadClickCallback(0, anchorView, 0, event.item)
                )
            }

            is HomeUiEvent.ClickMedia -> {
                homeViewModel.click(
                    SearchClickCallback(SEARCH_ACTION_LOAD, anchorView, -1, event.item)
                )
            }

            is HomeUiEvent.LongClickMedia -> {
                val card = event.item
                if (card is DataStoreHelper.ResumeWatchingResult) {
                    activity?.showOptionSelectStringRes(
                        anchorView,
                        card.posterUrl,
                        listOf(
                            R.string.action_open_watching,
                            R.string.action_remove_watching
                        ),
                        listOf(
                            R.string.action_open_play,
                            R.string.action_open_watching,
                            R.string.action_remove_watching
                        )
                    ) { (isTv, actionId) ->
                        when (actionId + if (isTv) 0 else 1) {
                            0 -> homeViewModel.click(
                                SearchClickCallback(START_ACTION_RESUME_LATEST, anchorView, -1, card)
                            )
                            1 -> homeViewModel.click(
                                SearchClickCallback(SEARCH_ACTION_LOAD, anchorView, -1, card)
                            )
                            2 -> {
                                DataStoreHelper.removeLastWatched(card.parentId)
                                homeViewModel.reloadStored()
                            }
                        }
                    }
                } else {
                    (activity as? MainActivity)?.loadPopup(card, load = false)
                }
            }

            is HomeUiEvent.RemoveResumeWatching -> {
                val card = event.item
                if (card is DataStoreHelper.ResumeWatchingResult) {
                    DataStoreHelper.removeLastWatched(card.parentId)
                    homeViewModel.reloadStored()
                }
            }

            is HomeUiEvent.ToggleWatchType -> {
                val current = uiState.value.selectedWatchTypes.toMutableSet()
                if (!current.add(event.watchType)) {
                    current.remove(event.watchType)
                }
                homeViewModel.loadStoredData(current)
            }

            is HomeUiEvent.ExpandSection -> {
                homeViewModel.popup(event.section)
            }

            HomeUiEvent.Retry -> {
                homeViewModel.loadAndCancel(
                    homeViewModel.apiName.value ?: noneApi.name,
                    forceReload = true,
                    fromUI = true
                )
            }

            HomeUiEvent.OpenInBrowser -> {
                val currentApi = currentApiName?.let { getApiFromNameNull(it) }
                    ?: homeViewModel.apiName.value?.let { getApiFromNameNull(it) }
                val mainUrl = currentApi?.mainUrl
                if (!mainUrl.isNullOrBlank()) {
                    context?.openBrowser(mainUrl)
                }
            }

            HomeUiEvent.GoToDownloads -> {
                activity.navigate(R.id.navigation_downloads)
            }
        }
    }
}
