package com.lagradost.cloudstream3.ui.result

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainActivity.Companion.afterPluginsLoadedEvent
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.launchSafe
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.APP_STRING_SHARE
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_DELETE_FILE
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_PAUSE_DOWNLOAD
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_PLAY_FILE
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_RESUME_DOWNLOAD
import com.lagradost.cloudstream3.ui.download.DownloadButtonSetup
import com.lagradost.cloudstream3.ui.download.DownloadClickEvent
import com.lagradost.cloudstream3.ui.player.ExtractorLinkGenerator
import com.lagradost.cloudstream3.ui.player.GeneratorPlayer
import com.lagradost.cloudstream3.ui.quicksearch.QuickSearchFragment
import com.lagradost.cloudstream3.ui.result.ResultFragment.getStoredData
import com.lagradost.cloudstream3.ui.result.ResultFragment.updateUIEvent
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.ui.settings.SettingsGeneral.Companion.pickDownloadPath
import com.lagradost.cloudstream3.ui.settings.utils.getChooseFolderLauncher
import com.lagradost.cloudstream3.utils.AppContextUtils.loadCache
import com.lagradost.cloudstream3.utils.AppContextUtils.loadSearchResult
import com.lagradost.cloudstream3.utils.AppContextUtils.openBrowser
import com.lagradost.cloudstream3.utils.AppContextUtils.updateHasTrailers
import com.lagradost.cloudstream3.utils.BatteryOptimizationChecker.openBatteryOptimizationSettings
import com.lagradost.cloudstream3.utils.Coroutines.main
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showBottomDialog
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showBottomDialogInstant
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showDialog
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.hideKeyboard
import com.lagradost.cloudstream3.utils.UIHelper.navigate
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream3.utils.UIHelper.setNavigationBarColorCompat
import com.lagradost.cloudstream3.utils.downloader.DownloadFileManagement.getBasePath
import com.lagradost.cloudstream3.utils.downloader.DownloadObjects
import com.lagradost.cloudstream3.utils.downloader.VideoDownloadManager
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.net.URLEncoder
import java.util.concurrent.ConcurrentLinkedDeque
import kotlin.io.encoding.Base64

open class ResultFragmentPhone : Fragment() {
    /** Queue of pending actions that is deferred to after a custom path is set */
    private val pendingPathActions = ConcurrentLinkedDeque<Pair<Int, ResultEpisode>>()

    protected lateinit var viewModel: ResultViewModel2
    protected lateinit var syncModel: SyncViewModel

    private val uiState = MutableStateFlow(ResultUiState())
    private var loadingDialog: Dialog? = null
    private val loadingSkipText = MutableStateFlow<String?>(null)
    private var popupDialog: Dialog? = null

    private var dubSubValues: List<DubStatus> = emptyList()
    private var seasonValues: List<Int> = emptyList()
    private var rangeValues: List<EpisodeRange> = emptyList()
    private var sortValues: List<EpisodeSortType> = emptyList()
    private var currentUrl: String? = null

    private fun requirePathForActions(list: Collection<Pair<Int, ResultEpisode>>) {
        pendingPathActions.addAll(list)
        val (_, path) = context?.getBasePath() ?: return
        if (path == null) {
            try {
                showToast(R.string.download_path_pref)
                pathPicker.launch(Uri.EMPTY)
            } catch (t: Throwable) {
                logError(t)
                processPendingActions()
            }
        } else {
            processPendingActions()
        }
    }

    private fun processPendingActions() = viewModel.viewModelScope.launchSafe {
        while (!pendingPathActions.isEmpty()) {
            try {
                val (action, data) = pendingPathActions.pop()
                viewModel.handleAction(EpisodeClickEvent(action, data))
            } catch (_: NoSuchElementException) {
            }
        }
    }

    private val pathPicker = getChooseFolderLauncher { uri, path ->
        if (uri == null) {
            if (!pendingPathActions.isEmpty()) {
                showToast(R.string.download_canceled)
                pendingPathActions.clear()
            }
        } else {
            pickDownloadPath(uri, path)
            processPendingActions()
        }
    }

    private fun reloadViewModel(forceReload: Boolean) {
        if (!viewModel.hasLoaded() || forceReload) {
            val storedData = getStoredData() ?: return
            viewModel.load(
                activity,
                storedData.url,
                storedData.apiName,
                storedData.showFillers,
                storedData.dubStatus,
                storedData.start
            )
        }
    }

    private fun updateUI(id: Int?) {
        syncModel.updateUserData()
        viewModel.reloadEpisodes()
    }

    private fun toDownloadStatus(type: VideoDownloadManager.DownloadType?): EpisodeDownloadStatus {
        return when (type) {
            VideoDownloadManager.DownloadType.IsDownloading -> EpisodeDownloadStatus.Downloading
            VideoDownloadManager.DownloadType.IsPaused -> EpisodeDownloadStatus.Paused
            VideoDownloadManager.DownloadType.IsDone -> EpisodeDownloadStatus.Downloaded
            else -> EpisodeDownloadStatus.None
        }
    }

    private fun refreshDownloadMap() {
        val episodes = (uiState.value.episodesState as? ResultEpisodesState.Success)?.episodes.orEmpty()
        val movieEp = uiState.value.movieEpisode
        val map = buildMap {
            episodes.forEach { ep ->
                val status = VideoDownloadManager.downloadStatus[ep.id]
                if (status != null) {
                    val existing = uiState.value.episodeDownloads[ep.id]
                    put(ep.id, EpisodeDownloadInfo(toDownloadStatus(status), existing?.progress ?: 0f))
                }
            }
        }
        val movieInfo = movieEp?.let { ep ->
            val status = VideoDownloadManager.downloadStatus[ep.id]
            if (status != null) {
                EpisodeDownloadInfo(toDownloadStatus(status), uiState.value.movieDownloadInfo?.progress ?: 0f)
            } else null
        }
        uiState.update { it.copy(episodeDownloads = map, movieDownloadInfo = movieInfo) }
    }

    private fun onDownloadStatusEvent(data: Pair<Int, VideoDownloadManager.DownloadType>) {
        val (id, status) = data
        main {
            val mapped = toDownloadStatus(status)
            uiState.update { state ->
                val updatedMap = state.episodeDownloads.toMutableMap()
                val prev = updatedMap[id]
                updatedMap[id] = EpisodeDownloadInfo(mapped, if (mapped == EpisodeDownloadStatus.Downloaded) 1f else (prev?.progress ?: 0f))
                val updatedMovie = if (state.movieEpisode?.id == id) {
                    EpisodeDownloadInfo(mapped, if (mapped == EpisodeDownloadStatus.Downloaded) 1f else (state.movieDownloadInfo?.progress ?: 0f))
                } else state.movieDownloadInfo
                state.copy(episodeDownloads = updatedMap, movieDownloadInfo = updatedMovie)
            }
        }
    }

    private fun onDownloadProgressEvent(data: Triple<Int, Long, Long>) {
        val (id, bytes, total) = data
        if (total <= 0L) return
        val progress = (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        main {
            uiState.update { state ->
                val updatedMap = state.episodeDownloads.toMutableMap()
                val prev = updatedMap[id]
                if (prev != null || state.episodesState is ResultEpisodesState.Success) {
                    updatedMap[id] = EpisodeDownloadInfo(prev?.status ?: EpisodeDownloadStatus.Downloading, progress)
                }
                val updatedMovie = if (state.movieEpisode?.id == id) {
                    EpisodeDownloadInfo(state.movieDownloadInfo?.status ?: EpisodeDownloadStatus.Downloading, progress)
                } else state.movieDownloadInfo
                state.copy(episodeDownloads = updatedMap, movieDownloadInfo = updatedMovie)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(inflater.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by uiState.collectAsState()
                CloudStreamThemeAppSettings {
                    ResultScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        view?.let { fixLayout(it) }
    }

    private fun fixLayout(view: View) {
        fixSystemBarsPadding(
            view,
            padTop = false,
            padLeft = isLayout(TV or EMULATOR),
            padBottom = isLandscape(),
        )
    }

    override fun onResume() {
        super.onResume()
        afterPluginsLoadedEvent += ::reloadViewModel
        activity?.setNavigationBarColorCompat(R.attr.primaryBlackBackground)
    }

    override fun onStop() {
        afterPluginsLoadedEvent -= ::reloadViewModel
        super.onStop()
    }

    override fun onDestroyView() {
        updateUIEvent -= ::updateUI
        VideoDownloadManager.downloadStatusEvent -= ::onDownloadStatusEvent
        VideoDownloadManager.downloadProgressEvent -= ::onDownloadProgressEvent
        loadingDialog?.dismissSafe(activity)
        loadingDialog = null
        popupDialog?.dismissSafe(activity)
        popupDialog = null
        super.onDestroyView()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixLayout(view)

        viewModel = ViewModelProvider(this)[ResultViewModel2::class.java]
        syncModel = ViewModelProvider(this)[SyncViewModel::class.java]
        if (isLayout(TV or EMULATOR)) {
            viewModel.EPISODE_RANGE_SIZE = 50
        }

        updateUIEvent += ::updateUI
        VideoDownloadManager.downloadStatusEvent += ::onDownloadStatusEvent
        VideoDownloadManager.downloadProgressEvent += ::onDownloadProgressEvent

        val storedData = getStoredData() ?: return
        currentUrl = storedData.url
        activity?.window?.decorView?.clearFocus()
        activity?.loadCache()
        context?.updateHasTrailers()
        hideKeyboard(view)

        if (storedData.restart || !viewModel.hasLoaded()) {
            viewModel.load(
                activity,
                storedData.url,
                storedData.apiName,
                storedData.showFillers,
                storedData.dubStatus,
                storedData.start
            )
        }
        syncModel.addFromUrl(storedData.url)

        viewModel.page.observe(viewLifecycleOwner) { data ->
            if (data == null) return@observe
            when (data) {
                is Resource.Loading -> {
                    uiState.update { it.copy(pageState = ResultPageState.Loading) }
                }

                is Resource.Success -> {
                    val d = data.value
                    currentUrl = d.url
                    if (syncModel.addSyncs(d.syncData)) {
                        syncModel.updateMetaAndUser()
                        syncModel.updateSynced()
                    } else {
                        syncModel.addFromUrl(d.url)
                    }
                    uiState.update { it.copy(pageState = ResultPageState.Success(d)) }
                }

                is Resource.Failure -> {
                    val errorText = storedData.url.plus("\n") + data.errorString
                    uiState.update {
                        it.copy(
                            pageState = ResultPageState.Failure(
                                errorText = errorText,
                                canOpenInBrowser = storedData.url.startsWith("http"),
                            )
                        )
                    }
                }
            }
        }

        viewModel.movie.observe(viewLifecycleOwner) { data ->
            val ctx = context
            if (data is Resource.Success) {
                val (text, ep) = data.value
                val label = ctx?.let { text.asStringNull(it) }
                uiState.update { it.copy(movieEpisode = ep, moviePlayLabel = label) }
                refreshDownloadMap()
            } else {
                uiState.update { it.copy(movieEpisode = null, moviePlayLabel = null) }
            }
        }

        viewModel.episodes.observe(viewLifecycleOwner) { data ->
            val episodesState = when (data) {
                null, is Resource.Loading -> ResultEpisodesState.Loading
                is Resource.Success -> {
                    if (data.value.isEmpty()) ResultEpisodesState.Empty
                    else ResultEpisodesState.Success(data.value)
                }
                is Resource.Failure -> ResultEpisodesState.Failure(data.errorString)
            }
            uiState.update { it.copy(episodesState = episodesState) }
            refreshDownloadMap()
        }

        viewModel.episodesCountText.observe(viewLifecycleOwner) { count ->
            val ctx = context
            uiState.update { it.copy(episodesCountText = count?.let { t -> ctx?.let { t.asStringNull(it) } }) }
        }

        viewModel.resumeWatching.observe(viewLifecycleOwner) { resume ->
            uiState.update { it.copy(resumeWatching = resume) }
        }

        viewModel.watchStatus.observe(viewLifecycleOwner) { watchType ->
            uiState.update { it.copy(watchStatus = watchType) }
        }

        viewModel.subscribeStatus.observe(viewLifecycleOwner) { isSub ->
            uiState.update { it.copy(isSubscribed = isSub) }
        }

        viewModel.favoriteStatus.observe(viewLifecycleOwner) { isFav ->
            uiState.update { it.copy(isFavorite = isFav) }
        }

        viewModel.trailers.observe(viewLifecycleOwner) { trailers ->
            context?.updateHasTrailers()
            val enabled = LoadResponse.isTrailersEnabled
            val hasLinks = enabled && trailers.any { it.mirros.isNotEmpty() }
            uiState.update { it.copy(hasTrailers = hasLinks, trailers = trailers) }
        }

        viewModel.dubSubSelections.observe(viewLifecycleOwner) { list ->
            val ctx = context ?: return@observe
            val options = mutableListOf<ResultSelectionOption>()
            val values = mutableListOf<DubStatus>()
            list.forEach { (text, dub) ->
                val label = text?.asStringNull(ctx)
                if (label != null) {
                    options.add(ResultSelectionOption(label, options.size))
                    values.add(dub)
                }
            }
            dubSubValues = values
            uiState.update { it.copy(dubSubOptions = options) }
        }

        viewModel.selectedDubStatusIndex.observe(viewLifecycleOwner) { idx ->
            uiState.update { it.copy(selectedDubSubIndex = idx) }
        }

        viewModel.seasonSelections.observe(viewLifecycleOwner) { list ->
            val ctx = context ?: return@observe
            val options = mutableListOf<ResultSelectionOption>()
            val values = mutableListOf<Int>()
            list.forEach { (text, season) ->
                val label = text?.asStringNull(ctx)
                if (label != null) {
                    options.add(ResultSelectionOption(label, options.size))
                    values.add(season)
                }
            }
            seasonValues = values
            uiState.update { it.copy(seasonOptions = options) }
        }

        viewModel.selectedSeasonIndex.observe(viewLifecycleOwner) { idx ->
            uiState.update { it.copy(selectedSeasonIndex = idx) }
        }

        viewModel.rangeSelections.observe(viewLifecycleOwner) { list ->
            val ctx = context ?: return@observe
            val options = mutableListOf<ResultSelectionOption>()
            val values = mutableListOf<EpisodeRange>()
            list.forEach { (text, range) ->
                val label = text?.asStringNull(ctx)
                if (label != null) {
                    options.add(ResultSelectionOption(label, options.size))
                    values.add(range)
                }
            }
            rangeValues = values
            uiState.update { it.copy(rangeOptions = options) }
        }

        viewModel.selectedRangeIndex.observe(viewLifecycleOwner) { idx ->
            uiState.update { it.copy(selectedRangeIndex = idx) }
        }

        viewModel.sortSelections.observe(viewLifecycleOwner) { list ->
            val ctx = context ?: return@observe
            val options = mutableListOf<ResultSelectionOption>()
            val values = mutableListOf<EpisodeSortType>()
            list.forEach { (text, sortType) ->
                val label = text.asStringNull(ctx)
                if (label != null) {
                    options.add(ResultSelectionOption(label, options.size))
                    values.add(sortType)
                }
            }
            sortValues = values
            uiState.update { it.copy(sortOptions = options) }
        }

        viewModel.selectedSortingIndex.observe(viewLifecycleOwner) { idx ->
            uiState.update { it.copy(selectedSortIndex = idx) }
        }

        viewModel.recommendations.observe(viewLifecycleOwner) { recs ->
            uiState.update { it.copy(recommendations = recs) }
        }

        syncModel.synced.observe(viewLifecycleOwner) { list ->
            val active = list.filter { it.hasAccount }
            uiState.update {
                it.copy(
                    hasSyncAccounts = active.isNotEmpty(),
                    isSynced = active.any { s -> s.isSynced },
                )
            }
        }

        syncModel.metadata.observe(viewLifecycleOwner) { meta ->
            if (meta is Resource.Success) {
                viewModel.setMeta(meta.value, syncModel.getSyncs())
            }
        }

        viewModel.loadedLinks.observe(viewLifecycleOwner) { load ->
            uiState.update { it.copy(linkLoadingProgress = load) }
            if (load == null) {
                loadingDialog?.dismissSafe(activity)
                loadingDialog = null
                return@observe
            }
            if (loadingDialog?.isShowing != true) {
                loadingDialog?.dismissSafe(activity)
                loadingDialog = null
            }
            loadingSkipText.value = if (load.linksLoaded > 0) {
                context?.let { "${it.getString(R.string.skip_loading)} (${load.linksLoaded})" }
            } else {
                null
            }
            loadingDialog = loadingDialog ?: context?.let { ctx ->
                com.lagradost.cloudstream3.utils.ComposeUtilityDialogs.showLoadingGlassSheet(
                    context = ctx,
                    skipTextFlow = loadingSkipText,
                    onSkip = { viewModel.skipLoading() },
                    onDismiss = {
                        loadingDialog = null
                        viewModel.cancelLinks()
                    },
                )
            }
        }

        viewModel.selectPopup.observe(viewLifecycleOwner) { popup ->
            if (popup == null) {
                popupDialog?.dismissSafe(activity)
                popupDialog = null
                return@observe
            }
            popupDialog?.dismissSafe(activity)

            popupDialog = activity?.let { act ->
                val options = popup.getOptions(act)
                val title = popup.getTitle(act)

                act.showBottomDialogInstant(
                    options, title, {
                        popupDialog = null
                        popup.callback(null)
                    }, {
                        popupDialog = null
                        popup.callback(it)
                    }
                )
            }
        }

        viewModel.episodeSynopsis.observe(viewLifecycleOwner) { description ->
            if (description.isNullOrBlank()) return@observe
            val ctx = context ?: return@observe
            com.lagradost.cloudstream3.utils.ComposeUtilityDialogs.showInfoGlassDialog(
                context = ctx,
                message = description,
                onDismiss = { viewModel.releaseEpisodeSynopsis() },
            )
        }
    }

    private fun handleDownloadForEpisode(ep: ResultEpisode) {
        val ctx = context ?: return
        openBatteryOptimizationSettings(ctx)
        val status = VideoDownloadManager.downloadStatus[ep.id]
        val cached = DownloadObjects.DownloadEpisodeCached(
            name = ep.name,
            poster = ep.poster,
            episode = ep.episode,
            season = ep.season,
            id = ep.id,
            parentId = ep.parentId,
            score = ep.score,
            description = ep.description,
            cacheTime = System.currentTimeMillis(),
        )
        when (status) {
            VideoDownloadManager.DownloadType.IsDownloading -> {
                val options = listOf(
                    ctx.getString(R.string.popup_pause_download),
                    ctx.getString(R.string.popup_delete_file),
                )
                activity?.showBottomDialog(options, -1, ep.name ?: ep.headerName, false, {}) { idx ->
                    val action = if (idx == 0) DOWNLOAD_ACTION_PAUSE_DOWNLOAD else DOWNLOAD_ACTION_DELETE_FILE
                    DownloadButtonSetup.handleDownloadClick(DownloadClickEvent(action, cached))
                }
            }

            VideoDownloadManager.DownloadType.IsPaused -> {
                val options = listOf(
                    ctx.getString(R.string.popup_resume_download),
                    ctx.getString(R.string.popup_delete_file),
                )
                activity?.showBottomDialog(options, -1, ep.name ?: ep.headerName, false, {}) { idx ->
                    val action = if (idx == 0) DOWNLOAD_ACTION_RESUME_DOWNLOAD else DOWNLOAD_ACTION_DELETE_FILE
                    DownloadButtonSetup.handleDownloadClick(DownloadClickEvent(action, cached))
                }
            }

            VideoDownloadManager.DownloadType.IsDone -> {
                val options = listOf(
                    ctx.getString(R.string.popup_play_file),
                    ctx.getString(R.string.popup_delete_file),
                )
                activity?.showBottomDialog(options, -1, ep.name ?: ep.headerName, false, {}) { idx ->
                    val action = if (idx == 0) DOWNLOAD_ACTION_PLAY_FILE else DOWNLOAD_ACTION_DELETE_FILE
                    DownloadButtonSetup.handleDownloadClick(DownloadClickEvent(action, cached))
                }
            }

            else -> {
                requirePathForActions(listOf(ACTION_DOWNLOAD_EPISODE to ep))
            }
        }
    }

    private fun handleEvent(event: ResultUiEvent) {
        val storedData = getStoredData()
        when (event) {
            ResultUiEvent.Back -> {
                activity?.popCurrentPage()
            }

            ResultUiEvent.Retry -> {
                reloadViewModel(true)
            }

            ResultUiEvent.PlayPrimary -> {
                val state = uiState.value
                val resume = state.resumeWatching
                val movieEp = state.movieEpisode
                val firstEp = (state.episodesState as? ResultEpisodesState.Success)?.episodes?.firstOrNull()
                when {
                    movieEp != null -> viewModel.handleAction(EpisodeClickEvent(ACTION_CLICK_DEFAULT, movieEp))
                    resume != null -> viewModel.handleAction(
                        EpisodeClickEvent(storedData?.playerAction ?: ACTION_PLAY_EPISODE_IN_PLAYER, resume.result)
                    )
                    firstEp != null -> viewModel.handleAction(EpisodeClickEvent(ACTION_CLICK_DEFAULT, firstEp))
                }
            }

            ResultUiEvent.DownloadMovie -> {
                val movieEp = uiState.value.movieEpisode ?: return
                handleDownloadForEpisode(movieEp)
            }

            ResultUiEvent.CycleWatchStatus -> {
                val act = activity ?: return
                act.showBottomDialog(
                    WatchType.entries.map { act.getString(it.stringRes) }.toList(),
                    uiState.value.watchStatus.ordinal,
                    act.getString(R.string.action_add_to_bookmarks),
                    showApply = false,
                    {}
                ) { selected ->
                    viewModel.updateWatchStatus(WatchType.entries[selected], act)
                }
            }

            ResultUiEvent.ToggleSubscribe -> {
                val ctx = context ?: return
                viewModel.toggleSubscriptionStatus(ctx) { newStatus ->
                    if (newStatus == null) return@toggleSubscriptionStatus
                    val title = (viewModel.page.value as? Resource.Success)?.value?.title
                    val msg = if (newStatus) R.string.subscription_new else R.string.subscription_deleted
                    showToast(ctx.getString(msg).format(title), Toast.LENGTH_SHORT)
                }
            }

            ResultUiEvent.ToggleFavorite -> {
                val ctx = context ?: return
                viewModel.toggleFavoriteStatus(ctx) { newStatus ->
                    if (newStatus == null) return@toggleFavoriteStatus
                    val title = (viewModel.page.value as? Resource.Success)?.value?.title
                    val msg = if (newStatus) R.string.favorite_added else R.string.favorite_removed
                    showToast(ctx.getString(msg).format(title), Toast.LENGTH_SHORT)
                }
            }

            ResultUiEvent.PlayTrailer -> {
                val extractedTrailerLinks = uiState.value.trailers
                    .flatMap { it.mirros }
                    .map { (link, _) -> link }
                if (extractedTrailerLinks.isEmpty()) return
                activity.navigate(
                    R.id.global_to_navigation_player,
                    GeneratorPlayer.newInstance(
                        ExtractorLinkGenerator(extractedTrailerLinks, emptyList()),
                        0
                    )
                )
            }

            ResultUiEvent.Share -> {
                val d = (uiState.value.pageState as? ResultPageState.Success)?.data ?: return
                try {
                    val i = Intent(Intent.ACTION_SEND)
                    val nameBase64 = Base64.encode(d.apiName.toString().toByteArray(Charsets.UTF_8))
                    val urlBase64 = Base64.encode(d.url.toByteArray(Charsets.UTF_8))
                    val encodedUri = URLEncoder.encode("$APP_STRING_SHARE:$nameBase64?$urlBase64", "UTF-8")
                    val redirectUrl = "https://recloudstream.github.io/csredirect?redirectto=$encodedUri"
                    i.type = "text/plain"
                    i.putExtra(Intent.EXTRA_SUBJECT, d.title)
                    i.putExtra(Intent.EXTRA_TEXT, redirectUrl)
                    startActivity(Intent.createChooser(i, d.title))
                } catch (e: Exception) {
                    logError(e)
                }
            }

            ResultUiEvent.OpenInBrowser -> {
                val url = currentUrl ?: storedData?.url ?: return
                context?.openBrowser(url)
            }

            ResultUiEvent.OpenSync -> {
                val act = activity ?: return
                val syncedList = syncModel.synced.value.orEmpty().filter { it.hasAccount }
                if (syncedList.isEmpty()) return
                val labels = syncedList.map { "${it.name}${if (it.isSynced) " ✓" else ""}" }
                act.showDialog(
                    labels,
                    -1,
                    act.getString(R.string.sync_score),
                    false,
                    {}
                ) { _ ->
                    syncModel.updateMetaAndUser()
                }
            }

            is ResultUiEvent.SelectDubSub -> {
                dubSubValues.getOrNull(event.index)?.let { viewModel.changeDubStatus(it) }
            }

            is ResultUiEvent.SelectSeason -> {
                seasonValues.getOrNull(event.index)?.let { viewModel.changeSeason(it) }
            }

            is ResultUiEvent.SelectRange -> {
                rangeValues.getOrNull(event.index)?.let { viewModel.changeRange(it) }
            }

            is ResultUiEvent.SelectSort -> {
                sortValues.getOrNull(event.index)?.let { viewModel.setSort(it) }
            }

            is ResultUiEvent.ClickEpisode -> {
                viewModel.handleAction(EpisodeClickEvent(ACTION_CLICK_DEFAULT, event.episode))
            }

            is ResultUiEvent.LongClickEpisode -> {
                viewModel.handleAction(EpisodeClickEvent(ACTION_SHOW_OPTIONS, event.episode))
            }

            is ResultUiEvent.DownloadEpisode -> {
                handleDownloadForEpisode(event.episode)
            }

            is ResultUiEvent.ClickRecommendation -> {
                activity.loadSearchResult(event.item)
            }

            is ResultUiEvent.ClickActor -> {
                QuickSearchFragment.pushSearch(activity, event.actor.actor.name)
            }

            is ResultUiEvent.ClickTag -> {
                QuickSearchFragment.pushSearch(activity, event.tag)
            }
        }
    }
}
