package com.lagradost.cloudstream3.ui.player

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Dialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Spanned
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.core.animation.addListener
import androidx.core.app.NotificationCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.text.toSpanned
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Format.NO_VALUE
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerNotificationManager
import androidx.media3.ui.PlayerNotificationManager.EXTRA_INSTANCE_ID
import androidx.media3.ui.PlayerNotificationManager.MediaDescriptionAdapter
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lagradost.cloudstream3.APIHolder.getApiFromNameNull
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.CloudStreamApp.Companion.setKey
import com.lagradost.cloudstream3.CommonActivity.showToast
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.getAniListId
import com.lagradost.cloudstream3.LoadResponse.Companion.getImdbId
import com.lagradost.cloudstream3.LoadResponse.Companion.getMalId
import com.lagradost.cloudstream3.LoadResponse.Companion.getTMDbId
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.amap
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getActivity
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.compose.components.AppButton
import com.lagradost.cloudstream4.compose.components.AppButtonStyle
import com.lagradost.cloudstream4.compose.components.AppIconButton
import com.lagradost.cloudstream4.compose.components.GlassSurface
import com.lagradost.cloudstream4.compose.tvFocus
import com.lagradost.cloudstream4.theme.CloudStreamTheme
import com.lagradost.cloudstream3.databinding.FragmentPlayerBinding
import com.lagradost.cloudstream3.databinding.PlayerSelectSourceAndSubsBinding
import com.lagradost.cloudstream3.databinding.PlayerSelectTracksBinding
import com.lagradost.cloudstream3.isAnimeOp
import com.lagradost.cloudstream3.isEpisodeBased
import com.lagradost.cloudstream3.isLiveStream
import com.lagradost.cloudstream3.isMovieType
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.observe
import com.lagradost.cloudstream3.mvvm.observeNullable
import com.lagradost.cloudstream3.mvvm.safe
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities.SubtitleSearch
import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.subtitleProviders
import com.lagradost.cloudstream3.ui.download.DownloadButtonSetup
import com.lagradost.cloudstream3.ui.player.CS3IPlayer.Companion.preferredAudioTrackLanguage
import com.lagradost.cloudstream3.ui.player.CustomDecoder.Companion.updateForcedEncoding
import com.lagradost.cloudstream3.ui.player.PlayerSubtitleHelper.Companion.toSubtitleMimeType
import com.lagradost.cloudstream3.ui.player.source_priority.LinkSource
import com.lagradost.cloudstream3.ui.player.source_priority.ProfileSettings
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper.getLinkPriority
import com.lagradost.cloudstream3.ui.player.source_priority.QualityProfileDialog
import com.lagradost.cloudstream3.ui.result.ACTION_CLICK_DEFAULT
import com.lagradost.cloudstream3.ui.result.EpisodeAdapter
import com.lagradost.cloudstream3.ui.result.FOCUS_SELF
import com.lagradost.cloudstream3.ui.result.ResultEpisode
import com.lagradost.cloudstream3.ui.result.getDisplayPosition
import com.lagradost.cloudstream3.ui.result.ResultFragment
import com.lagradost.cloudstream3.ui.result.ResultFragment.bindLogo
import com.lagradost.cloudstream3.ui.result.ResultViewModel2
import com.lagradost.cloudstream3.ui.result.SyncViewModel
import com.lagradost.cloudstream3.ui.result.setLinearListLayout
import com.lagradost.cloudstream3.ui.setRecycledViewPool
import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.ui.settings.SettingsFragmentScreen.launchSafe
import com.lagradost.cloudstream3.ui.subtitles.SUBTITLE_AUTO_SELECT_KEY
import com.lagradost.cloudstream3.ui.subtitles.SubtitlesFragment
import com.lagradost.cloudstream3.ui.subtitles.SubtitlesFragment.Companion.getAutoSelectLanguageTagIETF
import com.lagradost.cloudstream3.ui.subtitles.SubtitlesFragmentDialog2
import com.lagradost.cloudstream3.utils.AppContextUtils.getShortSeasonText
import com.lagradost.cloudstream3.utils.AppContextUtils.html
import com.lagradost.cloudstream3.utils.AppContextUtils.sortSubs
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.Coroutines.runOnMainThread
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.DataStoreHelper.getViewPos
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.SingleSelectionHelper.showDialog
import com.lagradost.cloudstream3.utils.SubtitleHelper.fromTagToEnglishLanguageName
import com.lagradost.cloudstream3.utils.SubtitleHelper.fromTagToLanguageName
import com.lagradost.cloudstream3.utils.SubtitleHelper.languages
import com.lagradost.cloudstream3.utils.UIHelper.clipboardHelper
import com.lagradost.cloudstream3.utils.UIHelper.colorFromAttribute
import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream3.utils.UIHelper.hideProgress
import com.lagradost.cloudstream3.utils.UIHelper.hideSystemUI
import com.lagradost.cloudstream3.utils.UIHelper.popCurrentPage
import com.lagradost.cloudstream3.utils.UIHelper.showProgress
import com.lagradost.cloudstream3.utils.UIHelper.toPx
import com.lagradost.cloudstream3.utils.downloader.DownloadUtils.getImageBitmapFromUrl
import com.lagradost.cloudstream3.utils.setText
import kotlinx.coroutines.flow.update
import com.lagradost.cloudstream3.utils.txt
import com.lagradost.cloudstream3.utils.videoskip.VideoSkipStamp
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.safefile.SafeFile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.io.Serializable
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
class GeneratorPlayer : FullScreenPlayer() {
    companion object {
        const val NOTIFICATION_ID = 2326
        const val CHANNEL_ID = 7340
        const val STOP_ACTION = "stopcs3"
        private const val DEFAULT_AUTO_SKIP_COUNTDOWN_SECONDS = 5

        private val generators = ConcurrentHashMap<String, VideoGenerator<*>>()
        fun newInstance(
            generator: VideoGenerator<*>,
            index: Int,
            syncData: HashMap<String, String>? = null
        ): Bundle {
            Log.i(TAG, "newInstance = $syncData")
            val uuid = UUID.randomUUID().toString()
            generators[uuid] = generator
            return Bundle().apply {
                putString("uuid", uuid)
                putInt("index", index)
                if (syncData != null) putSerializable("syncData", syncData)
            }
        }

        val subsProviders = subtitleProviders
        val subsProvidersIsActive
            get() = subsProviders.isNotEmpty()
    }


    private var limitTitle = 0
    private var showTitle = false
    private var showName = false
    private var showResolution = false
    private var showMediaInfo = false

    private lateinit var viewModel: PlayerGeneratorViewModel //by activityViewModels()
    private lateinit var sync: SyncViewModel

    private var currentSelectedLink: Pair<ExtractorLink?, ExtractorUri?>? = null
    private var currentSelectedSubtitles: SubtitleData? = null
    private val currentMeta: Any? get() = viewModel.state.generatorState?.meta
    private val nextMeta: Any? get() = viewModel.state.generatorState?.nextMeta

    private var isPlayerActive: AtomicBoolean = AtomicBoolean(false)
    private var isNextEpisode: Boolean = false // this is used to reset the watch time

    private var preferredAutoSelectSubtitles: String? = null // null means do nothing, "" means none
    private val allMeta: List<ResultEpisode>?
        get() = viewModel.state.generatorState?.allMeta?.filterIsInstance<ResultEpisode>()
            ?.map { episode ->
                // Refresh all the episodes watch duration
                getViewPos(episode.id)?.let { data ->
                    episode.copy(position = data.position, duration = data.duration)
                } ?: episode
            }

    private fun setSubtitles(subtitle: SubtitleData?, userInitiated: Boolean): Boolean {
        // If subtitle is changed and user initiated -> Save the language
        if (subtitle != currentSelectedSubtitles && userInitiated) {
            val subtitleLanguageTagIETF = if (subtitle == null) {
                "" // -> No Subtitles
            } else {
                subtitle.getIETF_tag()
            }

            if (subtitleLanguageTagIETF != null) {
                Log.i(TAG, "Set SUBTITLE_AUTO_SELECT_KEY to '$subtitleLanguageTagIETF'")
                setKey(SUBTITLE_AUTO_SELECT_KEY, subtitleLanguageTagIETF)
                preferredAutoSelectSubtitles = subtitleLanguageTagIETF
            }
        }

        currentSelectedSubtitles = subtitle
        //Log.i(TAG, "setSubtitles = $subtitle")
        return player.setPreferredSubtitles(subtitle)
    }

    override fun embeddedSubtitlesFetched(subtitles: List<SubtitleData>) {
        viewModel.addSubtitles(subtitles.toSet())
    }

    override fun onTracksInfoChanged() {
        val tracks = player.getVideoTracks()
        playerBinding?.playerTracksBtt?.isGone = true
        overlayState.update {
            it.copy(hasAudioTracks = true)
        }
        // Only set the preferred language if it is available.
        // Otherwise, it may give some users audio track init failed!
        if (tracks.allAudioTracks.any { it.language == preferredAudioTrackLanguage }) {
            player.setPreferredAudioTrack(preferredAudioTrackLanguage)
        }
        updatePlayerInfo()
    }

    override fun playerStatusChanged() {
        super.playerStatusChanged()
        if (player.getIsPlaying()) {
            viewModel.forceClearCache = false
        } else if (currentPlayerStatus == CSPlayerLoading.IsPaused) {
            if (autoSkipJob?.isActive == true) {
                declinedTimestamp = shownTimestamp
                cancelAutoSkipCountdown()
                // The countdown no longer hides the button, so schedule it
                scheduleHideSkipButton(4000L)
            }
        }
    }

    private fun noSubtitles(): Boolean {
        return setSubtitles(null, true)
    }

    private fun getPos(): Long {
        val durPos = getViewPos(viewModel.state.generatorState?.id) ?: return 0L
        if (durPos.duration == 0L) return 0L
        if (durPos.position * 100L / durPos.duration > 95L) {
            return 0L
        }
        return durPos.position
    }

    private var currentVerifyLink: Job? = null

    private fun loadExtractorJob(extractorLink: ExtractorLink?) {
        currentVerifyLink?.cancel()

        extractorLink?.let { link ->
            currentVerifyLink = ioSafe {
                if (link.extractorData != null) {
                    getApiFromNameNull(link.source)?.extractorVerifierJob(link.extractorData)
                }
            }
        }
    }

    // https://github.com/androidx/media/blob/main/libraries/ui/src/main/java/androidx/media3/ui/PlayerNotificationManager.java#L1517
    private fun createBroadcastIntent(
        action: String,
        context: Context,
        instanceId: Int
    ): PendingIntent {
        val intent: Intent = Intent(action).setPackage(context.packageName)
        intent.putExtra(EXTRA_INSTANCE_ID, instanceId)
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else PendingIntent.FLAG_UPDATE_CURRENT

        return PendingIntent.getBroadcast(context, instanceId, intent, pendingFlags)
    }

    private var cachedPlayerNotificationManager: PlayerNotificationManager? = null

    private fun getMediaNotification(context: Context): PlayerNotificationManager {
        val cache = cachedPlayerNotificationManager
        if (cache != null) return cache
        return PlayerNotificationManager.Builder(
            context,
            NOTIFICATION_ID,
            CHANNEL_ID.toString()
        )
            .setChannelNameResourceId(R.string.player_notification_channel_name)
            .setChannelDescriptionResourceId(R.string.player_notification_channel_description)
            .setMediaDescriptionAdapter(object : MediaDescriptionAdapter {
                override fun getCurrentContentTitle(player: Player): CharSequence {
                    return when (val meta = currentMeta) {
                        is ResultEpisode -> {
                            meta.headerName
                        }

                        is ExtractorUri -> {
                            meta.headerName ?: meta.name
                        }

                        else -> null
                    } ?: "Unknown"
                }

                override fun createCurrentContentIntent(player: Player): PendingIntent? {
                    // Open the app without creating a new task to resume playback seamlessly
                    return PendingIntentCompat.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        0,
                        false
                    )
                }

                override fun getCurrentContentText(player: Player): CharSequence? {
                    return when (val meta = currentMeta) {
                        is ResultEpisode -> {
                            meta.name
                        }

                        is ExtractorUri -> {
                            if (meta.headerName == null) {
                                null
                            } else {
                                meta.name
                            }
                        }

                        else -> null
                    }
                }

                override fun getCurrentLargeIcon(
                    player: Player,
                    callback: PlayerNotificationManager.BitmapCallback
                ): Bitmap? {
                    ioSafe {
                        val url = when (val meta = currentMeta) {
                            is ResultEpisode -> {
                                meta.poster
                            }

                            else -> null
                        }
                        // if we have a poster url try with it first
                        if (url != null) {
                            val urlBitmap = context.getImageBitmapFromUrl(url)
                            if (urlBitmap != null) {
                                callback.onBitmap(urlBitmap)
                                return@ioSafe
                            }
                        }

                        // retry several times with a preview in case the preview generator is slow
                        repeat(10) {
                            val preview = this@GeneratorPlayer.player.getPreview(0.5f)
                            if (preview != null) {
                                callback.onBitmap(preview)
                                return@repeat
                            }
                            delay(1000L)
                        }
                    }

                    // return null as we want to use the callback
                    return null
                }
            }).setCustomActionReceiver(object : PlayerNotificationManager.CustomActionReceiver {
                // we have to use a custom action for stop if we want to exit the player instead of just stopping playback
                override fun createCustomActions(
                    context: Context,
                    instanceId: Int
                ): MutableMap<String, NotificationCompat.Action> {
                    return mutableMapOf(
                        STOP_ACTION to NotificationCompat.Action(
                            R.drawable.baseline_stop_24,
                            @SuppressLint("PrivateResource")
                            context.getString(androidx.media3.ui.R.string.exo_controls_stop_description),
                            createBroadcastIntent(STOP_ACTION, context, instanceId)
                        )
                    )
                }

                override fun getCustomActions(player: Player): MutableList<String> {
                    return mutableListOf(STOP_ACTION)
                }

                override fun onCustomAction(player: Player, action: String, intent: Intent) {
                    when (action) {
                        STOP_ACTION -> {
                            exitPlayer()
                        }
                    }
                }
            })
            .setPlayActionIconResourceId(R.drawable.ic_baseline_play_arrow_24)
            .setPauseActionIconResourceId(R.drawable.netflix_pause)
            .setSmallIconResourceId(R.drawable.baseline_headphones_24)
            .setStopActionIconResourceId(R.drawable.baseline_stop_24)
            .setRewindActionIconResourceId(R.drawable.go_back_30)
            .setFastForwardActionIconResourceId(R.drawable.go_forward_30)
            .setNextActionIconResourceId(R.drawable.ic_baseline_skip_next_24)
            .setPreviousActionIconResourceId(R.drawable.baseline_skip_previous_24)
            .build().apply {
                setColorized(true) // Color
                setUseChronometer(true) // Seekbar

                // Don't show the prev episode button
                setUsePreviousAction(false)
                setUsePreviousActionInCompactView(false)

                // Don't show the next episode button
                setUseNextAction(false)
                setUseNextActionInCompactView(false)

                // Show the skip 30s in both modes
                setUseFastForwardAction(true)
                setUseFastForwardActionInCompactView(true)

                // Only show rewind in expanded
                setUseRewindAction(true)
                setUseFastForwardActionInCompactView(false)

                // Use custom stop action
                setUseStopAction(false)
            }
            .also { cachedPlayerNotificationManager = it }
    }

    override fun playerUpdated(player: Any?) {
        super.playerUpdated(player)

        // Cancel the notification when released
        if (player == null) {
            cachedPlayerNotificationManager?.setPlayer(null)
            cachedPlayerNotificationManager = null
            return
        }

        // setup the notification when starting the player
        if (player is ExoPlayer) {
            val ctx = context ?: return
            getMediaNotification(ctx).apply {
                setPlayer(player)
                mMediaSession?.platformToken?.let {
                    setMediaSessionToken(it)
                }
            }
        }
    }

    override fun onDownload(event: DownloadEvent) {
        super.onDownload(event)
        showDownloadProgress(event)
    }

    private fun showDownloadProgress(event: DownloadEvent) {
        activity?.runOnUiThread {
            playerBinding?.downloadedProgress?.apply {
                val indeterminate = event.totalBytes <= 0 || event.downloadedBytes <= 0
                isIndeterminate = indeterminate
                if (!indeterminate) {
                    max = (event.totalBytes / 1000).toInt()
                    progress = (event.downloadedBytes / 1000).toInt()
                }
            }
            playerBinding?.downloadedProgressText.setText(
                txt(
                    R.string.download_size_format,
                    android.text.format.Formatter.formatShortFileSize(
                        context,
                        event.downloadedBytes
                    ),
                    android.text.format.Formatter.formatShortFileSize(context, event.totalBytes)
                )
            )
            val downloadSpeed =
                android.text.format.Formatter.formatShortFileSize(context, event.downloadSpeed)
            playerBinding?.downloadedProgressSpeedText?.text =
                    // todo string fmt
                event.connections?.let { connections ->
                    "%s/s - %d Connections".format(downloadSpeed, connections)
                } ?: downloadSpeed

            // don't display when done
            playerBinding?.downloadedProgressSpeedText?.isGone =
                event.downloadedBytes != 0L && event.downloadedBytes - 1024 >= event.totalBytes
        }
    }

    private fun loadLink(link: VideoLink?, sameEpisode: Boolean) {
        if (link == null) return
        isPlayerActive.set(true)
        // manage UI
        binding?.playerLoadingOverlay?.isVisible = false
        val isTorrent =
            link.first?.type == ExtractorLinkType.MAGNET || link.first?.type == ExtractorLinkType.TORRENT

        playerBinding?.downloadHeader?.isVisible = false
        playerBinding?.downloadHeaderToggle?.isVisible = isTorrent
        if (!isLayout(PHONE)) {
            playerBinding?.downloadBothHeader?.isVisible = isTorrent
        }

        showDownloadProgress(DownloadEvent(0, 0, 0, null))

        // uiReset() // Removed due to UX

        currentSelectedLink = link
        //  setEpisodes(viewModel.getAllMeta() ?: emptyList())
        setPlayerDimen(null)
        setTitle()
        if (!sameEpisode)
            hasRequestedStamps = false

        loadExtractorJob(link.first)
        // load player
        context?.let { ctx ->
            val (url, uri) = link
            val subtitles = viewModel.state.subtitles
            player.loadPlayer(
                ctx,
                sameEpisode,
                url,
                uri,
                startPosition = if (sameEpisode) null else {
                    if (isNextEpisode) 0L else getPos()
                },
                subtitles,
                (if (sameEpisode) currentSelectedSubtitles else null) ?: getAutoSelectSubtitle(
                    subtitles, settings = true, downloads = true
                ),
                preview = true
            )
        }

        if (!sameEpisode) {
            player.addTimeStamps(emptyList()) // clear stamps
            resetSkipButton()
            // Resets subtitle delay, as we watch some other content
            player.setSubtitleOffset(0)
        }
    }

    data class TempMetaData(
        var episode: Int? = null,
        var season: Int? = null,
        var name: String? = null,
        var imdbId: String? = null,
    )

    private fun getMetaData(): TempMetaData {
        val meta = TempMetaData()

        when (val newMeta = currentMeta) {
            is ResultEpisode -> {
                if (!newMeta.tvType.isMovieType()) {
                    meta.episode = newMeta.episode
                    meta.season = newMeta.season
                }
                meta.name = newMeta.headerName
            }

            is ExtractorUri -> {
                if (newMeta.tvType?.isMovieType() == false) {
                    meta.episode = newMeta.episode
                    meta.season = newMeta.season
                }
                meta.name = newMeta.headerName
            }
        }
        return meta
    }

    fun getName(entry: AbstractSubtitleEntities.SubtitleEntity, withLanguage: Boolean): String {
        if (entry.lang.isBlank() || !withLanguage) {
            return entry.name
        }
        val language = fromTagToLanguageName(entry.lang.trim()) ?: entry.lang
        return "$language ${entry.name}"
    }

    override fun openOnlineSubPicker(
        context: Context, loadResponse: LoadResponse?, dismissCallback: (() -> Unit)
    ) {
        onPlayerInteraction()
        val providers = subsProviders.toList()
        val isSingleProvider = subsProviders.size == 1
        val currentTempMeta = getMetaData()

        val dialog = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar)
        val componentActivity = context.getActivity() as? ComponentActivity
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            if (componentActivity != null) {
                decorView.setViewTreeLifecycleOwner(componentActivity)
                decorView.setViewTreeViewModelStoreOwner(componentActivity)
                decorView.setViewTreeSavedStateRegistryOwner(componentActivity)
            }
        }
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)

        val subtitlesState = mutableStateOf<List<AbstractSubtitleEntities.SubtitleEntity>>(emptyList())
        val selectedSubtitleState = mutableStateOf<AbstractSubtitleEntities.SubtitleEntity?>(null)
        val isSearchingState = mutableStateOf(false)
        val isDownloadingState = mutableStateOf(false)
        val queryState = mutableStateOf(currentTempMeta.name ?: "")
        val langTagState = mutableStateOf(getAutoSelectLanguageTagIETF())
        val yearState = mutableStateOf(viewModel.currentSubtitleYear.value)

        fun performSearch(
            query: String = queryState.value,
            langTag: String = langTagState.value,
            year: Int? = yearState.value,
        ) {
            isSearchingState.value = true
            ioSafe {
                val search = SubtitleSearch(
                    query = query,
                    imdbId = loadResponse?.getImdbId(),
                    tmdbId = loadResponse?.getTMDbId()?.toInt(),
                    malId = loadResponse?.getMalId()?.toInt(),
                    aniListId = loadResponse?.getAniListId()?.toInt(),
                    epNumber = currentTempMeta.episode,
                    seasonNumber = currentTempMeta.season,
                    lang = langTag.ifBlank { null },
                    year = year,
                )

                val results = providers.amap {
                    when (val response = Resource.fromResult(it.search(search))) {
                        is Resource.Success -> response.value
                        is Resource.Loading -> emptyList()
                        is Resource.Failure -> {
                            showToast(response.errorString)
                            emptyList()
                        }
                    }
                }
                val max = results.maxOfOrNull { it.size } ?: run {
                    activity?.runOnUiThread { isSearchingState.value = false }
                    return@ioSafe
                }

                val items = ArrayList<AbstractSubtitleEntities.SubtitleEntity>()
                val arrays = results.size
                for (index in 0 until max) {
                    for (i in 0 until arrays) {
                        items.add(results[i].getOrNull(index) ?: continue)
                    }
                }

                activity?.runOnUiThread {
                    subtitlesState.value = items
                    isSearchingState.value = false
                }
            }
        }

        observeNullable(viewModel.currentSubtitleYear) { newYear ->
            yearState.value = newYear
            performSearch(query = queryState.value, langTag = langTagState.value, year = newYear)
        }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            if (componentActivity != null) {
                setViewTreeLifecycleOwner(componentActivity)
                setViewTreeViewModelStoreOwner(componentActivity)
                setViewTreeSavedStateRegistryOwner(componentActivity)
            }
            setContent {
                CloudStreamThemeAppSettings {
                    val query by queryState
                    val langTag by langTagState
                    val selectedYear by yearState
                    val subtitles by subtitlesState
                    val selectedSubtitle by selectedSubtitleState
                    val isSearching by isSearchingState
                    val isDownloading by isDownloadingState

                    OnlineSubtitlesGlassDialog(
                        query = query,
                        onQueryChange = { queryState.value = it },
                        onSearch = { performSearch() },
                        selectedYear = selectedYear,
                        onSelectYear = { year -> viewModel.setSubtitleYear(year) },
                        selectedLangTag = langTag,
                        onSelectLangTag = { newTag ->
                            langTagState.value = newTag
                            performSearch(langTag = newTag)
                        },
                        subtitles = subtitles,
                        selectedSubtitle = selectedSubtitle,
                        onSelectSubtitle = { selectedSubtitleState.value = it },
                        isSingleProvider = isSingleProvider,
                        isSearching = isSearching,
                        isDownloading = isDownloading,
                        getDisplayName = { entity -> getName(entity, false) },
                        onApply = {
                            val chosen = selectedSubtitleState.value
                            if (chosen == null) {
                                dialog.dismissSafe()
                                return@OnlineSubtitlesGlassDialog
                            }
                            val api = providers.firstOrNull { it.idPrefix == chosen.idPrefix }
                            if (api == null) {
                                dialog.dismissSafe()
                                return@OnlineSubtitlesGlassDialog
                            }

                            isDownloadingState.value = true
                            ioSafe {
                                val apiResource = Resource.fromResult(api.resource(chosen))
                                activity?.runOnUiThread { isDownloadingState.value = false }
                                when (apiResource) {
                                    is Resource.Success -> {
                                        val downloaded = apiResource.value.getSubtitles().map { resource ->
                                            SubtitleData(
                                                originalName = resource.name ?: getName(chosen, true),
                                                nameSuffix = "",
                                                url = resource.url,
                                                origin = resource.origin,
                                                mimeType = resource.url.toSubtitleMimeType(),
                                                headers = chosen.headers,
                                                languageCode = chosen.lang,
                                            )
                                        }
                                        if (downloaded.isEmpty()) {
                                            showToast(R.string.no_subtitles)
                                            return@ioSafe
                                        }
                                        dialog.dismissSafe()
                                        runOnMainThread {
                                            addAndSelectSubtitles(*downloaded.toTypedArray())
                                        }
                                    }
                                    is Resource.Failure -> showToast(apiResource.errorString)
                                    is Resource.Loading -> Unit
                                }
                            }
                        },
                        onDismiss = { dialog.dismissSafe() },
                    )
                }
            }
        }

        dialog.setOnDismissListener {
            dismissCallback.invoke()
        }
        dialog.setContentView(composeView)
        dialog.show()
        performSearch()
    }

    @Composable
    private fun OnlineSubtitlesGlassDialog(
        query: String,
        onQueryChange: (String) -> Unit,
        onSearch: () -> Unit,
        selectedYear: Int?,
        onSelectYear: (Int?) -> Unit,
        selectedLangTag: String,
        onSelectLangTag: (String) -> Unit,
        subtitles: List<AbstractSubtitleEntities.SubtitleEntity>,
        selectedSubtitle: AbstractSubtitleEntities.SubtitleEntity?,
        onSelectSubtitle: (AbstractSubtitleEntities.SubtitleEntity) -> Unit,
        isSingleProvider: Boolean,
        isSearching: Boolean,
        isDownloading: Boolean,
        getDisplayName: (AbstractSubtitleEntities.SubtitleEntity) -> String,
        onApply: () -> Unit,
        onDismiss: () -> Unit,
    ) {
        val colors = CloudStreamTheme.colors
        val typography = MaterialTheme.typography
        val spacing = CloudStreamTheme.spacing

        var showYearPicker by remember { mutableStateOf(false) }
        var showLangPicker by remember { mutableStateOf(false) }

        val sortedLanguages = remember {
            languages
                .map { Pair(it.IETF_tag, it.nameNextToFlagEmoji()) }
                .sortedBy { it.second.substringAfter("\u00a0").lowercase() }
        }
        val selectedLangDisplay = remember(selectedLangTag, sortedLanguages) {
            sortedLanguages.firstOrNull { it.first == selectedLangTag }?.second
                ?: fromTagToLanguageName(selectedLangTag)
                ?: selectedLangTag
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .navigationBarsPadding()
                .imePadding()
                .padding(spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            GlassSurface(
                shape = CloudStreamTheme.shapes.sheet,
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    color = colors.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                            trailingIcon = {
                                AppIconButton(onClick = onSearch) {
                                    Icon(
                                        painter = painterResource(R.drawable.search_icon),
                                        contentDescription = stringResource(R.string.search_hint),
                                        tint = colors.onBackground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.onBackground,
                                unfocusedTextColor = colors.onBackground,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.onBackground.copy(alpha = 0.25f),
                                cursorColor = colors.primary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppButton(
                            text = selectedYear?.toString() ?: stringResource(R.string.none),
                            onClick = { showYearPicker = true },
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = selectedLangDisplay.ifBlank { stringResource(R.string.subs_subtitle_languages) },
                            onClick = { showLangPicker = true },
                            style = AppButtonStyle.Secondary,
                            modifier = Modifier.weight(1.4f),
                        )
                    }

                    if (isSearching) {
                        LinearProgressIndicator(
                            color = colors.primary,
                            trackColor = colors.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        items(subtitles) { item ->
                            val isSelected = item == selectedSubtitle
                            val language = fromTagToLanguageName(item.lang) ?: item.lang
                            val providerSuffix = if (isSingleProvider) "" else " · ${item.source}"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CloudStreamTheme.shapes.card)
                                    .tvFocus(focusedScale = 1.01f, shape = CloudStreamTheme.shapes.card)
                                    .background(
                                        if (isSelected) colors.primary.copy(alpha = 0.16f)
                                        else colors.surfaceVariant.copy(alpha = 0.32f)
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = colors.primary.copy(alpha = 0.65f),
                                                shape = CloudStreamTheme.shapes.card,
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectSubtitle(item) }
                                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = getDisplayName(item),
                                        style = typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) colors.primary else colors.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = language + providerSuffix,
                                        style = typography.labelMedium,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (item.isHearingImpaired) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_baseline_hearing_24),
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                color = colors.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        AppButton(
                            text = stringResource(R.string.sort_cancel),
                            onClick = onDismiss,
                            style = AppButtonStyle.Secondary,
                        )
                        AppButton(
                            text = stringResource(R.string.sort_apply),
                            onClick = onApply,
                            enabled = !isDownloading,
                            style = AppButtonStyle.Primary,
                        )
                    }
                }
            }

            if (showYearPicker) {
                val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
                val years = remember(currentYear) { (currentYear downTo 1900).toList() }
                OnlineSubFilterPickerOverlay(
                    title = stringResource(R.string.year),
                    items = listOf(null to stringResource(R.string.none)) + years.map { it to it.toString() },
                    selectedItem = selectedYear,
                    onSelect = {
                        onSelectYear(it)
                        showYearPicker = false
                    },
                    onDismiss = { showYearPicker = false },
                )
            }

            if (showLangPicker) {
                OnlineSubFilterPickerOverlay(
                    title = stringResource(R.string.subs_subtitle_languages),
                    items = sortedLanguages,
                    selectedItem = selectedLangTag,
                    onSelect = {
                        onSelectLangTag(it)
                        showLangPicker = false
                    },
                    onDismiss = { showLangPicker = false },
                )
            }
        }
    }

    @Composable
    private fun <T> OnlineSubFilterPickerOverlay(
        title: String,
        items: List<Pair<T, String>>,
        selectedItem: T,
        onSelect: (T) -> Unit,
        onDismiss: () -> Unit,
    ) {
        val colors = CloudStreamTheme.colors
        val typography = MaterialTheme.typography
        val spacing = CloudStreamTheme.spacing

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            GlassSurface(
                shape = CloudStreamTheme.shapes.sheet,
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Text(
                        text = title,
                        style = typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        items(items) { (value, label) ->
                            val isSelected = value == selectedItem
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CloudStreamTheme.shapes.card)
                                    .tvFocus(focusedScale = 1.01f, shape = CloudStreamTheme.shapes.card)
                                    .background(
                                        if (isSelected) colors.primary.copy(alpha = 0.16f)
                                        else colors.surfaceVariant.copy(alpha = 0.32f)
                                    )
                                    .clickable { onSelect(value) }
                                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                Text(
                                    text = label,
                                    style = typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) colors.primary else colors.onBackground,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_baseline_check_24),
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        AppButton(
                            text = stringResource(R.string.sort_close),
                            onClick = onDismiss,
                            style = AppButtonStyle.Secondary,
                        )
                    }
                }
            }
        }
    }

    private fun openSubPicker() {
        subsPathPicker.launchSafe(
            arrayOf(
                "text/plain",
                "text/str",
                "application/octet-stream",
                MimeTypes.TEXT_UNKNOWN,
                MimeTypes.TEXT_VTT,
                MimeTypes.TEXT_SSA,
                MimeTypes.APPLICATION_TTML,
                MimeTypes.APPLICATION_MP4VTT,
                MimeTypes.APPLICATION_SUBRIP,
            )
        )
    }

    @MainThread
    private fun addAndSelectSubtitles(
        vararg subtitleData: SubtitleData
    ) {
        if (subtitleData.isEmpty()) return
        val ctx = context ?: return
        val selectedSubtitle = subtitleData.first()
        viewModel.addSubtitles(subtitleData.toSet())

        // Include the new subtitles directly so reloadPlayer sees them even before StateFlow emits
        player.setActiveSubtitles(viewModel.state.subtitles + subtitleData.toSet())

        // Set preferred subtitle BEFORE reloadPlayer so onRenderFirst applies it on the reloaded stream
        setSubtitles(selectedSubtitle, false)

        // Save current time as to not reset player to 00:00
        player.saveData()
        player.reloadPlayer(ctx)

        selectSourceDialog?.dismissSafe()
        selectSourceDialog = null
        activeDialogState.value = null

        showToast(
            String.format(ctx.getString(R.string.player_loaded_subtitles), selectedSubtitle.name),
            Toast.LENGTH_LONG
        )
    }

    // Open file picker
    private val subsPathPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            safe {
                // It lies, it can be null if file manager quits.
                if (uri == null) return@safe
                val ctx = context ?: CloudStreamApp.context ?: return@safe
                // Only request READ permission (WRITE can throw SecurityException on read-only providers)
                runCatching {
                    ctx.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }

                val file = SafeFile.fromUri(ctx, uri)
                val fileName = file?.name()
                println("Loaded subtitle file. Selected URI path: $uri - Name: $fileName")
                // DO NOT REMOVE THE FILE EXTENSION FROM NAME, IT'S NEEDED FOR MIME TYPES
                val name = fileName ?: uri.toString()

                val subtitleData = SubtitleData(
                    name,
                    "",
                    uri.toString(),
                    SubtitleOrigin.DOWNLOADED_FILE,
                    name.toSubtitleMimeType(),
                    emptyMap(),
                    null
                )

                addAndSelectSubtitles(subtitleData)
            }
        }

    /** Will toast both when an error is found and when a subtitle is selected,
     * so only use from a user click and not a background process */
    private fun addFirstSub(query: SubtitleSearch) =
        viewModel.viewModelScope.launch {
            // async should not have a race condition if they are on the same group
            var hasSelectASubtitle = false

            // first come first served with these subtitles
            // we might want to change it to prefer different sources when used multiple times,
            // however caching might make this random after the first click too
            subsProviders.toList().amap { provider ->
                val success = when (val result = Resource.fromResult(
                    provider.search(
                        query = query
                    )
                )) {
                    is Resource.Failure -> {
                        // scope might cancel, so we do an extra check
                        if (this.isActive) {
                            showToast("${provider.idPrefix}${result.errorString}")
                        }
                        return@amap
                    }

                    is Resource.Loading -> {
                        // unreachable
                        return@amap
                    }

                    is Resource.Success -> {
                        result.value
                    }
                }

                // try to add every subtitle until we have added a new subtitle file
                for (subtitleEntry in success) {
                    if (hasSelectASubtitle || !this.isActive) {
                        break
                    }

                    val subtitleResources = provider.resource(subtitleEntry).getOrNull() ?: continue

                    val subtitles = subtitleResources.getSubtitles().map { resource ->
                        SubtitleData(
                            originalName = resource.name ?: getName(subtitleEntry, true),
                            nameSuffix = "",
                            url = resource.url,
                            origin = resource.origin,
                            mimeType = resource.url.toSubtitleMimeType(),
                            headers = subtitleEntry.headers,
                            languageCode = subtitleEntry.lang,
                        )
                    }

                    // checks for both a race condition and if any of the subs generated is new
                    if (this.isActive && !viewModel.state.subtitles.containsAll(subtitles) && !hasSelectASubtitle) {
                        hasSelectASubtitle = true
                        runOnMainThread {
                            addAndSelectSubtitles(*subtitles.toTypedArray())
                        }
                        break
                    }
                }
            }
            // maybe better error here?
            if (!hasSelectASubtitle && this.isActive) {
                showToast(R.string.no_subtitles)
            }
        }


    private var buildSourcesDialogState: ((Int) -> PlayerDialogState.SourcesAndSubs)? = null

    override fun showMirrorsDialogue() =
        showMirrorsDialogueInternal(showSources = true, showSubtitles = true)

    override fun showSourcesDialogue() =
        showMirrorsDialogueInternal(showSources = true, showSubtitles = false)

    override fun showSubtitlesDialogue() =
        showMirrorsDialogueInternal(showSources = false, showSubtitles = true)

    private fun showMirrorsDialogueInternal(
        showSources: Boolean = true,
        showSubtitles: Boolean = true,
    ) {
        onPlayerInteraction()
        try {
            currentSelectedSubtitles = player.getCurrentPreferredSubtitle()
            val ctx = context ?: return
            val isPlaying = player.getIsPlaying()
            player.handleEvent(CSPlayerEvent.Pause, PlayerEventSource.UI)
            isShowing = false
            syncOverlayState()

            fun resumeIfNeeded() {
                if (isPlaying) {
                    player.handleEvent(CSPlayerEvent.Play)
                }
                activity?.hideSystemUI()
            }

            fun closeDialog(resume: Boolean = true) {
                buildSourcesDialogState = null
                activeDialogState.value = null
                if (resume) resumeIfNeeded()
            }

            fun buildState(qualityProfile: Int): PlayerDialogState.SourcesAndSubs {
                currentSelectedSubtitles = player.getCurrentPreferredSubtitle()
                val currentSubtitles = sortSubs(viewModel.state.subtitles)
                val subtitlesGrouped = currentSubtitles.groupBy { it.originalName }.map { (key, value) ->
                    key to value.sortedBy { it.nameSuffix.toIntOrNull() ?: 0 }
                }.toMap()
                val subtitlesGroupedList = subtitlesGrouped.entries.toList()
                val subtitleGroupIndexStart =
                    subtitlesGrouped.keys.indexOf(currentSelectedSubtitles?.originalName) + 1
                val subtitleOptionIndexStart =
                    subtitlesGrouped[currentSelectedSubtitles?.originalName]?.indexOfFirst {
                        it.nameSuffix == currentSelectedSubtitles?.nameSuffix
                    } ?: 0

                val subtitleGroups = subtitlesGroupedList.map { (name, list) ->
                    SubtitleGroupOption(
                        name = name.html().toString(),
                        variants = list.map { sub ->
                            sub.nameSuffix.ifBlank {
                                when (sub.origin) {
                                    SubtitleOrigin.URL -> txt(R.string.subtitles_from_online)
                                    SubtitleOrigin.DOWNLOADED_FILE -> txt(R.string.downloaded)
                                    SubtitleOrigin.EMBEDDED_IN_VIDEO -> txt(R.string.subtitles_from_embedded)
                                }.asString(ctx)
                            }
                        },
                    )
                }

                val currentLinkUsed = currentSelectedLink
                val sortedLinks = viewModel.state.sortLinks(qualityProfile)
                val filteredLinks = sortedLinks.filter { it.shouldUseLink || it.link == currentLinkUsed }
                val startSource = filteredLinks.indexOfFirst { it.link == currentLinkUsed }
                val hiddenLinks = sortedLinks.size - filteredLinks.size
                val hiddenLinksText = if (hiddenLinks > 0) {
                    ctx.resources.getQuantityString(R.plurals.links_hidden, hiddenLinks)
                        .format(hiddenLinks)
                } else null

                val defaultApiName = viewModel.state.generatorState?.response?.apiName
                    ?: (viewModel.state.generatorState?.meta as? ResultEpisode)?.apiName
                val sourceOptions = filteredLinks.mapIndexed { idx, displayLink ->
                    val (link, uri) = displayLink.link
                    val name = link?.name ?: uri?.name ?: "NULL"
                    SourceOption(
                        index = idx,
                        label = name,
                        quality = Qualities.getStringByInt(link?.quality),
                        providerName = viewModel.getProviderNameForLink(link) ?: defaultApiName,
                    )
                }

                val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
                val prefNames = ctx.resources.getStringArray(R.array.subtitles_encoding_list)
                val prefValues = ctx.resources.getStringArray(R.array.subtitles_encoding_values)
                val encVal = settingsManager.getString(ctx.getString(R.string.subtitles_encoding_key), null)
                val encIndex = prefValues.indexOf(encVal).let { if (it == -1) 0 else it }

                val otherStatus = viewModel.otherProvidersStatus.value
                return PlayerDialogState.SourcesAndSubs(
                    showSources = showSources && sortedLinks.isNotEmpty(),
                    showSubtitles = showSubtitles,
                    sources = sourceOptions,
                    selectedSourceIndex = startSource,
                    hiddenLinksCountText = hiddenLinksText,
                    qualityProfileName = QualityDataHelper.getProfileName(qualityProfile).asString(ctx),
                    subtitleGroups = subtitleGroups,
                    selectedGroupIndex = subtitleGroupIndexStart,
                    selectedVariantIndex = subtitleOptionIndexStart,
                    canOffsetSubtitles = canOffsetSubtitles(),
                    encodingName = prefNames[encIndex],
                    hasOnlineSubs = subsProvidersIsActive,
                    otherProvidersLoading = otherStatus?.first == true,
                    otherProvidersStatus = otherStatus?.second,
                    onLoadOtherProviders = {
                        viewModel.loadOtherProviderSources()
                    },
                    onOpenQualityProfile = {
                        val act = activity ?: return@SourcesAndSubs
                        val dialog = QualityProfileDialog(
                            act,
                            R.style.DialogFullscreenPlayer,
                            viewModel.state.links.mapNotNull { it.first?.let { l -> LinkSource(l) } },
                            currentQualityProfile,
                        ) { profile ->
                            currentQualityProfile = profile.id
                        }
                        dialog.setOnDismissListener {
                            viewModel.state.clearSortedLinksCache()
                            buildSourcesDialogState = ::buildState
            activeDialogState.value = buildState(currentQualityProfile)
                        }
                        dialog.show()
                    },
                    onCopySourceUrl = { pos ->
                        sortedLinks.getOrNull(pos)?.link?.first?.url?.let { url ->
                            clipboardHelper(txt(R.string.video_source), url)
                        }
                    },
                    onOpenSubtitleSync = {
                        closeDialog(resume = false)
                        showSubtitleOffsetDialog()
                    },
                    onOpenEncoding = {
                        closeDialog(resume = false)
                        val currentPrefMedia = settingsManager.getString(
                            ctx.getString(R.string.subtitles_encoding_key), null
                        )
                        val idx = prefValues.indexOf(currentPrefMedia)
                        activity?.showDialog(
                            prefNames.toList(),
                            if (idx == -1) 0 else idx,
                            ctx.getString(R.string.subtitles_encoding),
                            true,
                            { resumeIfNeeded() }
                        ) { selectedIdx ->
                            settingsManager.edit {
                                putString(ctx.getString(R.string.subtitles_encoding_key), prefValues[selectedIdx])
                            }
                            updateForcedEncoding(ctx)
                            resumeIfNeeded()
                            player.seekTime(-1)
                        }
                    },
                    onOpenSubtitleSettings = {
                        safe {
                            val subtitlesFragment = SubtitlesFragmentDialog2()
                            subtitlesFragment.systemBarsAddPadding = true
                            subtitlesFragment.show(this.parentFragmentManager, "SubtitleSettings")
                        }
                    },
                    onLoadFromFile = {
                        openSubPicker()
                    },
                    onSearchOnline = {
                        val currentLoadResponse = viewModel.state.generatorState?.response
                        closeDialog(resume = false)
                        openOnlineSubPicker(ctx, currentLoadResponse) {
                            resumeIfNeeded()
                        }
                    },
                    onApply = { sourceIndex, groupIndex, variantIndex ->
                        var init = sourceIndex != startSource
                        if (groupIndex != subtitleGroupIndexStart || variantIndex != subtitleOptionIndexStart) {
                            init = init or if (groupIndex <= 0) {
                                noSubtitles()
                            } else {
                                subtitlesGroupedList.getOrNull(groupIndex - 1)?.value?.getOrNull(variantIndex)
                                    ?.let { setSubtitles(it, true) } ?: false
                            }
                        }
                        if (init) {
                            filteredLinks.getOrNull(sourceIndex)?.let { loadLink(it.link, true) }
                        }
                        closeDialog(resume = true)
                    },
                    onDismiss = { closeDialog(resume = true) },
                )
            }

            buildSourcesDialogState = ::buildState
            activeDialogState.value = buildState(currentQualityProfile)
        } catch (e: Exception) {
            logError(e)
        }
    }





    override fun showTracksDialogue() {
        onPlayerInteraction()
        try {
            val tracks = player.getVideoTracks()
            val currentVideoTracks = tracks.allVideoTracks.sortedBy {
                it.height?.times(-1)
            }
            val currentAudioTracks = tracks.allAudioTracks

            val isPlaying = player.getIsPlaying()
            player.handleEvent(CSPlayerEvent.Pause, PlayerEventSource.UI)
            isShowing = false
            syncOverlayState()

            val videoOptions = currentVideoTracks.mapIndexed { index, format ->
                val label = format.label
                    ?: (if (format.height == NO_VALUE || format.width == NO_VALUE) index else "${format.width}x${format.height}").toString()
                TrackOption(index = index, label = label)
            }
            val videoIndexStart = currentVideoTracks.indexOf(tracks.currentVideoTrack).takeIf {
                it != -1
            } ?: currentVideoTracks.indexOfFirst {
                tracks.currentVideoTrack?.id == it.id
            }

            val audioIndexStart = currentAudioTracks.indexOfFirst { track ->
                track.id == tracks.currentAudioTrack?.id &&
                    track.formatIndex == tracks.currentAudioTrack?.formatIndex
            }.coerceAtLeast(0)

            val audioOptions = currentAudioTracks.mapIndexed { index, track ->
                val language = (
                    track.language?.trim()?.let { raw ->
                        fromTagToLanguageName(raw)
                            ?: fromTagToLanguageName(raw.replace('_', '-').substringBefore('-').lowercase())
                            ?: raw
                    } ?: track.label ?: "Audio"
                ).replaceFirstChar { it.uppercaseChar() }

                val codec = audioCodecName(track.sampleMimeType)
                val channelCount = track.channelCount
                val channels = when {
                    channelCount == null || channelCount <= 0 -> ""
                    channelCount == 1 -> "Mono"
                    channelCount == 2 -> "Stereo"
                    channelCount == 6 -> "5.1"
                    channelCount == 8 -> "7.1"
                    else -> "${channelCount}ch"
                }
                val label = listOfNotNull(
                    language.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercaseChar() },
                    channels.takeIf { it.isNotBlank() },
                    codec.takeIf { it.isNotBlank() }?.uppercase(),
                ).joinToString(" • ")
                TrackOption(index = index, label = label)
            }

            fun closeAndResume() {
                activeDialogState.value = null
                if (isPlaying) {
                    player.handleEvent(CSPlayerEvent.Play)
                }
                activity?.hideSystemUI()
            }

            activeDialogState.value = PlayerDialogState.Tracks(
                videoTracks = videoOptions,
                selectedVideoIndex = videoIndexStart,
                audioTracks = audioOptions,
                selectedAudioIndex = audioIndexStart,
                onApply = { videoIndex, audioIndex ->
                    if (audioIndex != audioIndexStart) {
                        val currentTrack = currentAudioTracks.getOrNull(audioIndex)
                        player.setPreferredAudioTrack(
                            currentTrack?.language,
                            currentTrack?.id,
                            currentTrack?.formatIndex,
                        )
                    }
                    val currentVideo = currentVideoTracks.getOrNull(videoIndex)
                    val width = currentVideo?.width ?: NO_VALUE
                    val height = currentVideo?.height ?: NO_VALUE
                    if (width != NO_VALUE && height != NO_VALUE) {
                        player.setMaxVideoSize(width, height, currentVideo?.id)
                    }
                    closeAndResume()
                },
                onDismiss = ::closeAndResume,
            )
        } catch (e: Exception) {
            logError(e)
        }
    }

    override fun playerError(exception: Throwable) {
        currentSelectedLink?.let { link ->
            viewModel.modifyState { this.addError(link) }
        }

        val currentUrl =
            currentSelectedLink?.let { it.first?.url ?: it.second?.uri?.toString() } ?: "unknown"
        val headers = currentSelectedLink?.first?.headers?.toString() ?: "none"
        val referer = currentSelectedLink?.first?.referer ?: "none"
        Log.e(
            TAG,
            "playerError: $currentSelectedLink, " +
                    "type=${exception::class.qualifiedName}, " +
                    "message=${exception.message}, url=$currentUrl, headers=$headers, " +
                    "referer=$referer, position=${player.getPosition() ?: "unknown"}, " +
                    "duration=${player.getDuration() ?: "unknown"}, " +
                    "isPlaying=${player.getIsPlaying()}", exception
        )

        if (!hasNextMirror()) {
            viewModel.forceClearCache = true
        }
        super.playerError(exception)
    }

    private fun noLinksFound() {
        viewModel.forceClearCache = true
        val hiddenLinks =
            viewModel.state.sortLinks(currentQualityProfile).count { !it.shouldUseLink }

        context?.let { ctx ->
            // Display that there are hidden links to the user.
            if (hiddenLinks > 0) {
                val noLinksString = ctx.getString(R.string.no_links_found_toast)
                val hiddenString =
                    ctx.resources.getQuantityString(R.plurals.links_hidden, hiddenLinks)
                        .format(hiddenLinks)
                val toastText = "$noLinksString\n($hiddenString)"
                showToast(toastText, Toast.LENGTH_SHORT)
            } else {
                showToast(R.string.no_links_found_toast, Toast.LENGTH_SHORT)
            }
        }

        activity?.popCurrentPage()
    }

    private fun startPlayer() {
        // We don't want double load when you skip loading
        if (isPlayerActive.get()) {
            return
        }

        val links = viewModel.state.sortLinks(currentQualityProfile)

        val firstAvailableLink = links.firstOrNull { it.shouldUseLink }?.link
        if (firstAvailableLink == null) {
            noLinksFound()
            return
        }
        // Atomic operation to prevent double loading
        if (!isPlayerActive.compareAndSet(false, true)) {
            return
        }
        loadLink(firstAvailableLink, false)
        showPlayerMetadata()
    }

    private fun showPlayerMetadata() {
        val overlay = playerBinding?.playerMetadataScrim ?: return

        val titleView = overlay.findViewById<TextView>(R.id.player_movie_title)
        val logoView = overlay.findViewById<ImageView>(R.id.player_movie_logo)
        val metaView = overlay.findViewById<TextView>(R.id.player_movie_meta)
        val descView = overlay.findViewById<TextView>(R.id.player_movie_overview)

        val load = viewModel.state.generatorState?.response ?: return
        val episode = currentMeta as? ResultEpisode
        titleView.text = load.name

        bindLogo(
            url = load.logoUrl,
            headers = load.posterHeaders,
            titleView = titleView,
            logoView = logoView
        )

        val meta = arrayOf(
            load.tags?.takeIf { it.isNotEmpty() }?.take(6)?.joinToString(", "),
            load.year?.toString(),
            if (!load.type.isMovieType())
                context?.getShortSeasonText(
                    episode = episode?.episode,
                    season = episode?.season
                )
            else null,
            load.score?.let { "⭐ $it" }
        ).filterNotNull()
            .joinToString(" • ")

        metaView.text = meta
        metaView.isVisible = meta.isNotBlank()


        val description = load.plot

        if (!description.isNullOrBlank()) {
            descView.isVisible = true
            descView.text = description.html()
        } else {
            descView.isVisible = false

        }
    }

    override fun hasNextEpisode(): Boolean = viewModel.hasNextEpisode() == true
    override fun hasPrevEpisode(): Boolean = viewModel.hasPrevEpisode() == true

    override fun nextEpisode() {
        if (viewModel.hasNextEpisode() == true) {
            isNextEpisode = true
            releasePlayer()
            viewModel.loadLinksNext()
        }
    }

    override fun prevEpisode() {
        if (viewModel.hasPrevEpisode() == true) {
            isNextEpisode = true
            releasePlayer()
            viewModel.loadLinksPrev()
        }
    }

    private fun getNextLink(): DisplayLink? {
        val links = viewModel.state.sortLinks(currentQualityProfile)
        val currentIndex = links.indexOfFirst { it.link == currentSelectedLink }
        val nextPotentialLink =
            links.withIndex().firstOrNull { it.index > currentIndex && it.value.shouldUseLink }
        return nextPotentialLink?.value
    }

    override fun hasNextMirror(): Boolean {
        return getNextLink() != null
    }

    override fun nextMirror() {
        val nextLink = getNextLink()
        if (nextLink == null) {
            noLinksFound()
            return
        }

        loadLink(nextLink.link, true)
    }

    override fun onDestroy() {
        ResultFragment.updateUI()
        currentVerifyLink?.cancel()
        super.onDestroy()
    }

    var maxEpisodeSet: Int? = null
    var hasRequestedStamps: Boolean = false
    private var lastRecordedPosition: Long = 0L

    override fun playerPositionChanged(position: Long, duration: Long) {
        shownTimestamp?.let { shown ->
            if (position >= shown.timestamp.endMs || position < shown.timestamp.startMs) {
                cancelHideSkipButton()
                cancelAutoSkipCountdown()
                displayTimeStamp(false)
                shownTimestamp = null
            }
        }

        if (position < lastRecordedPosition - 1000L) {
            // User sought backwards: allow auto-skip to trigger again
            declinedTimestamp = null
            shownTimestamp = null
        } else {
            declinedTimestamp?.let { declined ->
                if (position >= declined.timestamp.endMs || position < declined.timestamp.startMs) {
                    declinedTimestamp = null
                }
            }
        }
        lastRecordedPosition = position

        // Don't save livestream data
        if ((currentMeta as? ResultEpisode)?.tvType?.isLiveStream() == true) return

        // Don't save NSFW data
        if ((currentMeta as? ResultEpisode)?.tvType == TvType.NSFW) return

        if (duration <= 0L) return // idk how you achieved this, but div by zero crash
        if (!hasRequestedStamps) {
            hasRequestedStamps = true
            val fetchStamps = context?.let { ctx ->
                val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
                settingsManager.getBoolean(
                    ctx.getString(R.string.enable_skip_op_from_database),
                    true
                )
            } ?: true
            if (fetchStamps)
                viewModel.loadStamps(duration)
        }

        val percentage = position * 100L / duration

        DataStoreHelper.setViewPosAndResume(
            viewModel.state.generatorState?.id,
            position,
            duration,
            currentMeta,
            nextMeta
        )

        var isOpVisible = false
        when (val meta = currentMeta) {
            is ResultEpisode -> {
                if (percentage >= UPDATE_SYNC_PROGRESS_PERCENTAGE && (maxEpisodeSet
                        ?: -1) < meta.episode
                ) {
                    context?.let { ctx ->
                        val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
                        if (settingsManager.getBoolean(
                                ctx.getString(R.string.episode_sync_enabled_key), true
                            )
                        ) {
                            maxEpisodeSet = meta.episode
                            sync.modifyMaxEpisode(meta.totalEpisodeIndex ?: meta.episode)
                        }
                    }
                }

                if (meta.tvType.isAnimeOp()) isOpVisible = percentage < SKIP_OP_VIDEO_PERCENTAGE
            }
        }

        isComposeSkipOpVisible = isOpVisible
        playerBinding?.playerSkipOp?.isGone = true
        playerBinding?.playerSkipEpisode?.isGone = true
        playerBinding?.playerGoForward?.isGone = true
        playerBinding?.playerGoForwardRoot?.isGone = true
        overlayState.update {
            it.copy(
                isSkipOpVisible = isOpVisible,
                hasNextEpisode = hasNextEpisode(),
                hasPrevEpisode = hasPrevEpisode(),
            )
        }

        if (percentage >= PRELOAD_NEXT_EPISODE_PERCENTAGE) {
            viewModel.preLoadNextLinks()
        }
    }

    private fun getAutoSelectSubtitle(
        subtitles: Set<SubtitleData>, settings: Boolean, downloads: Boolean
    ): SubtitleData? {
        val langCode = preferredAutoSelectSubtitles ?: return null
        if (downloads) {
            sortSubs(subtitles).firstOrNull {
                it.origin == SubtitleOrigin.DOWNLOADED_FILE && it.matchesLanguageCode(
                    langCode
                )
            }?.let { return it }
        }

        if (!settings) return null

        return sortSubs(subtitles).firstOrNull { it.matchesLanguageCode(langCode) }
    }

    private fun autoSelectFromSettings(): Boolean {
        // auto select subtitle based on settings
        val langCode = preferredAutoSelectSubtitles
        val current = player.getCurrentPreferredSubtitle()
        Log.i(TAG, "autoSelectFromSettings = $current")
        context?.let { ctx ->
            // Only use the player preferred subtitle if it matches the available language
            if (current != null && (langCode == null || current.matchesLanguageCode(langCode))) {
                if (setSubtitles(current, false)) {
                    player.saveData()
                    player.reloadPlayer(ctx)
                    player.handleEvent(CSPlayerEvent.Play)
                    return true
                }
            } else if (!langCode.isNullOrEmpty()) {
                getAutoSelectSubtitle(
                    viewModel.state.subtitles, settings = true, downloads = false
                )?.let { sub ->
                    if (setSubtitles(sub, false)) {
                        player.saveData()
                        player.reloadPlayer(ctx)
                        player.handleEvent(CSPlayerEvent.Play)
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun autoSelectFromDownloads() {
        if (player.getCurrentPreferredSubtitle() != null) {
            return
        }
        val sub =
            getAutoSelectSubtitle(viewModel.state.subtitles, settings = false, downloads = true)
                ?: return
        val ctx = context ?: return
        if (!setSubtitles(sub, false)) {
            return
        }
        player.saveData()
        player.reloadPlayer(ctx)
        player.handleEvent(CSPlayerEvent.Play)
    }

    private fun autoSelectSubtitles() {
        //Log.i(TAG, "autoSelectSubtitles")
        safe {
            if (!autoSelectFromSettings()) {
                autoSelectFromDownloads()
            }
        }
    }

    private fun getHeaderName(): String? {
        return when (val meta = currentMeta) {
            is ResultEpisode -> meta.headerName
            is ExtractorUri -> meta.headerName
            else -> null
        }
    }

    private fun getPlayerVideoTitle(): String {
        var headerName: String? = null
        var subName: String? = null
        var episode: Int? = null
        var season: Int? = null
        var tvType: TvType? = null

        when (val meta = currentMeta) {
            is ResultEpisode -> {
                headerName = meta.headerName
                subName = meta.name
                episode = meta.episode
                season = meta.season
                tvType = meta.tvType
            }

            is ExtractorUri -> {
                headerName = meta.headerName
                subName = meta.name
                episode = meta.episode
                season = meta.season
                tvType = meta.tvType
            }
        }
        context?.let { ctx ->
            //Generate video title
            val playerVideoTitle = if (headerName != null) {
                (headerName + if (tvType.isEpisodeBased() && episode != null) if (season == null) " - ${
                    ctx.getString(
                        R.string.episode
                    )
                } $episode"
                else " \"${ctx.getString(R.string.season_short)}${season}:${
                    ctx.getString(
                        R.string.episode_short
                    )
                }${episode}\""
                else "") + if (subName.isNullOrBlank() || subName == headerName) "" else " - $subName"
            } else {
                ""
            }
            return playerVideoTitle
        }
        return ""
    }

    fun setTitle() {
        var playerVideoTitle = getPlayerVideoTitle()

        //Hide title, if set in setting
        if (limitTitle < 0) {
            playerBinding?.playerVideoTitle?.visibility = View.GONE
        } else {
            //Truncate video title if it exceeds limit
            val differenceInLength = playerVideoTitle.length - limitTitle
            val margin = 3 //If the difference is smaller than or equal to this value, ignore it
            if (limitTitle > 0 && differenceInLength > margin) {
                playerVideoTitle = playerVideoTitle.substring(0, limitTitle - 1) + "..."
            }
        }
        val isFiller: Boolean? = (currentMeta as? ResultEpisode)?.isFiller

        playerBinding?.playerEpisodeFillerHolder?.isVisible = isFiller ?: false
        playerBinding?.playerVideoTitle?.text = playerVideoTitle
        playerBinding?.offlinePin?.isVisible = viewModel.generator is DownloadFileGenerator
    }

    fun setPlayerDimen(widthHeight: Pair<Int, Int>?) {
        val resolution = widthHeight?.let { "${it.first}x${it.second}" }
        val name = currentSelectedLink?.first?.name ?: currentSelectedLink?.second?.name
        val title = getHeaderName()

        val result = listOfNotNull(
            title?.takeIf { showTitle && it.isNotBlank() },
            name?.takeIf { showName && it.isNotBlank() },
            resolution?.takeIf { showResolution && it.isNotBlank() },
        ).joinToString(" - ")

        playerBinding?.playerVideoTitleRez?.apply {
            text = result
            isVisible = result.isNotBlank()
        }
    }


    private fun videoCodecName(mime: String?): String? {
        val m = mime?.lowercase() ?: return null
        return when {
            m.contains("avc") || m.contains("h264") -> "AVC"
            m.contains("hevc") || m.contains("h265") -> "HEVC"
            m.contains("av1") -> "AV1"
            m.contains("vp9") -> "VP9"
            m.contains("vp8") -> "VP8"
            "/" in m -> m.substringAfter("/").uppercase()
            else -> m.uppercase()
        }
    }

    private fun audioCodecName(mime: String?): String {
        val m = mime?.lowercase()?.trim().orEmpty()
        if (m.isBlank()) return ""
        return when {
            m.contains("eac3-joc") -> "Dolby Atmos"
            m.contains("truehd") -> "TrueHD"
            m.contains("eac3") -> "E-AC3"
            m.contains("ac-3") || m.contains("ac3") -> "AC3"
            m.contains("aac") || m.contains("mp4a") -> "AAC"
            m.contains("opus") -> "Opus"
            m.contains("vorbis") -> "Vorbis"
            m.contains("mp3") -> "MP3"
            m.contains("flac") -> "FLAC"
            m.contains("dts") -> "DTS"
            m.contains("pcm") -> "PCM"
            m.contains("alac") -> "ALAC"
            m.contains("amr") -> "AMR"
            m.contains("/") -> m.substringAfter("/").uppercase().takeIf { it.isNotBlank() } ?: ""
            else -> ""
        }
    }

    private fun updatePlayerInfo() {
        val tracks = player.getVideoTracks()

        val videoTrack = tracks.currentVideoTrack
        val audioTrack = tracks.currentAudioTrack

        val ctx = context ?: return
        val prefs = PreferenceManager.getDefaultSharedPreferences(ctx)
        showMediaInfo = prefs.getBoolean(ctx.getString(R.string.show_media_info_key), false)

        val videoCodec = videoCodecName(videoTrack?.sampleMimeType)
        val audioCodec = audioCodecName(audioTrack?.sampleMimeType)
        val languageName = fromTagToLanguageName(audioTrack?.language)
        val label = audioTrack?.label

        val channelCount = audioTrack?.channelCount

        val channels = when {
            // May be below 1 or null when unknown
            channelCount == null || channelCount <= 0 -> ""
            channelCount == 1 -> "Mono"
            channelCount == 2 -> "Stereo"
            channelCount == 6 -> "5.1"
            channelCount == 8 -> "7.1"
            else -> "${channelCount}ch"
        }

        val language = languageName?.takeIf { it.isNotBlank() }?.let { lang ->
            label?.takeIf { it.isNotBlank() && !it.equals(lang, true) }
                ?.let { lang }
                ?: lang
        } ?: label?.takeIf { it.isNotBlank() }

        val stats = arrayOf(
            videoCodec,
            language,
            channels,
            audioCodec
        ).filter { !it.isNullOrBlank() }.joinToString(" • ")

        playerBinding?.playerVideoInfo?.apply {
            text = stats
            isVisible = showMediaInfo && stats.isNotBlank()
        }
    }

    override fun playerDimensionsLoaded(width: Int, height: Int) {
        super.playerDimensionsLoaded(width, height)
        setPlayerDimen(width to height)
    }

    private fun unwrapBundle(savedInstanceState: Bundle?) {
        Log.i(TAG, "unwrapBundle = $savedInstanceState")
        savedInstanceState?.let { bundle ->
            sync.addSyncs(bundle.getSafeSerializable<HashMap<String, String>>("syncData"))
        }
    }

    /**
     * This is used instead of layout-television to follow the
     * settings and some TV devices are not classified as TV
     * for some reason.
     */
    override fun pickLayout(): Int =
        if (isLayout(TV or EMULATOR)) R.layout.fragment_player_tv else R.layout.fragment_player

    var skipAnimator: ValueAnimator? = null
    var skipIndex = 0
    private var autoSkipJob: Job? = null

    /**
     * Timestamp the user declined by interacting with the player during its
     * countdown. Never auto-skip it again.
     */
    private var declinedTimestamp: VideoSkipStamp? = null

    private fun isAutoSkipEnabled(timestamp: VideoSkipStamp): Boolean {
        val ctx = context ?: return false
        val playerSettings = AppSettings(ctx).player

        if (!playerSettings.autoSkipEnabled.get()) return false

        // The user can select which skip types are automatically skipped
        return timestamp.timestamp.type in playerSettings.autoSkipTypes.get()
    }

    private fun getAutoSkipCountdownSeconds(): Int {
        val ctx = context ?: return DEFAULT_AUTO_SKIP_COUNTDOWN_SECONDS
        return AppSettings(ctx).player.autoSkipCountdown.get()
    }

    private fun cancelAutoSkipCountdown() {
        autoSkipJob?.cancel()
        autoSkipJob = null
    }

    private var hideSkipButtonRunnable: Runnable? = null

    private fun scheduleHideSkipButton(delayMs: Long) {
        cancelHideSkipButton()
        val runnable = Runnable {
            displayTimeStamp(false)
        }
        hideSkipButtonRunnable = runnable
        playerBinding?.skipChapterButton?.postDelayed(runnable, delayMs)
    }

    private fun cancelHideSkipButton() {
        hideSkipButtonRunnable?.let {
            playerBinding?.skipChapterButton?.removeCallbacks(it)
        }
        hideSkipButtonRunnable = null
    }

    /** Instantly hides the skip button and clears all state related to it */
    private fun resetSkipButton() {
        cancelHideSkipButton()
        cancelAutoSkipCountdown()
        shownTimestamp = null
        declinedTimestamp = null
        skipIndex++
        timestampShowState = false
        // Remove the listeners first, as cancel() would invoke onEnd and move the focus
        skipAnimator?.removeAllListeners()
        skipAnimator?.cancel()
        skipAnimator = null
        playerBinding?.skipChapterButton?.isVisible = false
    }

    private fun startAutoSkipCountdown(timestamp: VideoSkipStamp, currentIndex: Int): Boolean {
        cancelAutoSkipCountdown()
        if (!isAutoSkipEnabled(timestamp)) return false
        if (timestamp == declinedTimestamp) return false
        if (currentPlayerStatus == CSPlayerLoading.IsPaused) return false
        declinedTimestamp = null

        val countdownSeconds = getAutoSkipCountdownSeconds()
        autoSkipJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                yield()
                for (secondsRemaining in countdownSeconds downTo 1) {
                    if (skipIndex != currentIndex) return@launch
                    if (currentPlayerStatus == CSPlayerLoading.IsPaused) {
                        cancelAutoSkipCountdown()
                        declinedTimestamp = shownTimestamp
                        scheduleHideSkipButton(4000L)
                        return@launch
                    }

                    playerBinding?.skipChapterButton?.setText(
                        txt(
                            R.string.skip_chapter_countdown_format,
                            timestamp.uiText,
                            secondsRemaining
                        )
                    )
                    delay(1000.milliseconds)
                }

                if (skipIndex == currentIndex && currentPlayerStatus != CSPlayerLoading.IsPaused) {
                    player.handleEvent(CSPlayerEvent.SkipCurrentChapter)
                }

                if (skipIndex == currentIndex) {
                    displayTimeStamp(false)
                }
            } finally {
                // Restore the plain label no matter how the countdown ended
                // (fired, cancelled or replaced by a new timestamp)
                if (skipIndex == currentIndex && timestampShowState) {
                    playerBinding?.skipChapterButton?.setText(timestamp.uiText)
                }
            }
        }
        return true
    }

    override fun onPlayerInteraction() {
        // The user wants manual control: stop the countdown and decline
        // the currently shown timestamp if the countdown was active
        if (autoSkipJob?.isActive == true) {
            declinedTimestamp = shownTimestamp
            cancelAutoSkipCountdown()
            scheduleHideSkipButton(4000L)
        }
    }

    private fun displayTimeStamp(show: Boolean) {
        if (timestampShowState == show) return
        skipIndex++
        timestampShowState = show
        playerBinding?.skipChapterButton?.apply {
            val showWidth = 170.toPx
            val noShowWidth = 10.toPx
            //if((show && width == showWidth) || (!show && width == noShowWidth)) {
            //    return
            //}
            val to = if (show) showWidth else noShowWidth
            val from = if (!show) showWidth else noShowWidth

            skipAnimator?.cancel()
            isVisible = true

            /** Focus instantly to make the focus color appear instantly */
            if (show && !isShowing) {
                // Automatically request focus if the menu is not opened
                playerBinding?.skipChapterButton?.requestFocus()
            }

            // just in case
            val lay = layoutParams
            lay.width = from
            layoutParams = lay
            skipAnimator = ValueAnimator.ofInt(
                from, to
            ).apply {
                addListener(onEnd = {
                    if (!show) {
                        playerBinding?.skipChapterButton?.isVisible = false
                        if (!isShowing) {
                            // Automatically return focus to play pause
                            playerBinding?.playerPausePlay?.requestFocus()
                        }
                    }
                })
                addUpdateListener { valueAnimator ->
                    val value = valueAnimator.animatedValue as Int
                    val layoutParams: ViewGroup.LayoutParams = layoutParams
                    layoutParams.width = value
                    setLayoutParams(layoutParams)
                }
                duration = 500
                start()
            }
        }
    }

    override fun onTimestampSkipped(timestamp: VideoSkipStamp) {
        cancelHideSkipButton()
        cancelAutoSkipCountdown()
        displayTimeStamp(false)
        shownTimestamp = null
        declinedTimestamp = null
    }

    /** Timestamp currently shown on the skip button */
    private var shownTimestamp: VideoSkipStamp? = null

    override fun onTimestamp(timestamp: VideoSkipStamp?) {
        if (timestamp != null) {
            // The player re-invokes the current timestamp on seeks and
            // buffering transitions, so ignore it while the skip button is
            // already showing it, otherwise the countdown restarts endlessly
            if (timestamp == shownTimestamp && timestampShowState) return

            cancelHideSkipButton()
            shownTimestamp = timestamp
            playerBinding?.skipChapterButton?.setText(timestamp.uiText)
            displayTimeStamp(true)
            val currentIndex = skipIndex

            val started = startAutoSkipCountdown(timestamp, currentIndex)
            if (!started) {
                scheduleHideSkipButton(6000L)
            }
        } else {
            cancelHideSkipButton()
            shownTimestamp = null
            declinedTimestamp = null
            cancelAutoSkipCountdown()
            displayTimeStamp(false)
        }
    }

    override fun isThereEpisodes(): Boolean {
        // Checks if there is a second episode of type ResultEpisode
        // => There exists more than 1 episode, and they are all ResultEpisode
        return viewModel.state.generatorState?.allMeta?.getOrNull(1) as? ResultEpisode != null
    }

    override fun showEpisodesOverlay() {
        onPlayerInteraction()
        try {
            val ctx = context ?: return
            val episodes = (allMeta ?: emptyList()).filterIsInstance<ResultEpisode>()
            val currentIdx = viewModel.state.generatorState?.index ?: -1
            val options = episodes.mapIndexed { idx, ep ->
                val seasonLabel = ResultViewModel2.seasonToTxt(ep.seasonData, ep.seasonIndex)?.asStringNull(ctx)
                val progress = if (ep.duration > 0L) {
                    (ep.getDisplayPosition().toFloat() / ep.duration.toFloat()).coerceIn(0f, 1f)
                } else null
                EpisodeOverlayOption(
                    index = idx,
                    title = ep.name?.takeIf { it.isNotBlank() } ?: "${ctx.getString(R.string.episode)} ${ep.episode}",
                    subtitle = ep.description,
                    seasonLabel = seasonLabel,
                    progress = progress,
                    isCurrent = idx == currentIdx,
                )
            }
            activeDialogState.value = PlayerDialogState.Episodes(
                episodes = options,
                currentIndex = currentIdx,
                onSelectEpisode = { idx ->
                    activeDialogState.value = null
                    isShowingEpisodeOverlay = false
                    isNextEpisode = false
                    releasePlayer()
                    viewModel.loadThisEpisode(idx)
                },
                onDismiss = { toggleEpisodesOverlay(false) },
            )
        } catch (e: Exception) {
            logError(e)
        }
    }

    @MainThread
    fun releasePlayer() {
        player.release()
        resetSkipButton()
        lastRecordedPosition = 0L
        currentSelectedSubtitles = null
        currentSelectedLink = null
        isPlayerActive.set(false)
        binding?.overlayLoadingSkipButton?.isVisible = false
        binding?.playerLoadingOverlay?.isVisible = true
        viewModel.modifyState { setError(emptyList()) }
        uiReset()
    }

    fun exitPlayer() {
        playerHostView?.exitFullscreen()
        player.release()
        activity?.popCurrentPage()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("index", viewModel.episodeIndex)
        super.onSaveInstanceState(outState)
    }

    override fun onBindingCreated(binding: FragmentPlayerBinding, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[PlayerGeneratorViewModel::class.java]
        sync = ViewModelProvider(this)[SyncViewModel::class.java]

        val uuid = savedInstanceState?.getString("uuid") ?: arguments?.getString("uuid")
        val index = savedInstanceState?.getInt("index") ?: arguments?.getInt("index")
        val generator = generators[uuid]

        unwrapBundle(savedInstanceState)
        unwrapBundle(arguments)

        super.onBindingCreated(binding, savedInstanceState)

        // Avoid showing no links found
        if (generator == null || index == null) {
            exitPlayer()
            return
        }
        viewModel.attachGenerator(generator, index)

        context?.let { ctx ->
            val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
            showName = settingsManager.getBoolean(ctx.getString(R.string.show_name_key), true)
            showResolution =
                settingsManager.getBoolean(ctx.getString(R.string.show_resolution_key), true)
            showMediaInfo =
                settingsManager.getBoolean(ctx.getString(R.string.show_media_info_key), false)
            limitTitle = settingsManager.getInt(ctx.getString(R.string.prefer_title_limit_key), 0)
            updateForcedEncoding(ctx)
            viewModel.filterSubByLang =
                settingsManager.getBoolean(getString(R.string.filter_sub_lang_key), false)
            if (viewModel.filterSubByLang) {
                val langFromPrefMedia = settingsManager.getStringSet(
                    this.getString(R.string.provider_lang_key), mutableSetOf("en")
                )
                viewModel.langFilterList = langFromPrefMedia?.mapNotNull {
                    fromTagToEnglishLanguageName(it)?.lowercase() ?: return@mapNotNull null
                } ?: listOf()
            }

            // Set up TV clock visibility
            if (isLayout(TV)) {
                val showTvClock =
                    settingsManager.getBoolean(ctx.getString(R.string.tv_layout_clock_key), false)
                playerBinding?.playerVideoClock?.isVisible = showTvClock
            } else {
                playerBinding?.playerVideoClock?.isVisible = false
            }
        }

        unwrapBundle(savedInstanceState)
        unwrapBundle(arguments)

        sync.updateUserData()

        preferredAutoSelectSubtitles = getAutoSelectLanguageTagIETF()

        val selectedLink = currentSelectedLink
        if (selectedLink == null) {
            viewModel.loadLinks()
        } else {
            // Recreated view, so we need to recreate the
            loadLink(selectedLink, true)
        }

        binding.overlayLoadingSkipButton.setOnClickListener {
            // Mark as "success" early
            viewModel.modifyState {
                copy(loading = Resource.Success(Unit))
            }
        }

        binding.playerLoadingGoBack.setOnClickListener {
            exitPlayer()
        }

        playerBinding?.downloadHeader?.setOnClickListener {
            it?.isVisible = false
        }

        playerBinding?.downloadHeaderToggle?.setOnClickListener {
            playerBinding?.downloadHeader?.let {
                it.isVisible = !it.isVisible
            }
        }

        observe(viewModel.currentStamps) { (stamps, instance) ->
            if (instance != viewModel.state.instance) return@observe // Outdated observe
            player.addTimeStamps(stamps)
        }

        observe(viewModel.currentSubtitles) { (subtitles, instance) ->
            if (instance != viewModel.state.instance) return@observe // Outdated observe
            player.setActiveSubtitles(subtitles)

            // If the file is downloaded then do not select auto select the subtitles
            // Downloaded subtitles cannot be selected immediately after loading since
            // player.getCurrentPreferredSubtitle() cannot fetch data from non-loaded subtitles
            // Resulting in unselecting the downloaded subtitle
            if (subtitles.lastOrNull()?.origin != SubtitleOrigin.DOWNLOADED_FILE) {
                autoSelectSubtitles()
            }
        }
        observe(viewModel.loadingLinks) { (loading, instance) ->
            if (instance != viewModel.state.instance) return@observe // Outdated observe

            when (loading) {
                is Resource.Loading -> {
                    releasePlayer()
                }

                is Resource.Success -> {
                    // provider returned false
                    //if (it.value != true) {
                    //    showToast(activity, R.string.unexpected_error, Toast.LENGTH_SHORT)
                    //}
                    startPlayer()
                }

                is Resource.Failure -> {
                    showToast(loading.errorString, Toast.LENGTH_LONG)
                    startPlayer()
                }
            }
        }

        observe(viewModel.otherProvidersStatus) {
            val current = activeDialogState.value
            if (current is PlayerDialogState.SourcesAndSubs && current.showSources) {
                activeDialogState.value = buildSourcesDialogState?.invoke(currentQualityProfile) ?: current
            }
        }

        observe(viewModel.currentLinks) { (_, instance) ->
            if (instance != viewModel.state.instance) return@observe // Outdated observe
            val current = activeDialogState.value
            if (current is PlayerDialogState.SourcesAndSubs && current.showSources) {
                activeDialogState.value = buildSourcesDialogState?.invoke(currentQualityProfile) ?: current
            }

            val sortedLinks = viewModel.state.sortLinks(currentQualityProfile)
            val usableLinks = sortedLinks.count { link -> link.shouldUseLink }

            val turnVisible = usableLinks > 0 && viewModel.generator?.canSkipLoading == true
            val wasGone = binding.overlayLoadingSkipButton.isGone

            binding.overlayLoadingSkipButton.apply {
                isVisible = turnVisible

                if (usableLinks == 0) {
                    setText(R.string.skip_loading)
                } else {
                    @SuppressLint("SetTextI18n")
                    text = "${context.getString(R.string.skip_loading)} (${usableLinks})"
                }
            }

            safe {
                if (!isPlayerActive.get() && viewModel.state.links.any { link ->
                        getLinkPriority(currentQualityProfile, link.first) >=
                                QualityDataHelper.AUTO_SKIP_PRIORITY
                    }
                ) {
                    startPlayer()
                }
            }

            if (turnVisible && wasGone) {
                binding.overlayLoadingSkipButton.requestFocus()
            }
        }
    }
}

@Suppress("DEPRECATION")
inline fun <reified T : Serializable> Bundle.getSafeSerializable(key: String): T? =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) getSerializable(key) as? T else getSerializable(
        key,
        T::class.java
    )
