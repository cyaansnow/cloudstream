package com.lagradost.cloudstream3.ui.download

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.ui.download.DownloadButtonSetup.handleDownloadClick
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLandscape
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.utils.BackPressedCallbackHelper.attachBackPressedCallback
import com.lagradost.cloudstream3.utils.BackPressedCallbackHelper.detachBackPressedCallback
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class DownloadChildFragment : Fragment() {
    private val downloadViewModel: DownloadViewModel by activityViewModels()
    private val uiState = MutableStateFlow(DownloadChildUiState())

    companion object {
        fun newInstance(headerName: String, folder: String): Bundle {
            return Bundle().apply {
                putString("folder", folder)
                putString("name", headerName)
            }
        }
    }

    override fun onDestroyView() {
        activity?.detachBackPressedCallback("Downloads")
        downloadViewModel.clearChildren()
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
                    DownloadChildScreen(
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

        val folder = arguments?.getString("folder")
        val name = arguments?.getString("name")
        if (folder == null) {
            activity?.popCurrentPage()
            return
        }

        uiState.update { it.copy(title = name.orEmpty()) }
        context?.let { downloadViewModel.updateChildList(it, folder) }

        downloadViewModel.childCards.observe(viewLifecycleOwner) { cards ->
            when (cards) {
                is Resource.Success -> {
                    if (cards.value.isEmpty()) {
                        activity?.popCurrentPage()
                    }
                    uiState.update { it.copy(isLoading = false, items = cards.value) }
                }

                is Resource.Loading -> {
                    uiState.update { it.copy(isLoading = true) }
                }

                else -> {
                    uiState.update { it.copy(isLoading = false, items = emptyList()) }
                }
            }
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
                    isAllSelected = downloadViewModel.isAllChildrenSelected(),
                )
            }
        }
    }

    private fun handleEvent(event: DownloadChildUiEvent) {
        when (event) {
            is DownloadChildUiEvent.Back -> activity?.popCurrentPage()

            is DownloadChildUiEvent.PlayEpisode -> {
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_PLAY_FILE, event.child.data))
            }

            is DownloadChildUiEvent.PauseDownload -> {
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_PAUSE_DOWNLOAD, event.child.data))
            }

            is DownloadChildUiEvent.ResumeDownload -> {
                handleDownloadClick(DownloadClickEvent(DOWNLOAD_ACTION_RESUME_DOWNLOAD, event.child.data))
            }

            is DownloadChildUiEvent.DeleteSingle -> {
                val ctx = context ?: return
                downloadViewModel.handleSingleDelete(ctx, event.child.data.id)
            }

            is DownloadChildUiEvent.ToggleSelection -> {
                if (event.selected) {
                    downloadViewModel.addSelected(event.itemId)
                } else {
                    downloadViewModel.removeSelected(event.itemId)
                }
            }

            is DownloadChildUiEvent.ToggleSelectAll -> {
                if (downloadViewModel.isAllChildrenSelected()) {
                    downloadViewModel.clearSelectedItems()
                } else {
                    downloadViewModel.selectAllChildren()
                }
            }

            is DownloadChildUiEvent.CancelSelection -> {
                downloadViewModel.cancelSelection()
            }

            is DownloadChildUiEvent.DeleteSelected -> {
                val ctx = context ?: return
                downloadViewModel.handleMultiDelete(ctx)
            }
        }
    }
}
