package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.ExoPlayer
import com.example.audio.DjDeckAudioProcessor
import com.example.audio.DualDeckAudioEngine
import com.example.data.LocalMusicRepository
import com.example.data.LocalVideoRepository
import com.example.data.MusicCatalogRepository
import com.example.data.SavedScreenRepository
import com.example.data.TrackDownloader
import com.example.data.YouTubeSearchRepository
import com.example.data.YouTubeStreamResolver
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.DeckVideoState
import com.example.model.FxType
import com.example.model.GRAPHIC_EQ_14_PRESETS
import com.example.model.LOOP_BEAT_OPTIONS
import com.example.model.LocalAudioTrack
import com.example.model.LocalVideoItem
import com.example.model.MASTER_EQ_PRESETS
import com.example.model.MasterDspState
import com.example.model.MasterEqPreset
import com.example.model.MediaPickerTab
import com.example.model.MixerSkin
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.model.PadAction
import com.example.model.PermissionState
import com.example.model.RemoteCatalogTrack
import com.example.model.SavedScreenItem
import com.example.model.YouTubePlaybackTier
import com.example.model.YouTubeSearchResult
import com.example.model.buildSeededWaveformShape
import com.example.model.formatFileSize
import com.example.model.formatTimeMs
import com.example.ui.components.DeckWebDspState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

class MixerViewModel(application: Application) : AndroidViewModel(application) {

    private val musicRepository = LocalMusicRepository(application.applicationContext)
    private val localVideoRepository = LocalVideoRepository(application.applicationContext)
    private val youTubeSearchRepository = YouTubeSearchRepository()
    private val youTubeStreamResolver = YouTubeStreamResolver()
    private val catalogRepository = MusicCatalogRepository(application.applicationContext)
    private val trackDownloader = TrackDownloader(application.applicationContext)
    private val screenRepository = SavedScreenRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MixerUiState())
    val uiState: StateFlow<MixerUiState> = _uiState.asStateFlow()

    private val _webSeekEvents = MutableSharedFlow<Pair<DeckId, Long>>(extraBufferCapacity = 16)
    val webSeekEvents: SharedFlow<Pair<DeckId, Long>> = _webSeekEvents.asSharedFlow()

    val screensRootCanonicalPath: String
        get() = screenRepository.screensRootCanonicalPath()

    private val audioEngine: DualDeckAudioEngine = DualDeckAudioEngine(
        appContext = application.applicationContext,
        onDeckEnded = { deckId ->
            updateDeck(deckId) {
                it.copy(isPlaying = false, positionMs = 0L, isLoopActive = false, vuLevel = 0f)
            }
        },
        onPlaybackError = { deckId, message ->
            val currentDeck = deckStateFor(deckId)
            val ytId = currentDeck.videoState?.youtubeVideoId
            if (currentDeck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
                currentDeck.videoState?.playbackTier == YouTubePlaybackTier.EXO_STREAM &&
                !ytId.isNullOrBlank()
            ) {
                youTubeStreamResolver.invalidateCache(ytId)
                audioEngine.pauseDeck(deckId)
                updateDeck(deckId) { deck ->
                    deck.copy(
                        isPlaying = true,
                        vuLevel = 0f,
                        vuPeak = 0f,
                        videoState = deck.videoState?.copy(
                            playbackTier = YouTubePlaybackTier.MOBILE_WEB,
                            resolvedVideoUrl = null,
                            resolvedAudioUrl = null
                        )
                    )
                }
                postStatus("Deck ${deckId.name} · Switched to Web Player")
            } else {
                updateDeck(deckId) { it.copy(isPlaying = false, vuLevel = 0f) }
                postStatus("Deck ${deckId.name}: $message")
            }
        }
    )

    private val tapTimestamps = ArrayDeque<Long>(6)
    private var beatAccumulatorMs = 0.0
    private var lastTickRealtimeMs = SystemClock.elapsedRealtime()
    private var hasCompletedInitialScan = false
    private var statusJob: Job? = null
    private var telemetryTickerJob: Job? = null
    private var catalogJob: Job? = null
    private var localVideoScanJob: Job? = null
    private var youtubeSearchJob: Job? = null
    private var ytResolveJobA: Job? = null
    private var ytResolveJobB: Job? = null
    private var waveformJobA: Job? = null
    private var waveformJobB: Job? = null

    init {
        applyCurrentMixGains()

        viewModelScope.launch {
            val screens = screenRepository.loadScreens()
            _uiState.update { it.copy(savedScreens = screens) }
        }

        viewModelScope.launch {
            trackDownloader.downloadStates.collect { states ->
                _uiState.update { it.copy(downloadStates = states) }
            }
        }

        viewModelScope.launch {
            val cachedCatalog = catalogRepository.loadCachedOnly()
            if (cachedCatalog.isNotEmpty()) {
                _uiState.update { it.copy(remoteCatalogTracks = cachedCatalog) }
                trackDownloader.syncDownloadStates(cachedCatalog)
            }
            loadOnlineCatalog(forceRefresh = false)
        }

        viewModelScope.launch {
            musicRepository.masterDspFlow.collect { dsp ->
                _uiState.update { it.copy(masterDsp = dsp) }
                val snap = _uiState.value
                audioEngine.applyDeckDsp(snap.deckA, dsp)
                audioEngine.applyDeckDsp(snap.deckB, dsp)
            }
        }

        startTelemetryTicker()
    }

    private fun startTelemetryTicker() {
        telemetryTickerJob?.cancel()
        lastTickRealtimeMs = SystemClock.elapsedRealtime()
        telemetryTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                if (_uiState.value.activeScreen != null) continue
                val now = SystemClock.elapsedRealtime()
                val dtMs = (now - lastTickRealtimeMs).coerceIn(0L, 250L)
                lastTickRealtimeMs = now

                val current = _uiState.value
                val isWebYtA = current.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
                    current.deckA.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
                val isWebYtB = current.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
                    current.deckB.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM

                if (!isWebYtA) {
                    audioEngine.enforceLoop(
                        DeckId.A,
                        current.deckA.isLoopActive,
                        current.deckA.loopStartMs,
                        current.deckA.loopEndMs
                    )
                }
                if (!isWebYtB) {
                    audioEngine.enforceLoop(
                        DeckId.B,
                        current.deckB.isLoopActive,
                        current.deckB.loopStartMs,
                        current.deckB.loopEndMs
                    )
                }

                val snapA = if (isWebYtA) null else audioEngine.readDeckSnapshot(DeckId.A)
                val snapB = if (isWebYtB) null else audioEngine.readDeckSnapshot(DeckId.B)

                val webVuA = if (isWebYtA) computeWebDeckVu(current.deckA, effectiveYoutubeVolume(DeckId.A)) else null
                val webVuB = if (isWebYtB) computeWebDeckVu(current.deckB, effectiveYoutubeVolume(DeckId.B)) else null

                val anyPlaying = (if (isWebYtA) current.deckA.isPlaying else snapA?.isPlaying == true) ||
                    (if (isWebYtB) current.deckB.isPlaying else snapB?.isPlaying == true)
                val nextBeatStep = if (anyPlaying) {
                    val beatDurationMs = 60_000.0 / current.masterBpm.coerceIn(60f, 200f)
                    beatAccumulatorMs += dtMs
                    if (beatAccumulatorMs >= beatDurationMs) {
                        val steps = (beatAccumulatorMs / beatDurationMs).toInt()
                        beatAccumulatorMs %= beatDurationMs
                        (current.beatStep + steps) % 4
                    } else {
                        current.beatStep
                    }
                } else {
                    current.beatStep
                }

                val changedA = if (snapA != null) {
                    snapA.isPlaying != current.deckA.isPlaying ||
                        (!current.deckA.isScratching && snapA.positionMs != current.deckA.positionMs) ||
                        (snapA.durationMs > 0L && snapA.durationMs != current.deckA.durationMs) ||
                        snapA.vuLevel != current.deckA.vuLevel ||
                        snapA.vuPeak != current.deckA.vuPeak
                } else {
                    webVuA != null && (webVuA.first != current.deckA.vuLevel || webVuA.second != current.deckA.vuPeak)
                }

                val changedB = if (snapB != null) {
                    snapB.isPlaying != current.deckB.isPlaying ||
                        (!current.deckB.isScratching && snapB.positionMs != current.deckB.positionMs) ||
                        (snapB.durationMs > 0L && snapB.durationMs != current.deckB.durationMs) ||
                        snapB.vuLevel != current.deckB.vuLevel ||
                        snapB.vuPeak != current.deckB.vuPeak
                } else {
                    webVuB != null && (webVuB.first != current.deckB.vuLevel || webVuB.second != current.deckB.vuPeak)
                }

                if (changedA || changedB || nextBeatStep != current.beatStep) {
                    _uiState.update { state ->
                        state.copy(
                            beatStep = nextBeatStep,
                            deckA = if (snapA != null && (state.deckA.mediaMode != DeckMediaMode.YOUTUBE_VIDEO ||
                                    state.deckA.videoState?.playbackTier == YouTubePlaybackTier.EXO_STREAM)
                            ) {
                                state.deckA.copy(
                                    isPlaying = if (state.deckA.isScratching) state.deckA.isPlaying else snapA.isPlaying,
                                    positionMs = if (state.deckA.isScratching) state.deckA.positionMs else snapA.positionMs,
                                    durationMs = if (snapA.durationMs > 0L) snapA.durationMs else state.deckA.durationMs,
                                    vuLevel = snapA.vuLevel,
                                    vuPeak = snapA.vuPeak
                                )
                            } else if (webVuA != null && state.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) {
                                state.deckA.copy(vuLevel = webVuA.first, vuPeak = webVuA.second)
                            } else {
                                state.deckA
                            },
                            deckB = if (snapB != null && (state.deckB.mediaMode != DeckMediaMode.YOUTUBE_VIDEO ||
                                    state.deckB.videoState?.playbackTier == YouTubePlaybackTier.EXO_STREAM)
                            ) {
                                state.deckB.copy(
                                    isPlaying = if (state.deckB.isScratching) state.deckB.isPlaying else snapB.isPlaying,
                                    positionMs = if (state.deckB.isScratching) state.deckB.positionMs else snapB.positionMs,
                                    durationMs = if (snapB.durationMs > 0L) snapB.durationMs else state.deckB.durationMs,
                                    vuLevel = snapB.vuLevel,
                                    vuPeak = snapB.vuPeak
                                )
                            } else if (webVuB != null && state.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) {
                                state.deckB.copy(vuLevel = webVuB.first, vuPeak = webVuB.second)
                            } else {
                                state.deckB
                            }
                        )
                    }
                }
            }
        }
    }

    private fun computeWebDeckVu(deck: DeckUiState, gain: Float): Pair<Float, Float> {
        if (!deck.isPlaying || deck.videoState?.playbackTier != YouTubePlaybackTier.MOBILE_WEB || gain <= 0.005f) {
            val decayedLevel = (deck.vuLevel * 0.72f).let { if (it < 0.01f) 0f else it }
            val decayedPeak = (deck.vuPeak - 0.03f).coerceAtLeast(decayedLevel)
            return decayedLevel to decayedPeak
        }
        val waveform = deck.track?.waveform.orEmpty()
        val rawSample = if (waveform.isNotEmpty()) {
            val frac = if (deck.durationMs > 0L) {
                (deck.positionMs.toFloat() / deck.durationMs.toFloat()).coerceIn(0f, 0.999f)
            } else {
                ((SystemClock.elapsedRealtime() % 4_000L) / 4_000f).coerceIn(0f, 0.999f)
            }
            val idx = (frac * waveform.size).toInt().coerceIn(0, waveform.lastIndex)
            waveform[idx]
        } else {
            0.55f
        }
        val target = (rawSample * gain * 0.95f).coerceIn(0f, 1f)
        val smoothed = (deck.vuLevel * 0.42f + target * 0.58f).coerceIn(0f, 1f)
        val peak = max(smoothed, (deck.vuPeak - 0.02f).coerceAtLeast(0f))
        return smoothed to peak
    }

    fun onPermissionsUpdated(hasAudio: Boolean, hasRecord: Boolean) {
        val prev = _uiState.value.permissions
        _uiState.update {
            it.copy(permissions = PermissionState(hasAudioPermission = hasAudio, hasRecordPermission = hasRecord))
        }
        audioEngine.onRecordPermissionUpdated(hasRecord)
        if (hasAudio && (!hasCompletedInitialScan || !prev.hasAudioPermission)) {
            refreshLocalLibrary(autoCueEmptyDecks = true)
        }
    }

    fun refreshLocalLibrary(autoCueEmptyDecks: Boolean = false) {
        if (!_uiState.value.permissions.hasAudioPermission) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningTracks = true) }
            val scanned = musicRepository.scanDeviceAudio()
            hasCompletedInitialScan = true
            _uiState.update { state ->
                // Preserve any SAF-picked songs that were added manually outside MediaStore scan
                val scannedUris = scanned.mapTo(HashSet()) { it.uriString }
                val pickedExtras = state.localTracks.filter { it.id < 0L && it.uriString !in scannedUris }
                state.copy(
                    localTracks = pickedExtras + scanned,
                    isScanningTracks = false
                )
            }
            if (autoCueEmptyDecks) {
                val tracks = _uiState.value.localTracks
                if (tracks.isNotEmpty()) {
                    if (_uiState.value.deckA.track == null) {
                        loadTrackOnDeck(DeckId.A, tracks[0], autoPlay = false, explicitIndex = 0, showToast = false)
                    }
                    if (_uiState.value.deckB.track == null) {
                        val bIndex = if (tracks.size > 1) 1 else 0
                        loadTrackOnDeck(DeckId.B, tracks[bIndex], autoPlay = false, explicitIndex = bIndex, showToast = false)
                    }
                }
            }
        }
    }

    fun loadOnlineCatalog(forceRefresh: Boolean = false) {
        if (catalogJob?.isActive == true && !forceRefresh) return
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, catalogError = null) }
            catalogRepository.fetchCatalog(forceRefresh = forceRefresh)
                .onSuccess { tracks ->
                    _uiState.update {
                        it.copy(
                            remoteCatalogTracks = tracks,
                            isLoadingCatalog = false,
                            catalogError = null
                        )
                    }
                    trackDownloader.syncDownloadStates(tracks)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingCatalog = false,
                            catalogError = err.localizedMessage ?: "Failed to load online catalog"
                        )
                    }
                }
        }
    }

    fun selectLibraryTab(tab: MusicSourceTab) {
        _uiState.update { it.copy(selectedLibraryTab = tab) }
        if (tab == MusicSourceTab.ONLINE_CATALOG &&
            _uiState.value.remoteCatalogTracks.isEmpty() &&
            !_uiState.value.isLoadingCatalog
        ) {
            loadOnlineCatalog(forceRefresh = false)
        }
    }

    fun loadCatalogTrackOnDeck(
        deckId: DeckId,
        remoteTrack: RemoteCatalogTrack,
        autoPlay: Boolean = false,
        showToast: Boolean = true
    ) {
        val playable = trackDownloader.toPlayableTrack(remoteTrack)
        val idx = _uiState.value.remoteCatalogTracks.indexOfFirst { it.id == remoteTrack.id }
        loadTrackOnDeck(
            deckId = deckId,
            track = playable,
            autoPlay = autoPlay,
            explicitIndex = idx,
            showToast = showToast
        )
    }

    fun downloadCatalogTrack(remoteTrack: RemoteCatalogTrack) {
        if (trackDownloader.isTrackDownloaded(remoteTrack)) {
            viewModelScope.launch {
                trackDownloader.syncDownloadStates(_uiState.value.remoteCatalogTracks)
            }
            postStatus("${remoteTrack.title} already downloaded")
            return
        }
        viewModelScope.launch {
            trackDownloader.downloadTrack(remoteTrack)
                .onSuccess { done ->
                    postStatus("Downloaded ${remoteTrack.title}")
                    val offlineUri = Uri.fromFile(java.io.File(done.localFilePath)).toString()
                    listOf(DeckId.A, DeckId.B).forEach { deckId ->
                        val deck = deckStateFor(deckId)
                        if (deck.track?.remoteCatalogId == remoteTrack.id) {
                            val updatedTrack = deck.track.copy(
                                isDownloadedOffline = true,
                                fileSizeBytes = done.fileSizeBytes,
                                uriString = if (!deck.isPlaying) offlineUri else deck.track.uriString
                            )
                            updateDeck(deckId) { it.copy(track = updatedTrack) }
                            if (!deck.isPlaying) {
                                audioEngine.loadTrack(deckId, updatedTrack, autoPlay = false)
                            }
                        }
                    }
                }
                .onFailure { err ->
                    postStatus(err.localizedMessage ?: "Download failed")
                }
        }
    }

    fun loadTrackOnDeck(
        deckId: DeckId,
        track: LocalAudioTrack,
        autoPlay: Boolean = false,
        explicitIndex: Int? = null,
        showToast: Boolean = true
    ) {
        cancelYouTubeResolve(deckId)
        val stateBefore = _uiState.value
        val sourceTab = if (track.isRemote) MusicSourceTab.ONLINE_CATALOG else MusicSourceTab.PHONE_MUSIC
        val resolvedIndex = explicitIndex ?: if (track.isRemote) {
            stateBefore.remoteCatalogTracks.indexOfFirst { it.id == track.remoteCatalogId }
        } else {
            stateBefore.localTracks.indexOfFirst { it.uriString == track.uriString }
        }
        audioEngine.loadTrack(deckId, track, autoPlay)

        updateDeck(deckId) {
            it.copy(
                track = track,
                trackIndex = resolvedIndex,
                sourceTab = sourceTab,
                mediaMode = DeckMediaMode.AUDIO,
                videoState = null,
                isVideoViewportVisible = false,
                isPlaying = autoPlay,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(0L),
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                vuLevel = 0f,
                vuPeak = 0f
            )
        }

        val state = _uiState.value
        val updatedDeck = if (deckId == DeckId.A) state.deckA else state.deckB
        applyTempoForDeck(updatedDeck, state.masterBpm, state.keyLockEnabled)
        applyCurrentMixGains()
        audioEngine.applyDeckDsp(updatedDeck, state.masterDsp)

        if (showToast) {
            val modeLabel = when {
                track.isRemote && track.isDownloadedOffline -> "Offline"
                track.isRemote -> "Stream"
                else -> "Local"
            }
            postStatus("Deck ${deckId.name} · ${track.title} ($modeLabel)")
        }

        if (!track.uriString.startsWith("http", ignoreCase = true)) {
            extractWaveformAsync(deckId, track.uriString)
        }
    }

    private fun extractWaveformAsync(deckId: DeckId, uriString: String) {
        val job = viewModelScope.launch {
            val envelope = musicRepository.extractWaveformEnvelope(uriString)
            audioEngine.updateTrackWaveform(deckId, envelope)
            _uiState.update { state ->
                val updatedList = state.localTracks.map { item ->
                    if (item.uriString == uriString) item.copy(waveform = envelope) else item
                }
                val deckA = if (state.deckA.track?.uriString == uriString) {
                    state.deckA.copy(track = state.deckA.track.copy(waveform = envelope))
                } else state.deckA
                val deckB = if (state.deckB.track?.uriString == uriString) {
                    state.deckB.copy(track = state.deckB.track.copy(waveform = envelope))
                } else state.deckB
                state.copy(localTracks = updatedList, deckA = deckA, deckB = deckB)
            }
        }
        if (deckId == DeckId.A) {
            waveformJobA?.cancel()
            waveformJobA = job
        } else {
            waveformJobB?.cancel()
            waveformJobB = job
        }
    }

    /**
     * Switches to the next (delta > 0) or previous (delta < 0) song across the deck's active
     * music source (Phone Music or Online Catalog).
     */
    fun switchTrack(deckId: DeckId, delta: Int) {
        val state = _uiState.value
        val deck = if (deckId == DeckId.A) state.deckA else state.deckB

        if (deck.mediaMode == DeckMediaMode.LOCAL_VIDEO &&
            deck.videoState?.isRemoteStream == false &&
            state.localVideos.isNotEmpty()
        ) {
            val videos = state.localVideos
            if (videos.size == 1) {
                audioEngine.seekTo(deckId, 0L)
                updateDeck(deckId) { it.copy(positionMs = 0L) }
                postStatus("Only 1 video · Restarted")
                return
            }
            val currentVidIdx = videos.indexOfFirst { it.uriString == deck.videoState.uriString }
            val nextVidIdx = computeWrappedTrackIndex(currentVidIdx, delta, videos.size)
            playLocalVideoOnDeck(deckId, videos[nextVidIdx])
            return
        }

        val useOnlineCatalog = when {
            deck.sourceTab == MusicSourceTab.ONLINE_CATALOG && state.remoteCatalogTracks.isNotEmpty() -> true
            deck.sourceTab == MusicSourceTab.PHONE_MUSIC && state.localTracks.isNotEmpty() -> false
            state.localTracks.isEmpty() && state.remoteCatalogTracks.isNotEmpty() -> true
            else -> false
        }

        if (useOnlineCatalog) {
            val catalog = state.remoteCatalogTracks
            if (catalog.size == 1 && deck.track != null) {
                audioEngine.seekTo(deckId, 0L)
                updateDeck(deckId) { it.copy(positionMs = 0L) }
                postStatus("Only 1 track in catalog · Restarted")
                return
            }
            val currentIdx = deck.track?.remoteCatalogId?.let { remoteId ->
                catalog.indexOfFirst { it.id == remoteId }
            }?.takeIf { it >= 0 } ?: deck.trackIndex
            val targetIndex = computeWrappedTrackIndex(currentIdx, delta, catalog.size)
            loadCatalogTrackOnDeck(
                deckId = deckId,
                remoteTrack = catalog[targetIndex],
                autoPlay = deck.isPlaying,
                showToast = true
            )
            return
        }

        val library = state.localTracks
        if (library.isEmpty()) {
            _uiState.update {
                it.copy(
                    trackPickerDeck = deckId,
                    selectedLibraryTab = if (state.remoteCatalogTracks.isNotEmpty()) {
                        MusicSourceTab.ONLINE_CATALOG
                    } else {
                        MusicSourceTab.PHONE_MUSIC
                    }
                )
            }
            postStatus(
                if (!state.permissions.hasAudioPermission) {
                    "Allow audio access or pick from Online Catalog"
                } else {
                    "No local songs found · Try Online Catalog"
                }
            )
            return
        }

        if (library.size == 1 && deck.track != null) {
            audioEngine.seekTo(deckId, 0L)
            updateDeck(deckId) { it.copy(positionMs = 0L) }
            postStatus("Only 1 song in library · Restarted")
            return
        }

        val currentIdx = deck.track?.let { loaded ->
            library.indexOfFirst { it.uriString == loaded.uriString }
        }?.takeIf { it >= 0 } ?: deck.trackIndex

        val targetIndex = computeWrappedTrackIndex(currentIdx, delta, library.size)
        loadTrackOnDeck(
            deckId = deckId,
            track = library[targetIndex],
            autoPlay = deck.isPlaying,
            explicitIndex = targetIndex,
            showToast = true
        )
    }

    fun importPickedAudioFile(deckId: DeckId, uri: Uri) {
        viewModelScope.launch {
            val resolved = musicRepository.resolvePickedAudioTrack(uri)
            if (resolved == null) {
                postStatus("Could not load selected audio file")
                return@launch
            }
            var targetIndex = 0
            _uiState.update { state ->
                val existingIdx = state.localTracks.indexOfFirst { it.uriString == resolved.uriString }
                if (existingIdx >= 0) {
                    targetIndex = existingIdx
                    state.copy(trackPickerDeck = null)
                } else {
                    targetIndex = 0
                    state.copy(
                        localTracks = listOf(resolved) + state.localTracks,
                        trackPickerDeck = null
                    )
                }
            }
            loadTrackOnDeck(deckId, resolved, autoPlay = false, explicitIndex = targetIndex, showToast = true)
        }
    }

    fun exoPlayerFor(deckId: DeckId): ExoPlayer = audioEngine.playerFor(deckId)

    fun effectiveYoutubeVolume(deckId: DeckId): Float {
        val state = _uiState.value
        val deck = if (deckId == DeckId.A) state.deckA else state.deckB
        return DualDeckAudioEngine.computeEffectiveDeckGain(
            volume = deck.volume,
            crossfader = state.crossfader,
            gain = deck.gain,
            masterVolume = state.masterVolume,
            isDeckA = (deckId == DeckId.A)
        )
    }

    fun effectivePlaybackRate(deckId: DeckId): Float {
        val state = _uiState.value
        val deck = if (deckId == DeckId.A) state.deckA else state.deckB
        val base = deck.track?.estimatedBpm?.coerceIn(60f, 200f) ?: 128f
        val syncRatio = if (deck.isSynced) (state.masterBpm / base) else 1.0f
        val pitchRatio = 1.0f + deck.pitchPercent.coerceIn(-0.16f, 0.16f)
        return (syncRatio * pitchRatio).coerceIn(0.5f, 2.0f)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun effectiveWebDspFor(deckId: DeckId): DeckWebDspState {
        val state = _uiState.value
        val deck = if (deckId == DeckId.A) state.deckA else state.deckB
        val p = DjDeckAudioProcessor.buildParams(0L, deck, state.masterDsp)
        val geq = p.graphicEq14Db
        val geqSub = ((geq[0] + geq[1] + geq[2]) / 3f) * 0.65f
        val geqBass = ((geq[3] + geq[4] + geq[5]) / 3f) * 0.65f
        val geqMid = ((geq[6] + geq[7] + geq[8]) / 3f) * 0.65f
        val geqMidHigh = ((geq[9] + geq[10] + geq[11]) / 3f) * 0.65f
        val geqHigh = ((geq[12] + geq[13]) / 2f) * 0.65f
        return DeckWebDspState(
            subBassDb = (p.subBassDb + geqSub).coerceIn(-14f, 14f),
            bassDb = (p.bassDb + geqBass).coerceIn(-14f, 14f),
            midDb = (p.midDb + geqMid).coerceIn(-14f, 14f),
            midHighDb = (p.midHighDb + geqMidHigh).coerceIn(-14f, 14f),
            highDb = (p.highDb + geqHigh).coerceIn(-14f, 14f),
            lowCutHz = p.lowCutHz,
            highCutHz = p.highCutHz,
            djFilter = p.djFilter
        )
    }

    @Suppress("UNUSED_PARAMETER")
    fun onYouTubeWebTelemetry(
        deckId: DeckId,
        positionMs: Long,
        durationMs: Long,
        actualPlaying: Boolean
    ) {
        val deck = deckStateFor(deckId)
        if (deck.mediaMode != DeckMediaMode.YOUTUBE_VIDEO ||
            deck.videoState?.playbackTier != YouTubePlaybackTier.MOBILE_WEB
        ) {
            return
        }
        updateDeck(deckId) { current ->
            val nextDur = if (durationMs > 0L) durationMs else current.durationMs
            val nextPos = if (!current.isScratching && positionMs >= 0L) {
                if (nextDur > 0L) positionMs.coerceIn(0L, nextDur) else positionMs
            } else {
                current.positionMs
            }
            val updatedTrack = if (durationMs > 0L && current.track?.durationMs != durationMs) {
                current.track?.copy(durationMs = durationMs)
            } else {
                current.track
            }
            current.copy(
                positionMs = nextPos,
                durationMs = nextDur,
                track = updatedTrack
            )
        }
    }

    fun togglePlayPause(deckId: DeckId) {
        val state = _uiState.value
        val deck = if (deckId == DeckId.A) state.deckA else state.deckB
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
        if (isWebFallback && deck.videoState?.youtubeVideoId != null) {
            val nextPlaying = !deck.isPlaying
            updateDeck(deckId) { it.copy(isPlaying = nextPlaying) }
            return
        }
        if (deck.track == null) {
            if (state.localTracks.isNotEmpty()) {
                val idx = if (deckId == DeckId.B && state.localTracks.size > 1) 1 else 0
                loadTrackOnDeck(deckId, state.localTracks[idx], autoPlay = true, explicitIndex = idx)
            } else {
                openDeckMediaPicker(deckId, MediaPickerTab.PHONE_MUSIC)
            }
            return
        }
        val playing = audioEngine.togglePlayPause(deckId)
        updateDeck(deckId) { it.copy(isPlaying = playing) }
    }

    fun seekDeckFraction(deckId: DeckId, fraction: Float) {
        val deck = deckStateFor(deckId)
        if (deck.track == null || deck.durationMs <= 0L) return
        val targetMs = (fraction.coerceIn(0f, 1f) * deck.durationMs).toLong()
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier == YouTubePlaybackTier.MOBILE_WEB
        if (isWebFallback) {
            updateDeck(deckId) { it.copy(positionMs = targetMs) }
            _webSeekEvents.tryEmit(deckId to targetMs)
        } else {
            audioEngine.seekTo(deckId, targetMs)
            updateDeck(deckId) { it.copy(positionMs = targetMs) }
        }
    }

    fun onScratchStart(deckId: DeckId) {
        val deck = deckStateFor(deckId)
        if (deck.track == null) return
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
        if (!isWebFallback) {
            audioEngine.scratchStart(deckId)
        }
        updateDeck(deckId) { it.copy(isScratching = true) }
    }

    fun onScratchDelta(deckId: DeckId, deltaDegrees: Float) {
        val deck = deckStateFor(deckId)
        if (deck.track == null) return
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
        if (isWebFallback) {
            if (deck.durationMs > 0L) {
                val targetMs = (deck.positionMs + (deltaDegrees * 18f).toLong()).coerceIn(0L, deck.durationMs)
                updateDeck(deckId) { it.copy(positionMs = targetMs) }
                if (deck.videoState?.playbackTier == YouTubePlaybackTier.MOBILE_WEB) {
                    _webSeekEvents.tryEmit(deckId to targetMs)
                }
            }
        } else {
            val targetMs = audioEngine.scratchDelta(deckId, deltaDegrees)
            updateDeck(deckId) { it.copy(positionMs = targetMs) }
        }
    }

    fun onScratchEnd(deckId: DeckId) {
        val deck = deckStateFor(deckId)
        if (deck.track == null) return
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
        if (!isWebFallback) {
            audioEngine.scratchEnd(deckId)
        }
        updateDeck(deckId) { it.copy(isScratching = false) }
    }

    fun setDeckGain(deckId: DeckId, value: Float) {
        updateDeck(deckId) { it.copy(gain = value.coerceIn(0f, 1f)) }
        applyCurrentMixGains()
    }

    fun setDeckEqHigh(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(eqHigh = value.coerceIn(0f, 1f)) }
    fun setDeckEqMidHigh(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(eqMidHigh = value.coerceIn(0f, 1f)) }
    fun setDeckEqMid(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(eqMid = value.coerceIn(0f, 1f)) }
    fun setDeckEqLow(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(eqLow = value.coerceIn(0f, 1f)) }
    fun setDeckEqSubBass(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(eqSubBass = value.coerceIn(0f, 1f)) }
    fun setDeckFilter(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(filter = value.coerceIn(0f, 1f)) }

    fun setDeckFxDepth(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(fxDepth = value.coerceIn(0f, 1f)) }
    fun setDeckFxRate(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(fxRate = value.coerceIn(0f, 1f)) }
    fun setDeckFxBeat(deckId: DeckId, value: Float) = updateDeck(deckId) { it.copy(fxBeat = value.coerceIn(0f, 1f)) }
    fun setDeckFxWetDry(deckId: DeckId, value: Float) = updateDeckDsp(deckId) { it.copy(fxWetDry = value.coerceIn(0f, 1f)) }

    fun setDeckVolume(deckId: DeckId, value: Float) {
        updateDeck(deckId) { it.copy(volume = value.coerceIn(0f, 1f)) }
        applyCurrentMixGains()
    }

    fun setMasterVolume(value: Float) {
        _uiState.update { it.copy(masterVolume = value.coerceIn(0f, 1f)) }
        applyCurrentMixGains()
    }

    fun setCueMix(value: Float) {
        _uiState.update { it.copy(cueMix = value.coerceIn(0f, 1f)) }
    }

    fun setBoothVolume(value: Float) {
        _uiState.update { it.copy(boothVolume = value.coerceIn(0f, 1f)) }
    }

    fun setDeckLowCut(deckId: DeckId, value: Float) =
        updateDeckDsp(deckId) { it.copy(lowCut = value.coerceIn(0f, 1f)) }

    fun setDeckHighCut(deckId: DeckId, value: Float) =
        updateDeckDsp(deckId) { it.copy(highCut = value.coerceIn(0f, 1f)) }

    fun setDeckSweepKnob(deckId: DeckId, value: Float) =
        updateDeckDsp(deckId) { it.copy(sweepKnob = value.coerceIn(0f, 1f)) }

    fun setDeckSubBassLevel(deckId: DeckId, value: Float) =
        updateDeckDsp(deckId) { it.copy(subBassLevel = value.coerceIn(0f, 1f)) }

    fun setGraphicEqBand(deckId: DeckId, bandIndex: Int, value: Float) {
        if (bandIndex !in 0 until 14) return
        val clamped = value.coerceIn(0f, 1f)
        val linked = _uiState.value.linkEqChAB
        if (linked) {
            updateBothDecksDsp { deck ->
                val next = deck.graphicEq14.toMutableList().apply { this[bandIndex] = clamped }
                deck.copy(graphicEq14 = next, activeEqPreset = "CUSTOM")
            }
        } else {
            updateDeckDsp(deckId) { deck ->
                val next = deck.graphicEq14.toMutableList().apply { this[bandIndex] = clamped }
                deck.copy(graphicEq14 = next, activeEqPreset = "CUSTOM")
            }
        }
    }

    fun setGraphicEqEnabled(deckId: DeckId, enabled: Boolean) {
        if (_uiState.value.linkEqChAB) {
            updateBothDecksDsp { it.copy(graphicEqEnabled = enabled) }
        } else {
            updateDeckDsp(deckId) { it.copy(graphicEqEnabled = enabled) }
        }
    }

    fun applyGraphicEqPreset(deckId: DeckId, presetName: String) {
        val bands = GRAPHIC_EQ_14_PRESETS[presetName] ?: return
        if (_uiState.value.linkEqChAB) {
            updateBothDecksDsp {
                it.copy(
                    graphicEq14 = bands.toList(),
                    graphicEqEnabled = true,
                    activeEqPreset = presetName
                )
            }
        } else {
            updateDeckDsp(deckId) {
                it.copy(
                    graphicEq14 = bands.toList(),
                    graphicEqEnabled = true,
                    activeEqPreset = presetName
                )
            }
        }
    }

    fun resetGraphicEq(deckId: DeckId) = applyGraphicEqPreset(deckId, "FLAT")

    fun toggleLinkEqChAB() {
        val nextLinked = !_uiState.value.linkEqChAB
        _uiState.update { state ->
            if (nextLinked) {
                val syncedB = state.deckB.copy(
                    graphicEq14 = state.deckA.graphicEq14.toList(),
                    graphicEqEnabled = state.deckA.graphicEqEnabled,
                    activeEqPreset = state.deckA.activeEqPreset
                )
                state.copy(linkEqChAB = true, deckB = syncedB)
            } else {
                state.copy(linkEqChAB = false)
            }
        }
        val snap = _uiState.value
        audioEngine.applyDeckDsp(snap.deckA, snap.masterDsp)
        audioEngine.applyDeckDsp(snap.deckB, snap.masterDsp)
        postStatus(if (nextLinked) "EQ Link CH A+B ON" else "EQ Link CH A+B OFF")
    }

    fun setCrossfader(value: Float) {
        val clamped = value.coerceIn(-1f, 1f)
        _uiState.update { it.copy(crossfader = clamped) }
        applyCurrentMixGains()
    }

    fun setDeckPitchPercent(deckId: DeckId, percent: Float) {
        val clamped = percent.coerceIn(-0.16f, 0.16f)
        updateDeck(deckId) { it.copy(pitchPercent = clamped) }
        val state = _uiState.value
        applyTempoForDeck(deckStateFor(deckId), state.masterBpm, state.keyLockEnabled)
    }

    fun stepDeckPitchPercent(deckId: DeckId, delta: Float) {
        val current = deckStateFor(deckId).pitchPercent
        setDeckPitchPercent(deckId, current + delta)
    }

    fun triggerCue(deckId: DeckId) {
        val deck = deckStateFor(deckId)
        val isWebFallback = deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
            deck.videoState?.playbackTier != YouTubePlaybackTier.EXO_STREAM
        if (isWebFallback) {
            updateDeck(deckId) { it.copy(isPlaying = false) }
            postStatus("Deck ${deckId.name} · Video Paused")
            return
        }
        if (deck.track == null) {
            openDeckMediaPicker(deckId)
            return
        }
        if (deck.isPlaying) {
            audioEngine.togglePlayPause(deckId)
            val cuePos = deck.cuePointMs.coerceIn(0L, deck.durationMs.coerceAtLeast(0L))
            audioEngine.seekTo(deckId, cuePos)
            updateDeck(deckId) { it.copy(isPlaying = false, positionMs = cuePos) }
        } else {
            val target = if (kotlin.math.abs(deck.positionMs - deck.cuePointMs) > 350L && deck.positionMs > 0L) {
                deck.positionMs
            } else {
                deck.cuePointMs
            }
            val clamped = target.coerceIn(0L, deck.durationMs.coerceAtLeast(0L))
            audioEngine.seekTo(deckId, clamped)
            updateDeck(deckId) { it.copy(cuePointMs = clamped, positionMs = clamped) }
            postStatus("Deck ${deckId.name} · Cue ${com.example.model.formatTimeMs(clamped)}")
        }
    }

    fun triggerPerformancePad(deckId: DeckId, action: PadAction, padIndex: Int) {
        val deck = deckStateFor(deckId)
        updateDeck(deckId) { it.copy(activePadIndex = padIndex) }
        when (action) {
            PadAction.HOT_CUE -> {
                if (deck.track == null) {
                    setTrackPickerDeck(deckId)
                    return
                }
                if (deck.isPlaying) {
                    val cuePos = deck.cuePointMs.coerceIn(0L, deck.durationMs.coerceAtLeast(0L))
                    audioEngine.seekTo(deckId, cuePos)
                    updateDeck(deckId) { it.copy(positionMs = cuePos) }
                } else {
                    val cuePos = deck.positionMs.coerceIn(0L, deck.durationMs.coerceAtLeast(0L))
                    updateDeck(deckId) { it.copy(cuePointMs = cuePos) }
                    postStatus("Deck ${deckId.name} Hot Cue · ${com.example.model.formatTimeMs(cuePos)}")
                }
            }
            PadAction.LOOP, PadAction.AUTO_LOOP -> toggleLoop(deckId)
            PadAction.ROLL -> {
                if (deck.track == null || deck.durationMs <= 0L) return
                val lenMs = beatWindowMs(1, effectiveBpmFor(deck))
                val start = deck.positionMs.coerceIn(0L, (deck.durationMs - 180L).coerceAtLeast(0L))
                val end = (start + lenMs).coerceAtMost(deck.durationMs)
                updateDeck(deckId) {
                    if (it.isLoopActive) it.copy(isLoopActive = false, loopStartMs = 0L, loopEndMs = 0L)
                    else it.copy(isLoopActive = true, loopBeats = 1, loopStartMs = start, loopEndMs = end)
                }
            }
            PadAction.SAMPLER -> {
                if (deck.track != null && deck.durationMs > 0L) {
                    val stepBack = (deck.positionMs - beatWindowMs(1, effectiveBpmFor(deck))).coerceAtLeast(0L)
                    audioEngine.seekTo(deckId, stepBack)
                    updateDeck(deckId) { it.copy(positionMs = stepBack) }
                }
                postStatus("Deck ${deckId.name} · Sampler Drop")
            }
            PadAction.SLICER -> {
                if (deck.track == null || deck.durationMs <= 0L) return
                val next = (deck.positionMs + beatWindowMs(1, effectiveBpmFor(deck))).coerceAtMost(deck.durationMs)
                audioEngine.seekTo(deckId, next)
                updateDeck(deckId) { it.copy(positionMs = next) }
            }
            PadAction.BEAT_JUMP -> {
                if (deck.track == null || deck.durationMs <= 0L) return
                val next = (deck.positionMs + beatWindowMs(4, effectiveBpmFor(deck))).coerceAtMost(deck.durationMs)
                audioEngine.seekTo(deckId, next)
                updateDeck(deckId) { it.copy(positionMs = next) }
            }
            PadAction.FX_1 -> engagePadFx(deckId, FxType.LOW_PASS)
            PadAction.FX_2 -> engagePadFx(deckId, FxType.ECHO)
            PadAction.FX_3 -> engagePadFx(deckId, FxType.FLANGER)
            PadAction.FX_4 -> engagePadFx(deckId, FxType.REVERB)
            PadAction.FX_SELECT -> {
                val entries = FxType.entries
                val next = entries[(entries.indexOf(deck.selectedFx) + 1) % entries.size]
                selectDeckFx(deckId, next)
            }
            PadAction.KEY_SHIFT -> toggleKeyLock()
        }
    }

    private fun engagePadFx(deckId: DeckId, fxType: FxType) {
        val current = deckStateFor(deckId)
        val sameFxActive = current.selectedFx == fxType && current.fxWetDry > 0.05f
        updateDeckDsp(deckId) {
            it.copy(
                selectedFx = fxType,
                fxWetDry = if (sameFxActive) 0f else 0.58f
            )
        }
    }

    fun onXyPadMove(deckId: DeckId, x: Float, y: Float) {
        updateDeckDsp(deckId) { it.copy(xyX = x.coerceIn(0f, 1f), xyY = y.coerceIn(0f, 1f)) }
    }

    fun onXyPadRelease(deckId: DeckId) {
        if (!deckStateFor(deckId).isShiftLocked) {
            updateDeckDsp(deckId) { it.copy(xyX = 0.5f, xyY = 0.5f) }
        }
    }

    fun selectDeckFx(deckId: DeckId, fxType: FxType) {
        updateDeckDsp(deckId) { it.copy(selectedFx = fxType) }
    }

    fun toggleShiftLock(deckId: DeckId) {
        val nextLocked = !deckStateFor(deckId).isShiftLocked
        updateDeckDsp(deckId) {
            if (nextLocked) it.copy(isShiftLocked = true)
            else it.copy(isShiftLocked = false, xyX = 0.5f, xyY = 0.5f)
        }
    }

    fun stepLoopBeats(deckId: DeckId, direction: Int) {
        updateDeck(deckId) { deck ->
            val idx = LOOP_BEAT_OPTIONS.indexOf(deck.loopBeats).takeIf { it >= 0 } ?: 2
            val nextBeats = LOOP_BEAT_OPTIONS[(idx + direction).coerceIn(0, LOOP_BEAT_OPTIONS.lastIndex)]
            if (deck.isLoopActive && deck.durationMs > 0L) {
                val lenMs = beatWindowMs(nextBeats, effectiveBpmFor(deck))
                deck.copy(
                    loopBeats = nextBeats,
                    loopEndMs = (deck.loopStartMs + lenMs).coerceAtMost(deck.durationMs)
                )
            } else {
                deck.copy(loopBeats = nextBeats)
            }
        }
    }

    fun toggleLoop(deckId: DeckId) {
        val deck = deckStateFor(deckId)
        if (deck.track == null || deck.durationMs <= 0L) return
        if (deck.isLoopActive) {
            updateDeck(deckId) { it.copy(isLoopActive = false, loopStartMs = 0L, loopEndMs = 0L) }
        } else {
            val lenMs = beatWindowMs(deck.loopBeats, effectiveBpmFor(deck))
            val start = deck.positionMs.coerceIn(0L, (deck.durationMs - 200L).coerceAtLeast(0L))
            val end = (start + lenMs).coerceAtMost(deck.durationMs)
            updateDeck(deckId) { it.copy(isLoopActive = true, loopStartMs = start, loopEndMs = end) }
        }
    }

    fun tapTempo() {
        val now = SystemClock.elapsedRealtime()
        val last = tapTimestamps.lastOrNull()
        if (last != null && now - last > 2_000L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        if (tapTimestamps.size > 6) tapTimestamps.removeFirst()
        if (tapTimestamps.size >= 2) {
            var sum = 0L
            for (i in 1 until tapTimestamps.size) {
                sum += tapTimestamps[i] - tapTimestamps[i - 1]
            }
            val avgMs = sum.toDouble() / (tapTimestamps.size - 1)
            if (avgMs > 250.0) {
                setMasterBpm((60_000.0 / avgMs).roundToInt().toFloat())
            }
        }
    }

    fun nudgeBpm(delta: Float) {
        setMasterBpm(_uiState.value.masterBpm + delta)
    }

    private fun setMasterBpm(bpm: Float) {
        val clamped = bpm.coerceIn(60f, 200f)
        _uiState.update { it.copy(masterBpm = clamped) }
        val state = _uiState.value
        applyTempoForDeck(state.deckA, clamped, state.keyLockEnabled)
        applyTempoForDeck(state.deckB, clamped, state.keyLockEnabled)
    }

    fun toggleSync(deckId: DeckId) {
        updateDeck(deckId) { it.copy(isSynced = !it.isSynced) }
        val state = _uiState.value
        applyTempoForDeck(deckStateFor(deckId), state.masterBpm, state.keyLockEnabled)
    }

    fun toggleKeyLock() {
        val next = !_uiState.value.keyLockEnabled
        _uiState.update { it.copy(keyLockEnabled = next) }
        val state = _uiState.value
        applyTempoForDeck(state.deckA, state.masterBpm, next)
        applyTempoForDeck(state.deckB, state.masterBpm, next)
    }

    fun effectiveBpmFor(deck: DeckUiState): Float {
        val base = deck.track?.estimatedBpm?.coerceIn(60f, 200f) ?: 128f
        val synced = if (deck.isSynced) _uiState.value.masterBpm else base
        return (synced * (1.0f + deck.pitchPercent.coerceIn(-0.16f, 0.16f))).coerceIn(50f, 232f)
    }

    // --- Switchable DJ Mixer Skins & Saved HTML Screens Drawer ---

    fun selectMixerSkin(skin: MixerSkin) {
        // Seamless UI-only swap: NEVER interrupts DualDeckAudioEngine playback or DSP state
        _uiState.update { it.copy(activeSkin = skin, showScreenMenu = false) }
        postStatus(skin.title)
    }

    fun setScreenMenuVisible(visible: Boolean) {
        _uiState.update { it.copy(showScreenMenu = visible) }
    }

    fun addScreenFromUri(uri: Uri) {
        viewModelScope.launch {
            screenRepository.addScreenFromUri(uri)
                .onSuccess { added ->
                    val updated = screenRepository.loadScreens()
                    _uiState.update {
                        it.copy(
                            savedScreens = updated,
                            showScreenMenu = true
                        )
                    }
                    postStatus("Added ${added.label} · ${added.originalFileName}")
                }
                .onFailure { err ->
                    postStatus(err.message ?: "Failed to import HTML file")
                }
        }
    }

    fun openScreen(item: SavedScreenItem) {
        // Immediately stop DJ Mixer playback, vinyl rotation, tickers, XY pads, and Visualizer listeners
        telemetryTickerJob?.cancel()
        telemetryTickerJob = null
        cancelYouTubeResolve(DeckId.A)
        cancelYouTubeResolve(DeckId.B)
        waveformJobA?.cancel()
        waveformJobB?.cancel()
        audioEngine.suspendForHtmlScreen()
        _uiState.update { state ->
            val pausedA = state.deckA.copy(
                isPlaying = false,
                isScratching = false,
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                isShiftLocked = false,
                xyX = 0.5f,
                xyY = 0.5f,
                vuLevel = 0f,
                vuPeak = 0f
            )
            val pausedB = state.deckB.copy(
                isPlaying = false,
                isScratching = false,
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                isShiftLocked = false,
                xyX = 0.5f,
                xyY = 0.5f,
                vuLevel = 0f,
                vuPeak = 0f
            )
            audioEngine.applyDeckDsp(pausedA, state.masterDsp)
            audioEngine.applyDeckDsp(pausedB, state.masterDsp)
            state.copy(
                showScreenMenu = false,
                trackPickerDeck = null,
                showMasterSettings = false,
                showVideoPicker = false,
                floatingVideo = state.floatingVideo.copy(isPlaying = false),
                deckA = pausedA,
                deckB = pausedB
            )
        }

        viewModelScope.launch {
            val html = screenRepository.readScreenHtml(item)
            if (html == null) {
                val refreshed = screenRepository.loadScreens()
                _uiState.update { it.copy(savedScreens = refreshed) }
                audioEngine.resumeFromHtmlScreen()
                startTelemetryTicker()
                postStatus("Could not open ${item.label} (file missing)")
            } else {
                _uiState.update { it.copy(activeScreen = item, activeScreenHtml = html) }
            }
        }
    }

    fun closeScreen() {
        _uiState.update { it.copy(activeScreen = null, activeScreenHtml = null) }
        audioEngine.resumeFromHtmlScreen()
        startTelemetryTicker()
    }

    fun pauseAllForMaintenance() {
        cancelYouTubeResolve(DeckId.A)
        cancelYouTubeResolve(DeckId.B)
        audioEngine.pauseAll()
        val wasShowingScreen = _uiState.value.activeScreen != null
        _uiState.update { state ->
            state.copy(
                showScreenMenu = false,
                trackPickerDeck = null,
                showMasterSettings = false,
                showPermissionDialog = false,
                showVideoPicker = false,
                activeScreen = null,
                activeScreenHtml = null,
                floatingVideo = state.floatingVideo.copy(isPlaying = false),
                deckA = state.deckA.copy(
                    isPlaying = false,
                    isScratching = false,
                    isLoopActive = false,
                    vuLevel = 0f,
                    vuPeak = 0f
                ),
                deckB = state.deckB.copy(
                    isPlaying = false,
                    isScratching = false,
                    isLoopActive = false,
                    vuLevel = 0f,
                    vuPeak = 0f
                )
            )
        }
        if (wasShowingScreen) {
            audioEngine.resumeFromHtmlScreen()
            startTelemetryTicker()
        }
    }

    fun toggleScreenZoomLock(screenId: String) {
        var lockedNow = false
        _uiState.update { state ->
            val updated = state.lockedZoomScreenIds.toMutableSet()
            if (screenId in updated) {
                updated.remove(screenId)
                lockedNow = false
            } else {
                updated.add(screenId)
                lockedNow = true
            }
            state.copy(lockedZoomScreenIds = updated)
        }
        postStatus(if (lockedNow) "Screen zoom locked" else "Screen zoom unlocked")
    }

    fun updateScreenZoomPercent(screenId: String, percent: Int) {
        val clamped = percent.coerceIn(-500, 1000)
        _uiState.update { state ->
            state.copy(screenZoomPercentById = state.screenZoomPercentById + (screenId to clamped))
        }
    }

    fun deleteScreen(item: SavedScreenItem) {
        viewModelScope.launch {
            val remaining = screenRepository.deleteScreen(item.id)
            var closedActive = false
            _uiState.update { state ->
                val closingActive = state.activeScreen?.id == item.id
                closedActive = closingActive
                state.copy(
                    savedScreens = remaining,
                    activeScreen = if (closingActive) null else state.activeScreen,
                    activeScreenHtml = if (closingActive) null else state.activeScreenHtml,
                    lockedZoomScreenIds = state.lockedZoomScreenIds - item.id,
                    screenZoomPercentById = state.screenZoomPercentById - item.id
                )
            }
            if (closedActive) {
                audioEngine.resumeFromHtmlScreen()
                startTelemetryTicker()
            }
            postStatus("Deleted ${item.label}")
        }
    }

    // --- Master EQ & Modals ---

    fun setMasterSettingsVisible(visible: Boolean) {
        _uiState.update { it.copy(showMasterSettings = visible) }
    }

    fun setTrackPickerDeck(deckId: DeckId?) {
        if (deckId == null) {
            _uiState.update { it.copy(trackPickerDeck = null) }
            return
        }
        openDeckMediaPicker(deckId = deckId, initialTab = null)
    }

    fun openDeckMediaPicker(deckId: DeckId, initialTab: MediaPickerTab? = null) {
        val deck = deckStateFor(deckId)
        val resolvedTab = initialTab ?: when {
            deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO -> MediaPickerTab.YOUTUBE_SEARCH
            deck.mediaMode == DeckMediaMode.LOCAL_VIDEO && deck.videoState?.isRemoteStream == true ->
                MediaPickerTab.DIRECT_URL
            deck.mediaMode == DeckMediaMode.LOCAL_VIDEO -> MediaPickerTab.PHONE_VIDEOS
            deck.sourceTab == MusicSourceTab.ONLINE_CATALOG -> MediaPickerTab.ONLINE_MUSIC
            else -> MediaPickerTab.PHONE_MUSIC
        }

        _uiState.update { state ->
            state.copy(
                trackPickerDeck = deckId,
                selectedPickerTab = resolvedTab,
                selectedLibraryTab = when (resolvedTab) {
                    MediaPickerTab.ONLINE_MUSIC -> MusicSourceTab.ONLINE_CATALOG
                    MediaPickerTab.PHONE_MUSIC -> MusicSourceTab.PHONE_MUSIC
                    else -> state.selectedLibraryTab
                }
            )
        }

        when (resolvedTab) {
            MediaPickerTab.ONLINE_MUSIC -> {
                if (_uiState.value.remoteCatalogTracks.isEmpty() && !_uiState.value.isLoadingCatalog) {
                    loadOnlineCatalog(forceRefresh = false)
                }
            }
            MediaPickerTab.PHONE_VIDEOS -> {
                if (_uiState.value.localVideos.isEmpty() && !_uiState.value.isScanningVideos) {
                    refreshLocalVideos()
                }
            }
            else -> {
                if (_uiState.value.remoteCatalogTracks.isEmpty() && !_uiState.value.isLoadingCatalog) {
                    loadOnlineCatalog(forceRefresh = false)
                }
            }
        }
    }

    fun selectPickerTab(tab: MediaPickerTab) {
        _uiState.update { state ->
            state.copy(
                selectedPickerTab = tab,
                selectedLibraryTab = when (tab) {
                    MediaPickerTab.ONLINE_MUSIC -> MusicSourceTab.ONLINE_CATALOG
                    MediaPickerTab.PHONE_MUSIC -> MusicSourceTab.PHONE_MUSIC
                    else -> state.selectedLibraryTab
                }
            )
        }
        if (tab == MediaPickerTab.ONLINE_MUSIC &&
            _uiState.value.remoteCatalogTracks.isEmpty() &&
            !_uiState.value.isLoadingCatalog
        ) {
            loadOnlineCatalog(forceRefresh = false)
        } else if (tab == MediaPickerTab.PHONE_VIDEOS &&
            _uiState.value.localVideos.isEmpty() &&
            !_uiState.value.isScanningVideos
        ) {
            refreshLocalVideos()
        }
    }

    fun setPermissionDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showPermissionDialog = visible) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    // --- Embedded Dual-Deck Video Playback & In-App YouTube Search ---

    fun toggleDeckVideoViewport(deckId: DeckId) {
        val deck = deckStateFor(deckId)
        if (deck.mediaMode != DeckMediaMode.AUDIO && deck.videoState != null) {
            val nextVisible = !deck.isVideoViewportVisible
            updateDeck(deckId) { it.copy(isVideoViewportVisible = nextVisible) }
            postStatus(
                if (nextVisible) "Deck ${deckId.name} · Video View"
                else "Deck ${deckId.name} · Audio Turntable View"
            )
        } else {
            openDeckMediaPicker(deckId, MediaPickerTab.PHONE_VIDEOS)
        }
    }

    fun refreshLocalVideos() {
        localVideoScanJob?.cancel()
        _uiState.update { it.copy(isScanningVideos = true) }
        localVideoScanJob = viewModelScope.launch {
            val scanned = localVideoRepository.scanDeviceVideos()
            _uiState.update { state ->
                val customPicked = state.localVideos.filter { it.id < 0L }
                val merged = (customPicked + scanned).distinctBy { it.uriString }
                state.copy(
                    localVideos = merged,
                    isScanningVideos = false
                )
            }
        }
    }

    fun importPickedVideoUri(deckId: DeckId, uri: Uri) {
        viewModelScope.launch {
            val resolved = localVideoRepository.resolvePickedVideo(uri)
            if (resolved == null) {
                postStatus("Could not open selected video")
                return@launch
            }
            _uiState.update { state ->
                val merged = (listOf(resolved) + state.localVideos).distinctBy { it.uriString }
                state.copy(localVideos = merged)
            }
            playLocalVideoOnDeck(deckId, resolved)
        }
    }

    fun playLocalVideoOnDeck(deckId: DeckId, item: LocalVideoItem) {
        cancelYouTubeResolve(deckId)
        val subtitle = buildList {
            if (item.durationMs > 0L) add(formatTimeMs(item.durationMs))
            if (item.resolutionLabel.isNotBlank()) add(item.resolutionLabel)
            val sizeText = formatFileSize(item.sizeBytes)
            if (sizeText.isNotBlank()) add(sizeText)
        }.joinToString(" · ")

        val waveform = buildSeededWaveformShape(item.uriString)
        val syntheticTrack = LocalAudioTrack(
            id = item.id,
            title = item.title,
            artist = subtitle.ifBlank { "Local Video" },
            uriString = item.uriString,
            durationMs = item.durationMs.coerceAtLeast(0L),
            estimatedBpm = 128f,
            waveform = waveform
        )

        audioEngine.loadVideoUri(
            deckId = deckId,
            uriString = item.uriString,
            autoPlay = true,
            waveform = waveform
        )

        updateDeck(deckId) {
            it.copy(
                track = syntheticTrack,
                mediaMode = DeckMediaMode.LOCAL_VIDEO,
                videoState = DeckVideoState(
                    title = item.title,
                    subtitle = subtitle,
                    uriString = item.uriString,
                    youtubeVideoId = null,
                    isRemoteStream = false
                ),
                isVideoViewportVisible = true,
                isPlaying = true,
                positionMs = 0L,
                durationMs = item.durationMs.coerceAtLeast(0L),
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                vuLevel = 0f,
                vuPeak = 0f
            )
        }
        _uiState.update { it.copy(trackPickerDeck = null) }

        val state = _uiState.value
        val updatedDeck = deckStateFor(deckId)
        applyTempoForDeck(updatedDeck, state.masterBpm, state.keyLockEnabled)
        applyCurrentMixGains()
        audioEngine.applyDeckDsp(updatedDeck, state.masterDsp)
        postStatus("Deck ${deckId.name} · Video: ${item.title}")
    }

    fun updateYouTubeQuery(query: String) {
        _uiState.update { it.copy(youtubeSearchQuery = query, youtubeSearchError = null) }
    }

    fun submitYouTubeSearch(rawQuery: String, targetDeck: DeckId = _uiState.value.trackPickerDeck ?: DeckId.A) {
        val query = rawQuery.trim()
        _uiState.update { it.copy(youtubeSearchQuery = query) }
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(
                    isSearchingYouTube = false,
                    youtubeSearchError = "Enter keywords or paste a YouTube URL"
                )
            }
            return
        }

        val directId = YouTubeSearchRepository.extractYouTubeVideoId(query)
        if (directId != null) {
            playYouTubeVideoIdOnDeck(targetDeck, directId, titleOverride = null)
            return
        }

        youtubeSearchJob?.cancel()
        _uiState.update {
            it.copy(
                isSearchingYouTube = true,
                youtubeSearchError = null
            )
        }
        youtubeSearchJob = viewModelScope.launch {
            youTubeSearchRepository.search(query)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            youtubeResults = results,
                            isSearchingYouTube = false,
                            youtubeSearchError = if (results.isEmpty()) {
                                "No videos found for \"$query\""
                            } else {
                                null
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingYouTube = false,
                            youtubeSearchError = err.message ?: "YouTube search failed"
                        )
                    }
                }
        }
    }

    fun playYouTubeResultOnDeck(deckId: DeckId, result: YouTubeSearchResult) {
        cancelYouTubeResolve(deckId)
        audioEngine.pauseDeck(deckId)
        val waveform = buildSeededWaveformShape("yt:${result.videoId}")
        val syntheticTrack = LocalAudioTrack(
            id = -result.videoId.hashCode().toLong().let { if (it == 0L) 1L else it },
            title = result.title,
            artist = result.channelName.ifBlank { "YouTube" },
            uriString = "yt://${result.videoId}",
            durationMs = 0L,
            estimatedBpm = 128f,
            waveform = waveform,
            isRemote = true
        )

        updateDeck(deckId) {
            it.copy(
                track = syntheticTrack,
                mediaMode = DeckMediaMode.YOUTUBE_VIDEO,
                videoState = DeckVideoState(
                    title = result.title,
                    subtitle = result.durationText,
                    uriString = "https://m.youtube.com/watch?v=${result.videoId}",
                    youtubeVideoId = result.videoId,
                    channelName = result.channelName,
                    thumbnailUrl = result.thumbnailUrl,
                    isRemoteStream = true,
                    playbackTier = YouTubePlaybackTier.RESOLVING
                ),
                isVideoViewportVisible = true,
                isPlaying = true,
                positionMs = 0L,
                durationMs = 0L,
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                vuLevel = 0f,
                vuPeak = 0f
            )
        }
        _uiState.update { it.copy(trackPickerDeck = null) }
        postStatus("Deck ${deckId.name} · Connecting HD stream…")

        val job = viewModelScope.launch {
            youTubeStreamResolver.resolveStream(result.videoId)
                .onSuccess { resolved ->
                    val currentDeck = deckStateFor(deckId)
                    if (currentDeck.mediaMode != DeckMediaMode.YOUTUBE_VIDEO ||
                        currentDeck.videoState?.youtubeVideoId != result.videoId
                    ) {
                        return@onSuccess
                    }
                    audioEngine.loadYouTubeResolvedStream(
                        deckId = deckId,
                        videoUrl = resolved.videoUrl,
                        audioUrl = resolved.audioUrl,
                        autoPlay = currentDeck.isPlaying,
                        waveform = waveform,
                        userAgent = resolved.userAgent
                    )
                    updateDeck(deckId) { deck ->
                        val nextDur = if (resolved.durationMs > 0L) resolved.durationMs else deck.durationMs
                        deck.copy(
                            durationMs = nextDur,
                            track = deck.track?.copy(durationMs = nextDur),
                            videoState = deck.videoState?.copy(
                                playbackTier = YouTubePlaybackTier.EXO_STREAM,
                                resolvedVideoUrl = resolved.videoUrl,
                                resolvedAudioUrl = resolved.audioUrl
                            )
                        )
                    }
                    val state = _uiState.value
                    val updatedDeck = deckStateFor(deckId)
                    applyTempoForDeck(updatedDeck, state.masterBpm, state.keyLockEnabled)
                    applyCurrentMixGains()
                    audioEngine.applyDeckDsp(updatedDeck, state.masterDsp)
                    val qualityBadge = resolved.qualityLabel.ifBlank { "HD" }
                    postStatus("Deck ${deckId.name} · YouTube $qualityBadge (Full EQ/DSP)")
                }
                .onFailure {
                    val currentDeck = deckStateFor(deckId)
                    if (currentDeck.mediaMode != DeckMediaMode.YOUTUBE_VIDEO ||
                        currentDeck.videoState?.youtubeVideoId != result.videoId
                    ) {
                        return@onFailure
                    }
                    updateDeck(deckId) { deck ->
                        deck.copy(
                            videoState = deck.videoState?.copy(
                                playbackTier = YouTubePlaybackTier.MOBILE_WEB,
                                resolvedVideoUrl = null,
                                resolvedAudioUrl = null
                            )
                        )
                    }
                    postStatus("Deck ${deckId.name} · YouTube Web Mode")
                }
        }
        if (deckId == DeckId.A) ytResolveJobA = job else ytResolveJobB = job
    }

    private fun cancelYouTubeResolve(deckId: DeckId) {
        if (deckId == DeckId.A) {
            ytResolveJobA?.cancel()
            ytResolveJobA = null
        } else {
            ytResolveJobB?.cancel()
            ytResolveJobB = null
        }
    }

    fun playYouTubeVideoIdOnDeck(deckId: DeckId, videoId: String, titleOverride: String? = null) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) {
            postStatus("Invalid YouTube video ID")
            return
        }
        val title = titleOverride?.trim()?.takeIf { it.isNotEmpty() } ?: "YouTube Video ($cleanId)"
        playYouTubeResultOnDeck(
            deckId = deckId,
            result = YouTubeSearchResult(
                videoId = cleanId,
                title = title,
                channelName = "YouTube",
                durationText = "",
                thumbnailUrl = "https://i.ytimg.com/vi/$cleanId/hqdefault.jpg"
            )
        )
    }

    fun playStreamVideoUrlOnDeck(deckId: DeckId, rawUrl: String) {
        cancelYouTubeResolve(deckId)
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            postStatus("Enter a valid video or stream URL")
            return
        }

        val ytId = YouTubeSearchRepository.extractYouTubeVideoId(trimmed)
        if (ytId != null) {
            playYouTubeVideoIdOnDeck(deckId, ytId, titleOverride = null)
            return
        }

        val lower = trimmed.lowercase()
        val isSupportedScheme = lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("content://")
        if (!isSupportedScheme) {
            postStatus("URL must start with https:// or http://")
            return
        }

        val displayTitle = Uri.parse(trimmed).lastPathSegment
            ?.substringBefore('?')
            ?.ifBlank { null }
            ?: "Network Stream"
        val waveform = buildSeededWaveformShape(trimmed)
        val syntheticTrack = LocalAudioTrack(
            id = -trimmed.hashCode().toLong().let { if (it == 0L) 2L else it },
            title = displayTitle,
            artist = "Stream Video URL",
            uriString = trimmed,
            durationMs = 0L,
            estimatedBpm = 128f,
            waveform = waveform,
            isRemote = true
        )

        audioEngine.loadVideoUri(
            deckId = deckId,
            uriString = trimmed,
            autoPlay = true,
            waveform = waveform
        )

        updateDeck(deckId) {
            it.copy(
                track = syntheticTrack,
                mediaMode = DeckMediaMode.LOCAL_VIDEO,
                videoState = DeckVideoState(
                    title = displayTitle,
                    subtitle = "Stream URL",
                    uriString = trimmed,
                    youtubeVideoId = null,
                    isRemoteStream = true
                ),
                isVideoViewportVisible = true,
                isPlaying = true,
                positionMs = 0L,
                durationMs = 0L,
                isLoopActive = false,
                loopStartMs = 0L,
                loopEndMs = 0L,
                vuLevel = 0f,
                vuPeak = 0f
            )
        }
        _uiState.update { it.copy(trackPickerDeck = null) }

        val state = _uiState.value
        val updatedDeck = deckStateFor(deckId)
        applyTempoForDeck(updatedDeck, state.masterBpm, state.keyLockEnabled)
        applyCurrentMixGains()
        audioEngine.applyDeckDsp(updatedDeck, state.masterDsp)
        postStatus("Deck ${deckId.name} · Stream: $displayTitle")
    }

    fun postVideoError(message: String) {
        postStatus(message)
    }

    fun applyMasterPreset(preset: MasterEqPreset) {
        updateMasterDsp {
            it.copy(
                selectedPreset = preset.name,
                eqBands = preset.bands.toList(),
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer
            )
        }
    }

    fun setMasterEqBand(index: Int, value: Float) {
        updateMasterDsp { current ->
            val updated = current.eqBands.toMutableList()
            if (index in updated.indices) {
                updated[index] = value.coerceIn(-1f, 1f)
            }
            current.copy(selectedPreset = "Custom", eqBands = updated)
        }
    }

    fun setMasterBassBoost(value: Float) = updateMasterDsp { it.copy(bassBoost = value.coerceIn(0f, 1f)) }
    fun setMasterVirtualizer(value: Float) = updateMasterDsp { it.copy(virtualizer = value.coerceIn(0f, 1f)) }
    fun setMasterReverb(value: Float) = updateMasterDsp { it.copy(reverbLevel = value.coerceIn(0f, 1f)) }
    fun setMasterLimiter(enabled: Boolean) = updateMasterDsp { it.copy(limiterEnabled = enabled) }

    fun resetMasterDspFlat() {
        val flat = MASTER_EQ_PRESETS.first()
        updateMasterDsp {
            MasterDspState(
                selectedPreset = flat.name,
                eqBands = flat.bands,
                bassBoost = 0f,
                virtualizer = 0f,
                reverbLevel = 0f,
                limiterEnabled = true
            )
        }
    }

    private fun updateMasterDsp(transform: (MasterDspState) -> MasterDspState) {
        val next = transform(_uiState.value.masterDsp)
        _uiState.update { it.copy(masterDsp = next) }
        val snap = _uiState.value
        audioEngine.applyDeckDsp(snap.deckA, next)
        audioEngine.applyDeckDsp(snap.deckB, next)
        viewModelScope.launch { musicRepository.saveMasterDsp(next) }
    }

    private fun applyTempoForDeck(deck: DeckUiState, masterBpm: Float, keyLock: Boolean) {
        val base = deck.track?.estimatedBpm?.coerceIn(60f, 200f) ?: 128f
        val syncRatio = if (deck.isSynced) (masterBpm / base) else 1.0f
        val pitchRatio = 1.0f + deck.pitchPercent.coerceIn(-0.16f, 0.16f)
        val ratio = (syncRatio * pitchRatio).coerceIn(0.5f, 2.0f)
        audioEngine.applyPlaybackParameters(deck.deckId, ratio, keyLock)
    }

    private fun applyCurrentMixGains() {
        val s = _uiState.value
        audioEngine.applyMixGains(
            volumeA = s.deckA.volume,
            volumeB = s.deckB.volume,
            crossfader = s.crossfader,
            gainA = s.deckA.gain,
            gainB = s.deckB.gain,
            masterVolume = s.masterVolume
        )
    }

    private fun deckStateFor(deckId: DeckId): DeckUiState =
        if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB

    private fun updateDeck(deckId: DeckId, transform: (DeckUiState) -> DeckUiState) {
        _uiState.update { state ->
            if (deckId == DeckId.A) state.copy(deckA = transform(state.deckA))
            else state.copy(deckB = transform(state.deckB))
        }
    }

    private fun updateDeckDsp(deckId: DeckId, transform: (DeckUiState) -> DeckUiState) {
        updateDeck(deckId, transform)
        val snap = _uiState.value
        val deck = if (deckId == DeckId.A) snap.deckA else snap.deckB
        audioEngine.applyDeckDsp(deck, snap.masterDsp)
    }

    private fun updateBothDecksDsp(transform: (DeckUiState) -> DeckUiState) {
        _uiState.update { state ->
            state.copy(
                deckA = transform(state.deckA),
                deckB = transform(state.deckB)
            )
        }
        val snap = _uiState.value
        audioEngine.applyDeckDsp(snap.deckA, snap.masterDsp)
        audioEngine.applyDeckDsp(snap.deckB, snap.masterDsp)
    }

    private fun beatWindowMs(beats: Int, bpm: Float): Long {
        val msPerBeat = 60_000.0 / bpm.coerceIn(60f, 200f)
        return (beats * msPerBeat).toLong().coerceAtLeast(180L)
    }

    private fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            delay(2_400L)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    companion object {
        fun computeWrappedTrackIndex(currentIndex: Int, delta: Int, size: Int): Int {
            if (size <= 0) return -1
            if (currentIndex !in 0 until size) {
                return if (delta >= 0) 0 else size - 1
            }
            return ((currentIndex + delta) % size + size) % size
        }
    }
}
