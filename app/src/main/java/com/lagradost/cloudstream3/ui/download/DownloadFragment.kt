package com.lagradost.cloudstream3.ui.download

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.isEpisodeBased
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.safe
import com.lagradost.cloudstream3.ui.download.DownloadButtonSetup.handleDownloadClick
import com.lagradost.cloudstream3.ui.download.queue.DownloadQueueViewModel
import com.lagradost.cloudstream3.ui.player.BasicLink
import com.lagradost.cloudstream3.ui.player.GeneratorPlayer
import com.lagradost.cloudstream3.ui.player.LinkGenerator
import com.lagradost.cloudstream3.ui.player.OfflinePlaybackHelper.playUri
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.ui.settings.SettingsFragmentScreen.launchSafe
import com.lagradost.cloudstream3.utils.AppContextUtils.loadResult
import com.lagradost.cloudstream3.utils.BackPressedCallbackHelper.attachBackPressedCallback
import com.lagradost.cloudstream3.utils.BackPressedCallbackHelper.detachBackPressedCallback
import com.lagradost.cloudstream3.utils.DOWNLOAD_EPISODE_CACHE
import com.lagradost.cloudstream3.utils.DataStore.getFolderName
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.hideKeyboard
import com.lagradost.cloudstream3.utils.UIHelper.navigate
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

const val DOWNLOAD_NAVIGATE_TO = "downloadpage"

class DownloadFragment : Fragment() {
    private val downloadViewModel: DownloadViewModel by activityViewModels()
    private val downloadQueueViewModel: DownloadQueueViewModel by activityViewModels()
    private val uiState = MutableStateFlow(DownloadUiState())

    override fun onDestroyView() {
        activity?.detachBackPressedCallback("Downloads")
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
                    DownloadScreen(
                        state = state,
                        onEvent = ::handleEvent,
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hideKeyboard()
        fixSystemBarsPadding(
            view,
            padTop = false,
            padBottom = isLandscape(),
            padLeft = isLayout(TV or EMULATOR),
        )

        downloadViewModel.headerCards.observe(viewLifecycleOwner) { cards ->
            val headerState = when (cards) {
                is Resource.Loading -> DownloadHeaderListState.Loading
                is Resource.Failure -> DownloadHeaderListState.Failure(cards.errorString)
                is Resource.Success -> DownloadHeaderListState.Success(cards.value)
            }
            uiState.update { it.copy(headerState = headerState) }
        }

        downloadViewModel.availableBytes.observe(viewLifecycleOwner) { bytes ->
            uiState.update { it.copy(availableBytes = bytes ?: 0L) }
        }

        downloadViewModel.usedBytes.observe(viewLifecycleOwner) { bytes ->
            uiState.update { it.copy(usedBytes = bytes ?: 0L) }
        }

        downloadViewModel.downloadBytes.observe(viewLifecycleOwner) { bytes ->
            uiState.update { it.copy(downloadBytes = bytes ?: 0L) }
        }

        downloadQueueViewModel.childCards.observe(viewLifecycleOwner) { cards ->
            val active = cards?.currentDownloads?.size ?: 0
            val total = active + (cards?.queue?.size ?: 0)
            uiState.update { it.copy(queueActiveCount = active, queueTotalCount = total) }
        }

        downloadViewModel.selectedBytes.observe(viewLifecycleOwner) { bytes ->
            uiState.update { it.copy(selectedBytes = bytes ?: 0L) }
        }

        downloadViewModel.selectedItemIds.observe(viewLifecycleOwner) { selection ->
            if (selection == null) {
                activity?.detachBackPressedCallback("Downloads")
            } else {
                activity?.attachBackPressedCallback("Downloads") {
                    downloadViewModel.cancelSelection()
                }
            }
            uiState.update {
                it.copy(
                    selectedIds = selection,
                    isAllSelected = downloadViewModel.isAllHeadersSelected(),
                )
            }
        }

        context?.let { downloadViewModel.updateHeaderList(it) }
    }

    private fun handleEvent(event: DownloadUiEvent) {
        when (event) {
            is DownloadUiEvent.OpenLocalVideo -> openLocalVideo()

            is DownloadUiEvent.OpenStreamSheet -> {
                val clip = (activity?.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                    ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                uiState.update { it.copy(showStreamSheet = true, initialStreamUrl = clip) }
            }

            is DownloadUiEvent.DismissStreamSheet -> {
                uiState.update { it.copy(showStreamSheet = false) }
            }

            is DownloadUiEvent.PlayStreamUrl -> {
                if (event.url.isEmpty()) {
                    showToast(R.string.error_invalid_url, Toast.LENGTH_SHORT)
                } else {
                    uiState.update { it.copy(showStreamSheet = false) }
                    activity?.navigate(
                        R.id.global_to_navigation_player,
                        GeneratorPlayer.newInstance(
                            LinkGenerator(
                                listOf(BasicLink(event.url)),
                                extract = true,
                                refererUrl = event.referer.ifBlank { null },
                                id = event.url.hashCode(),
                            ),
                            0,
                        ),
                    )
                }
            }

            is DownloadUiEvent.OpenQueue -> {
                activity?.navigate(R.id.action_navigation_global_to_navigation_download_queue)
            }

            is DownloadUiEvent.OpenSeries -> {
                if (event.header.data.type.isEpisodeBased()) {
                    val folder = getFolderName(DOWNLOAD_EPISODE_CACHE, event.header.data.id.toString())
                    activity?.navigate(
                        R.id.action_navigation_downloads_to_navigation_download_child,
                        DownloadChildFragment.newInstance(event.header.data.name, folder),
                    )
                }
            }

            is DownloadUiEvent.OpenResult -> {
                val data = event.header.data
                activity?.loadResult(data.url, data.apiName, data.name)
            }

            is DownloadUiEvent.PlayEpisode -> {
                val child = event.header.child ?: return
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_PLAY_FILE, child))
            }

            is DownloadUiEvent.PauseDownload -> {
                val child = event.header.child ?: return
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_PAUSE_DOWNLOAD, child))
            }

            is DownloadUiEvent.ResumeDownload -> {
                val child = event.header.child ?: return
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_RESUME_DOWNLOAD, child))
            }

            is DownloadUiEvent.DeleteSingle -> {
                val ctx = context ?: return
                downloadViewModel.handleSingleDelete(ctx, event.header.data.id)
            }

            is DownloadUiEvent.ToggleSelection -> {
                if (event.selected) {
                    downloadViewModel.addSelected(event.itemId)
                } else {
                    downloadViewModel.removeSelected(event.itemId)
                }
            }

            is DownloadUiEvent.ToggleSelectAll -> {
                if (downloadViewModel.isAllHeadersSelected()) {
                    downloadViewModel.clearSelectedItems()
                } else {
                    downloadViewModel.selectAllHeaders()
                }
            }

            is DownloadUiEvent.CancelSelection -> {
                downloadViewModel.cancelSelection()
            }

            is DownloadUiEvent.DeleteSelected -> {
                val ctx = context ?: return
                downloadViewModel.handleMultiDelete(ctx)
            }
        }
    }

    private fun openLocalVideo() {
        val intent = Intent()
            .setAction(Intent.ACTION_GET_CONTENT)
            .setType("video/*")
            .addCategory(Intent.CATEGORY_OPENABLE)
            .addFlags(FLAG_GRANT_READ_URI_PERMISSION)
        safe {
            videoResultLauncher.launchSafe(
                Intent.createChooser(
                    intent,
                    getString(R.string.open_local_video),
                ),
            )
        }
    }

    private val videoResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val selectedVideoUri = result.data?.data ?: return@registerForActivityResult
        playUri(activity ?: return@registerForActivityResult, selectedVideoUri)
    }
}
