package com.lagradost.cloudstream3.ui.download.queue

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getKey
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_PAUSE_DOWNLOAD
import com.lagradost.cloudstream3.ui.download.DOWNLOAD_ACTION_RESUME_DOWNLOAD
import com.lagradost.cloudstream3.ui.download.DownloadButtonSetup.handleDownloadClick
import com.lagradost.cloudstream3.ui.download.DownloadClickEvent
import com.lagradost.cloudstream3.ui.download.DownloadQueueItemUi
import com.lagradost.cloudstream3.ui.download.DownloadQueueScreen
import com.lagradost.cloudstream3.ui.download.DownloadQueueUiEvent
import com.lagradost.cloudstream3.ui.download.DownloadQueueUiState
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.AppContextUtils.getNameFull
import com.lagradost.cloudstream3.utils.DOWNLOAD_EPISODE_CACHE
import com.lagradost.cloudstream3.utils.DataStore.getFolderName
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream3.utils.downloader.DownloadObjects
import com.lagradost.cloudstream3.utils.downloader.DownloadQueueManager
import com.lagradost.cloudstream3.utils.downloader.VideoDownloadManager
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class DownloadQueueFragment : Fragment() {
    private val queueViewModel: DownloadQueueViewModel by activityViewModels()
    private val uiState = MutableStateFlow(DownloadQueueUiState())
    private var latestQueue: DownloadAdapterQueue? = null
    private val progressMap = mutableMapOf<Int, Pair<Long, Long>>()

    private fun onProgressUpdate(event: Triple<Int, Long, Long>) {
        progressMap[event.first] = event.second to event.third
        val cards = latestQueue ?: return
        val ctx = context
        uiState.update {
            it.copy(
                currentDownloads = cards.currentDownloads.map { w -> w.toUiItem(ctx, isActive = true) },
                queuedItems = cards.queue.map { w -> w.toUiItem(ctx, isActive = false) },
            )
        }
    }

    override fun onDestroyView() {
        VideoDownloadManager.downloadProgressEvent -= ::onProgressUpdate
        super.onDestroyView()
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
                    DownloadQueueScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixSystemBarsPadding(
            view,
            padTop = false,
            padBottom = isLandscape(),
            padLeft = isLayout(TV or EMULATOR),
        )

        VideoDownloadManager.downloadProgressEvent += ::onProgressUpdate

        queueViewModel.childCards.observe(viewLifecycleOwner) { cards ->
            latestQueue = cards
            val ctx = context
            val active = cards?.currentDownloads.orEmpty().map { it.toUiItem(ctx, isActive = true) }
            val queued = cards?.queue.orEmpty().map { it.toUiItem(ctx, isActive = false) }
            uiState.update {
                it.copy(
                    currentDownloads = active,
                    queuedItems = queued,
                )
            }
        }
    }

    private fun DownloadObjects.DownloadQueueWrapper.toUiItem(
        ctx: android.content.Context?,
        isActive: Boolean,
    ): DownloadQueueItemUi {
        val name = downloadItem?.episode?.name ?: resumePackage?.item?.ep?.name ?: ""
        val episode = downloadItem?.episode?.episode ?: resumePackage?.item?.ep?.episode
        val season = downloadItem?.episode?.season ?: resumePackage?.item?.ep?.season
        val title = ctx?.getNameFull(name, episode, season) ?: name
        val subtitle = if (id != parentId) {
            downloadItem?.resultName ?: resumePackage?.item?.ep?.mainName
        } else {
            null
        }
        val status = VideoDownloadManager.downloadStatus[id]
        val downloadedBytes = progressMap[id]?.first ?: 0L
        val totalBytes = progressMap[id]?.second ?: 0L
        val progress = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        return DownloadQueueItemUi(
            id = id,
            title = title,
            subtitle = subtitle,
            progress = progress,
            isActive = isActive,
            isPaused = status == VideoDownloadManager.DownloadType.IsPaused,
            currentBytes = downloadedBytes,
            totalBytes = totalBytes,
        )
    }

    private fun handleEvent(event: DownloadQueueUiEvent) {
        when (event) {
            is DownloadQueueUiEvent.Back -> activity?.popCurrentPage()

            is DownloadQueueUiEvent.ClearAll -> {
                val ctx = context ?: return
                com.lagradost.cloudstream3.utils.ComposeUtilityDialogs.showConfirmGlassDialog(
                    context = ctx,
                    title = ctx.getString(R.string.cancel_all),
                    message = ctx.getString(R.string.cancel_queue_message),
                    positiveText = ctx.getString(R.string.yes),
                    negativeText = ctx.getString(R.string.no),
                    onPositive = { DownloadQueueManager.removeAllFromQueue() },
                )
            }

            is DownloadQueueUiEvent.PauseItem -> {
                val wrapper = findWrapper(event.id) ?: return
                val cached = getEpisodeCached(wrapper) ?: return
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_PAUSE_DOWNLOAD, cached))
            }

            is DownloadQueueUiEvent.ResumeItem -> {
                val wrapper = findWrapper(event.id) ?: return
                val cached = getEpisodeCached(wrapper) ?: return
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_RESUME_DOWNLOAD, cached))
            }

            is DownloadQueueUiEvent.CancelItem -> {
                DownloadQueueManager.cancelDownload(event.id)
            }
        }
    }

    private fun findWrapper(id: Int): DownloadObjects.DownloadQueueWrapper? {
        val queue = latestQueue ?: return null
        return queue.currentDownloads.firstOrNull { it.id == id }
            ?: queue.queue.firstOrNull { it.id == id }
    }

    private fun getEpisodeCached(wrapper: DownloadObjects.DownloadQueueWrapper): DownloadObjects.DownloadEpisodeCached? {
        return getKey(
            DOWNLOAD_EPISODE_CACHE,
            getFolderName(wrapper.parentId.toString(), wrapper.id.toString()),
        )
    }
}
