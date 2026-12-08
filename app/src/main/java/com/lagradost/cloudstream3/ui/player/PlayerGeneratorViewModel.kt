package com.lagradost.cloudstream3.ui.player

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.getAniListId
import com.lagradost.cloudstream3.LoadResponse.Companion.getImdbId
import com.lagradost.cloudstream3.LoadResponse.Companion.getMalId
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.mvvm.Resource
import com.lagradost.cloudstream3.mvvm.launchSafe
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.safeApiCall
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import com.lagradost.cloudstream3.ui.APIRepository
import com.lagradost.cloudstream3.ui.player.source_priority.ProfileSettings
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper
import com.lagradost.cloudstream3.ui.player.source_priority.QualityDataHelper.getLinkPriority
import com.lagradost.cloudstream3.ui.result.ResultEpisode
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.videoskip.SkipAPI
import com.lagradost.cloudstream3.utils.videoskip.VideoSkipStamp
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.annotations.Contract
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

typealias VideoLink = Pair<ExtractorLink?, ExtractorUri?>

data class GeneratorState(
    val meta: Any?,
    val nextMeta: Any?,
    val allMeta: List<*>?,
    val response: LoadResponse?,
    val index: Int,
    val id: Int?,
)

data class DisplayLink(
    val link: VideoLink,
    // If the link should be displayed and used by the player
    val shouldUseLink: Boolean,
    val priority: Int
)

/** Immutable state of all current links relevant to displaying the video */
// @MustUseReturnValues
// @Immutable
data class VideoState(
    val subtitles: PersistentSet<SubtitleData> = persistentSetOf(),
    val links: PersistentSet<VideoLink> = persistentSetOf(),
    val erroredLinks: PersistentSet<VideoLink> = persistentSetOf(),
    val stamps: PersistentList<VideoSkipStamp> = persistentListOf(),
    val loading: Resource<Unit> = Resource.Loading(),
    val generatorState: GeneratorState? = null,
    val instance: Int,
) {
    /**
     * This acts as a local cache for sorted links that are not copied over by the copy constructor.
     *
     * sortedBy is not exactly expensive, but each hasNextMirror does it again, so this alleviates unnecessary recomputation
     * */
    private val sortedLinks: ConcurrentHashMap<Int, List<DisplayLink>> = ConcurrentHashMap()

    /**
     * The cache is guaranteed to be up to date link-wise due to the immutable links.
     * However, hideNegativeSources and hideErrorSources could be updated, which requires clearing the cache.
     */
    fun clearSortedLinksCache() = sortedLinks.clear()

    private fun hasLinkErrored(link: VideoLink): Boolean {
        return erroredLinks.any { it == link }
    }

    private fun VideoLink.toDisplayLink(
        qualityProfile: Int,
        hideNegativeSources: Boolean,
        hideErrorSources: Boolean
    ): DisplayLink {
        val priority = getLinkPriority(qualityProfile, this.first)
        val shouldHideLink =
            (hideNegativeSources && priority < 0) || (hideErrorSources && hasLinkErrored(this))
        val displayLink = DisplayLink(this, !shouldHideLink, priority)

        return displayLink
    }

    // Modifying sortedLinks is not considered a "visible" side effect, and rerunning it does not change the result
    // It is by all standards, idempotent and by extension also pure as it has no "visible" side effect
    /** Returns .links in the sorted order according to the qualityProfile.
     * Use .links if order is not needed */
    @Contract(pure = true)
    fun sortLinks(qualityProfile: Int): List<DisplayLink> {
        sortedLinks[qualityProfile]?.let {
            return it
        }

        val hideNegativeSources =
            QualityDataHelper.getProfileSetting(qualityProfile, ProfileSettings.HideNegativeSources)
        val hideErrorSources =
            QualityDataHelper.getProfileSetting(qualityProfile, ProfileSettings.HideErrorSources)

        return links.map { link ->
            // negative because we want to sort highest quality first
            link.toDisplayLink(qualityProfile, hideNegativeSources, hideErrorSources)
        }.sortedBy {
            // negative because we want to sort highest quality first
            -it.priority
        }.also { value -> sortedLinks[qualityProfile] = value }
    }

    @Contract(pure = true)
    fun add(item: SubtitleData): VideoState = copy(subtitles = subtitles.add(item))

    @Contract(pure = true)
    fun add(item: VideoLink): VideoState = copy(links = links.add(item))

    @Contract(pure = true)
    fun add(item: VideoSkipStamp): VideoState = copy(stamps = stamps.add(item))

    @JvmName("addSubtitleData")
    @Contract(pure = true)
    fun add(items: Collection<SubtitleData>): VideoState = copy(subtitles = subtitles.addAll(items))

    @JvmName("addVideoLink")
    @Contract(pure = true)
    fun add(items: Collection<VideoLink>): VideoState = copy(links = links.addAll(items))

    @JvmName("addVideoSkipStamp")
    @Contract(pure = true)
    fun add(items: Collection<VideoSkipStamp>): VideoState = copy(stamps = stamps.addAll(items))

    @Contract(pure = true)
    fun set(item: SubtitleData): VideoState = copy(subtitles = persistentSetOf(item))

    @Contract(pure = true)
    fun set(item: VideoLink): VideoState = copy(links = persistentSetOf(item))

    @Contract(pure = true)
    fun set(item: VideoSkipStamp): VideoState = copy(stamps = persistentListOf(item))

    @JvmName("setSubtitleData")
    @Contract(pure = true)
    fun set(items: Collection<SubtitleData>): VideoState = copy(subtitles = items.toPersistentSet())

    @JvmName("setVideoLink")
    @Contract(pure = true)
    fun set(items: Collection<VideoLink>): VideoState = copy(links = items.toPersistentSet())

    @JvmName("setVideoSkipStamp")
    @Contract(pure = true)
    fun set(items: Collection<VideoSkipStamp>): VideoState = copy(stamps = items.toPersistentList())

    @Contract(pure = true)
    fun addError(item: VideoLink): VideoState = copy(erroredLinks = erroredLinks.add(item))

    @Contract(pure = true)
    fun setError(items: Collection<VideoLink>): VideoState = copy(erroredLinks = items.toPersistentSet())
}

data class VideoLive<T>(
    val value: T,
    val instance: Int,
)

class PlayerGeneratorViewModel : ViewModel() {
    companion object {
        const val TAG = "PlayViewGen"
    }

    @Volatile
    var generator: VideoGenerator<*>? = null

    @Volatile
    var episodeIndex: Int = 0

    /**
     * The state of the video player, only modify it by modifyState to make sure observe is called,
     * and avoid concurrency issues.
     *
     * This value can be used without Synchronized or locking when reading, as all fields are immutable.
     * */
    @Volatile
    var state = VideoState(instance = 0)
        private set

    private val _currentLinks = MutableLiveData<VideoLive<Set<VideoLink>>>(null)
    val currentLinks: LiveData<VideoLive<Set<VideoLink>>> = _currentLinks

    private val _currentSubtitles = MutableLiveData<VideoLive<Set<SubtitleData>>>(null)
    val currentSubtitles: LiveData<VideoLive<Set<SubtitleData>>> = _currentSubtitles

    private val _loadingLinks = MutableLiveData<VideoLive<Resource<Unit>>>()
    val loadingLinks: LiveData<VideoLive<Resource<Unit>>> = _loadingLinks

    private val _currentStamps = MutableLiveData<VideoLive<List<VideoSkipStamp>>>(null)
    val currentStamps: LiveData<VideoLive<List<VideoSkipStamp>>> = _currentStamps

    private val _otherProvidersStatus = MutableLiveData<Pair<Boolean, String?>>(false to null)
    val otherProvidersStatus: LiveData<Pair<Boolean, String?>> = _otherProvidersStatus

    private var otherProvidersJob: Job? = null
    private val linkProviderMap = ConcurrentHashMap<String, String>()

    fun getProviderNameForLink(link: ExtractorLink?): String? {
        if (link == null) return null
        return linkProviderMap[link.url] ?: link.source.takeIf { it.isNotBlank() }
    }

    /**
     * Modifies the `state` variable safely, and with the correct observe behavior.
     *
     * Synchronized to avoid concurrency issues, and make this operation atomic.
     * Otherwise, one update may be lost if they are done in parallel.
     * */
    @Synchronized
    fun modifyState(op: VideoState.() -> VideoState) {
        val oldState = state
        state = op.invoke(oldState)

        /** New instance, always push state */
        if (state.instance != oldState.instance) {
            _currentSubtitles.postValue(VideoLive(state.subtitles, state.instance))
            _currentStamps.postValue(VideoLive(state.stamps, state.instance))
            _currentLinks.postValue(VideoLive(state.links, state.instance))
            _loadingLinks.postValue(VideoLive(state.loading, state.instance))
            return
        }

        /**
         * Only post the changed values, this makes sure we do not invoke the "observe"
         *
         * We do this by "Referential equality" https://kotlinlang.org/docs/equality.html#referential-equality
         * to avoid comparing the entire set or list as "Persistent" classes will hold the same reference if they are unchanged.
         * */
        if (state.links !== oldState.links)
            _currentLinks.postValue(VideoLive(state.links, state.instance))
        if (state.stamps !== oldState.stamps)
            _currentStamps.postValue(VideoLive(state.stamps, state.instance))
        if (state.subtitles !== oldState.subtitles)
            _currentSubtitles.postValue(VideoLive(state.subtitles, state.instance))

        /** Normal equality here as it is not a collection */
        if (state.loading != oldState.loading)
            _loadingLinks.postValue(VideoLive(state.loading, state.instance))
    }

    private val _currentSubtitleYear = MutableLiveData<Int?>(null)
    val currentSubtitleYear: LiveData<Int?> = _currentSubtitleYear

    /**
     * Save the Episode ID to prevent starting multiple link loading Jobs when preloading links.
     */
    private var currentLoadingEpisodeId: Int? = null

    var forceClearCache = false

    fun setSubtitleYear(year: Int?) {
        _currentSubtitleYear.postValue(year)
    }

    fun loadLinksPrev() {
        Log.i(TAG, "loadLinksPrev")
        val newEpisodeIndex = episodeIndex
        if (generator?.hasPrev(newEpisodeIndex) == true) {
            episodeIndex = newEpisodeIndex - 1
            loadLinks()
        }
    }

    fun loadLinksNext() {
        Log.i(TAG, "loadLinksNext")
        val newEpisodeIndex = episodeIndex
        if (generator?.hasNext(newEpisodeIndex) == true) {
            episodeIndex = newEpisodeIndex + 1
            loadLinks()
        }
    }

    fun hasNextEpisode(): Boolean? {
        return generator?.hasNext(episodeIndex)
    }

    fun hasPrevEpisode(): Boolean? {
        return generator?.hasPrev(episodeIndex)
    }

    fun preLoadNextLinks() {
        val id = generator?.getId(episodeIndex)
        // Do not preload if already loading
        if (id == currentLoadingEpisodeId) return

        Log.i(TAG, "preLoadNextLinks")
        currentJob?.cancel()
        currentLoadingEpisodeId = id

        currentJob = viewModelScope.launch {
            try {
                if (generator?.hasCache == true && generator?.hasNext(episodeIndex) == true) {
                    safeApiCall {
                        generator?.generateLinks(
                            sourceTypes = LOADTYPE_INAPP,
                            clearCache = false,
                            isCasting = false,
                            callback = {},
                            subtitleCallback = {},
                            offset = episodeIndex + 1
                        )
                    }
                }
            } catch (t: Throwable) {
                logError(t)
            } finally {
                if (currentLoadingEpisodeId == id) {
                    currentLoadingEpisodeId = null
                }
            }
        }
    }

    fun loadThisEpisode(index: Int) {
        episodeIndex = index
        loadLinks()
    }

    fun attachGenerator(newGenerator: VideoGenerator<*>, index: Int) {
        Log.i(TAG, "attachGenerator with generator=$newGenerator and index=$index")
        generator = newGenerator
        episodeIndex = index
    }

    /**
     * If duplicate nothing will happen
     * */
    fun addSubtitles(file: Set<SubtitleData>) {
        val validFile = file.filter(::isValidSubtitle)
        if (validFile.isNotEmpty())
            modifyState {
                add(validFile)
            }
    }

    private var currentJob: Job? = null
    private var currentStampJob: Job? = null

    fun loadStamps(duration: Long) {
        currentStampJob = ioSafe {
            val genState = state.generatorState ?: return@ioSafe
            val meta = genState.meta
            val page = genState.response
            val id = genState.id
            if (page == null || meta !is ResultEpisode) {
                return@ioSafe
            }
            val stamps = SkipAPI.videoStamps(
                page,
                meta,
                duration,
                hasNextEpisode() ?: false
            )

            /** Avoid adding stamps to the wrong video */
            modifyState {
                if (id != this.generatorState?.id) {
                    this
                } else {
                    set(stamps)
                }
            }
        }
    }

    var langFilterList = listOf<String>()
    var filterSubByLang = false

    fun isValidSubtitle(subtitle: SubtitleData): Boolean {
        if (langFilterList.isEmpty() || !filterSubByLang) {
            return true
        }

        /** Only filter out subtitles fetched online */
        if (subtitle.origin != SubtitleOrigin.URL) {
            return true
        }

        return langFilterList.any { lang ->
            subtitle.originalName.contains(lang, ignoreCase = true)
        }
    }

    fun loadLinks(sourceTypes: Set<ExtractorLinkType> = LOADTYPE_INAPP) {
        Log.i(TAG, "loadLinks with generator=$generator and index=$episodeIndex")
        currentJob?.cancel()
        otherProvidersJob?.cancel()
        linkProviderMap.clear()
        _otherProvidersStatus.postValue(false to null)
        val index = episodeIndex

        // Clear old data and reset the state
        modifyState {
            VideoState(
                loading = Resource.Loading(),
                generatorState = generator?.let { gen ->
                    GeneratorState(
                        meta = gen.videos.getOrNull(index),
                        nextMeta = gen.videos.getOrNull(index + 1),
                        id = gen.getId(index),
                        response = (gen as? RepoLinkGenerator)?.page,
                        index = index,
                        allMeta = gen.videos
                    )
                },
                instance = instance + 1
            )
        }

        currentJob = viewModelScope.launchSafe {
            // Load more data
            val loadingState = safeApiCall {
                generator?.generateLinks(
                    sourceTypes = sourceTypes,
                    clearCache = forceClearCache,
                    callback = { link ->
                        if (isActive)
                            modifyState {
                                add(link)
                            }
                    },
                    isCasting = false,
                    offset = index,
                    subtitleCallback = { link ->
                        if (isActive && isValidSubtitle(link))
                            modifyState {
                                add(link)
                            }
                    })
                Unit
            }

            if (!isActive) {
                return@launchSafe
            }

            /** Only mark as success if we have not skipped loading */
            modifyState {
                if (!isActive) {
                    this
                } else {
                    when (loading) {
                        is Resource.Loading -> copy(loading = loadingState)
                        else -> this
                    }
                }
            }
        }
    }

    fun loadOtherProviderSources() {
        val genState = state.generatorState ?: return
        val response = genState.response
        val meta = genState.meta as? ResultEpisode
        val currentApiName = meta?.apiName ?: response?.apiName
        val title = response?.name ?: meta?.name ?: return
        val tvType = response?.type ?: meta?.tvType
        val targetYear = response?.year
        val targetSeason = meta?.season
        val targetEpisode = meta?.episode

        val imdbId = response?.getImdbId()
        val malId = response?.getMalId()?.toString()
        val aniListId = response?.getAniListId()?.toString()

        val candidates = synchronized(APIHolder.apis) { APIHolder.apis.toList() }
            .filter { api ->
                api.name != currentApiName &&
                    api.name != "None" &&
                    api.name != "Random" &&
                    (tvType == null || api.supportedTypes.contains(tvType))
            }
            .sortedByDescending { api ->
                val hasMatchingSync =
                    (imdbId != null && SyncIdName.Imdb in api.supportedSyncNames) ||
                        (malId != null && SyncIdName.MyAnimeList in api.supportedSyncNames) ||
                        (aniListId != null && SyncIdName.Anilist in api.supportedSyncNames)
                if (hasMatchingSync) 1 else 0
            }
            .take(8)

        if (candidates.isEmpty()) {
            _otherProvidersStatus.postValue(false to "No compatible providers available")
            return
        }

        otherProvidersJob?.cancel()
        _otherProvidersStatus.postValue(true to "Checking ${candidates.size} providers…")

        otherProvidersJob = viewModelScope.launchSafe {
            val addedLinks = AtomicInteger(0)
            val matchedProviders = AtomicInteger(0)
            val semaphore = Semaphore(4)

            withContext(Dispatchers.IO) {
                coroutineScope {
                    candidates.map { otherApi ->
                        async {
                            semaphore.withPermit {
                                withTimeoutOrNull(12_000L) {
                                    runCatching {
                                        val repo = APIRepository(otherApi)

                                        // 1. Try direct Sync ID lookup first (Nuvio-style)
                                        var targetUrl: String? = null
                                        if (imdbId != null && SyncIdName.Imdb in otherApi.supportedSyncNames) {
                                            targetUrl = otherApi.getLoadUrl(SyncIdName.Imdb, imdbId)
                                        }
                                        if (targetUrl == null && malId != null && SyncIdName.MyAnimeList in otherApi.supportedSyncNames) {
                                            targetUrl = otherApi.getLoadUrl(SyncIdName.MyAnimeList, malId)
                                        }
                                        if (targetUrl == null && aniListId != null && SyncIdName.Anilist in otherApi.supportedSyncNames) {
                                            targetUrl = otherApi.getLoadUrl(SyncIdName.Anilist, aniListId)
                                        }
                                        val usedSyncId = targetUrl != null

                                        // 2. Fallback to title search when Sync ID isn't supported
                                        if (targetUrl == null) {
                                            val searchRes = repo.search(title, 1)
                                            if (searchRes is Resource.Success) {
                                                targetUrl = pickBestMatch(
                                                    results = searchRes.value.items,
                                                    title = title,
                                                    tvType = tvType,
                                                    year = targetYear,
                                                )?.url
                                            }
                                        }
                                        val resolvedUrl = targetUrl ?: return@runCatching

                                        // 3. Load detail & resolve movie or matching episode dataUrl
                                        val loadRes = repo.load(resolvedUrl) as? Resource.Success ?: return@runCatching
                                        val loaded = loadRes.value
                                        val dataUrl: String? = when (loaded) {
                                            is MovieLoadResponse -> loaded.dataUrl
                                            is TvSeriesLoadResponse -> {
                                                loaded.episodes.firstOrNull { ep ->
                                                    (targetSeason == null || ep.season == null || ep.season == targetSeason) &&
                                                        (targetEpisode == null || ep.episode == targetEpisode)
                                                }?.data
                                            }
                                            is AnimeLoadResponse -> {
                                                val epList = loaded.episodes[DubStatus.Subbed]?.takeIf { it.isNotEmpty() }
                                                    ?: loaded.episodes.values.firstOrNull { it.isNotEmpty() }
                                                epList?.firstOrNull { ep ->
                                                    targetEpisode == null || ep.episode == targetEpisode
                                                }?.data
                                            }
                                            else -> null
                                        }
                                        if (dataUrl.isNullOrBlank()) return@runCatching

                                        // 4. Extract links & stream directly into VideoState.links
                                        var providerCounted = false
                                        repo.loadLinks(
                                            data = dataUrl,
                                            isCasting = false,
                                            subtitleCallback = { file ->
                                                val sub = PlayerSubtitleHelper.getSubtitleData(file)
                                                if (isActive && isValidSubtitle(sub)) {
                                                    modifyState { add(sub) }
                                                }
                                            },
                                            callback = { link ->
                                                if (isActive && link.url.isNotBlank()) {
                                                    if (!providerCounted) {
                                                        providerCounted = true
                                                        matchedProviders.incrementAndGet()
                                                    }
                                                    addedLinks.incrementAndGet()
                                                    Log.i(
                                                        TAG,
                                                        "CrossProvider[${otherApi.name}] (${if (usedSyncId) "ID" else "Search"}): ${link.name} (${link.quality})"
                                                    )
                                                    linkProviderMap[link.url] = otherApi.name
                                                    modifyState { add(link to null) }
                                                }
                                            },
                                        )
                                    }.onFailure { err ->
                                        Log.w(TAG, "CrossProvider[${otherApi.name}] failed: ${err.message}")
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }
            }

            val totalAdded = addedLinks.get()
            val totalProviders = matchedProviders.get()
            val summary = if (totalAdded > 0) {
                "Added $totalAdded sources from $totalProviders providers"
            } else {
                "No extra sources found across ${candidates.size} providers"
            }
            _otherProvidersStatus.postValue(false to summary)
        }
    }

    private fun pickBestMatch(
        results: List<SearchResponse>,
        title: String,
        tvType: TvType?,
        year: Int?,
    ): SearchResponse? {
        if (results.isEmpty()) return null
        val normTarget = title.lowercase().replace(Regex("[^a-z0-9]"), "")
        return results.maxByOrNull { item ->
            var score = 0
            val normItem = item.name.lowercase().replace(Regex("[^a-z0-9]"), "")
            if (normItem == normTarget) score += 100
            else if (normItem.contains(normTarget) || normTarget.contains(normItem)) score += 40
            if (tvType != null && item.type == tvType) score += 25
            if (year != null && item is com.lagradost.cloudstream3.SearchResponse) {
                // Prefer same type/exact match
            }
            score
        }?.takeIf { best ->
            val normItem = best.name.lowercase().replace(Regex("[^a-z0-9]"), "")
            normItem == normTarget || normItem.contains(normTarget) || normTarget.contains(normItem)
        }
    }
}