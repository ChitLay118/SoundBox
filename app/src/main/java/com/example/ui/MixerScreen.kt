package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RemoteAppStatus
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.MediaPickerTab
import com.example.model.MixerSkin
import com.example.model.MixerUiState
import com.example.model.MusicSourceTab
import com.example.ui.components.AnimatedNovanexRgbBadge
import com.example.ui.components.CenterMixerConsole
import com.example.ui.components.DeckPanel
import com.example.ui.components.DualDeckPersistentVideoLayer
import com.example.ui.components.DualDeckViewportRegistry
import com.example.ui.components.DualDeckYouTubeHost
import com.example.ui.components.LocalDeckViewportRegistry
import com.example.ui.components.LocalDualDeckVideoHost
import com.example.ui.components.LocalIsVideoSuspended
import com.example.ui.components.ScreenMenuPopup
import com.example.ui.components.ScreenWebViewOverlay
import com.example.ui.modals.ContactLinksDialog
import com.example.ui.modals.LocalTrackPickerDialog
import com.example.ui.modals.MaintenanceLockOverlay
import com.example.ui.modals.MasterSettingsDialog
import com.example.ui.modals.PermissionsRationaleDialog
import com.example.ui.modals.UpdateAvailableDialog
import com.example.ui.skins.CyberWaveMixerUi
import com.example.ui.skins.DigitalLcdRack14MixerUi
import com.example.ui.skins.FlagshipTourRack15MixerUi
import com.example.ui.skins.FullFaderMixerUi
import com.example.ui.skins.GraphicEq14BandMixerUi
import com.example.ui.skins.HybridArcMixerUi
import com.example.ui.skins.MatrixLedMixerUi
import com.example.ui.skins.NaComsonStack13MixerUi
import com.example.ui.skins.NeonJogMixerUi
import com.example.ui.skins.ProAmpRack10MixerUi
import com.example.ui.skins.StudioRackMixerUi
import com.example.ui.skins.TourAmpRack11MixerUi
import com.example.ui.skins.TourAmpRack12MixerUi
import com.example.ui.skins.VortexArcMixerUi
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import com.example.viewmodel.AppControlUiState
import com.example.viewmodel.MixerViewModel

/**
 * Primary landscape Dual-Deck DJ Audio Mixer screen with a minimal top bar
 * (App Title, center "Screen" HTML drawer button, Master EQ icon, Fullscreen toggle),
 * pure symmetrical Deck A / Center Console / Deck B layout, and full-overlay WebView viewer.
 */
@Composable
fun MixerScreen(
    uiState: MixerUiState,
    appControlState: AppControlUiState,
    viewModel: MixerViewModel,
    onPickHtmlScreen: () -> Unit,
    onPickAudioFile: (DeckId) -> Unit,
    onPickPhoneVideo: (DeckId) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenContactLinks: () -> Unit,
    onDismissContactLinks: () -> Unit,
    onCheckUpdate: () -> Unit,
    onStartOrInstallUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallApk: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val viewportRegistry = remember { DualDeckViewportRegistry() }
    val videoHost = remember(viewModel) {
        DualDeckYouTubeHost { deckId, positionMs, durationMs, actualPlaying ->
            viewModel.onYouTubeWebTelemetry(deckId, positionMs, durationMs, actualPlaying)
        }
    }
    val isVideoSuspended = (uiState.activeScreen != null) || appControlState.isMaintenanceLocked
    val ytVolA = viewModel.effectiveYoutubeVolume(DeckId.A)
    val ytVolB = viewModel.effectiveYoutubeVolume(DeckId.B)
    val ytRateA = viewModel.effectivePlaybackRate(DeckId.A)
    val ytRateB = viewModel.effectivePlaybackRate(DeckId.B)
    val webDspA = viewModel.effectiveWebDspFor(DeckId.A)
    val webDspB = viewModel.effectiveWebDspFor(DeckId.B)

    LaunchedEffect(viewModel, videoHost) {
        viewModel.webSeekEvents.collect { (deckId, targetMs) ->
            videoHost.seekDeck(deckId, targetMs)
        }
    }

    LaunchedEffect(
        uiState.deckA.mediaMode,
        uiState.deckA.videoState?.youtubeVideoId,
        uiState.deckA.videoState?.playbackTier,
        uiState.deckA.isPlaying,
        ytVolA,
        ytRateA,
        webDspA,
        isVideoSuspended
    ) {
        videoHost.syncDeck(
            context = context,
            deck = uiState.deckA,
            effectiveVolume = ytVolA,
            playbackRate = ytRateA,
            dspState = webDspA,
            isSuspended = isVideoSuspended
        )
    }

    LaunchedEffect(
        uiState.deckB.mediaMode,
        uiState.deckB.videoState?.youtubeVideoId,
        uiState.deckB.videoState?.playbackTier,
        uiState.deckB.isPlaying,
        ytVolB,
        ytRateB,
        webDspB,
        isVideoSuspended
    ) {
        videoHost.syncDeck(
            context = context,
            deck = uiState.deckB,
            effectiveVolume = ytVolB,
            playbackRate = ytRateB,
            dspState = webDspB,
            isSuspended = isVideoSuspended
        )
    }

    DisposableEffect(Unit) {
        onDispose { videoHost.releaseAll() }
    }

    val insetModifier = if (uiState.isFullscreen) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
    } else {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    }

    CompositionLocalProvider(
        LocalDualDeckVideoHost provides videoHost,
        LocalDeckViewportRegistry provides viewportRegistry,
        LocalIsVideoSuspended provides isVideoSuspended
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ConsoleBackground)
                .then(insetModifier)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Minimal Top Bar: Title + Contact & Update (left), Screen switcher (center), Animated RGB NOVANEX + Master EQ & Fullscreen (right)
                MinimalTopBar(
                    activeSkin = uiState.activeSkin,
                    savedScreenCount = uiState.savedScreens.size,
                    screenMenuExpanded = uiState.showScreenMenu,
                    isFullscreen = uiState.isFullscreen,
                    isCheckingUpdate = appControlState.isCheckingConfig,
                    updateAvailable = appControlState.updateAvailable,
                    onOpenContactLinks = onOpenContactLinks,
                    onCheckUpdate = onCheckUpdate,
                    onToggleScreenMenu = { viewModel.setScreenMenuVisible(!uiState.showScreenMenu) },
                    screenMenuContent = {},
                    onOpenMasterSettings = { viewModel.setMasterSettingsVisible(true) },
                    onToggleFullscreen = { viewModel.toggleFullscreen() }
                )

                // Instantaneously switch between all 15 DJ Mixer skins while sharing the live audio & video engines
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            viewportRegistry.updateContainerOrigin(pos.x, pos.y)
                        }
                ) {
                    when (uiState.activeSkin) {
                        MixerSkin.CLASSIC_VINYL -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                DeckPanel(
                                    deck = uiState.deckA,
                                    exoPlayer = viewModel.exoPlayerFor(DeckId.A),
                                    libraryCount = if (uiState.deckA.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                                        uiState.remoteCatalogTracks.isNotEmpty()
                                    ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                                    effectiveBpm = viewModel.effectiveBpmFor(uiState.deckA),
                                    onOpenTrackPicker = { viewModel.setTrackPickerDeck(DeckId.A) },
                                    onOpenVideoPicker = {
                                        viewModel.openDeckMediaPicker(
                                            DeckId.A,
                                            if (uiState.deckA.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                            else MediaPickerTab.PHONE_VIDEOS
                                        )
                                    },
                                    onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.A) },
                                    onSwipeTrack = { delta -> viewModel.switchTrack(DeckId.A, delta) },
                                    onSeekFraction = { viewModel.seekDeckFraction(DeckId.A, it) },
                                    onScratchStart = { viewModel.onScratchStart(DeckId.A) },
                                    onScratchDelta = { viewModel.onScratchDelta(DeckId.A, it) },
                                    onScratchEnd = { viewModel.onScratchEnd(DeckId.A) },
                                    onXyMove = { x, y -> viewModel.onXyPadMove(DeckId.A, x, y) },
                                    onXyRelease = { viewModel.onXyPadRelease(DeckId.A) },
                                    onToggleShiftLock = { viewModel.toggleShiftLock(DeckId.A) },
                                    onSelectFx = { viewModel.selectDeckFx(DeckId.A, it) },
                                    onStepLoopBeats = { viewModel.stepLoopBeats(DeckId.A, it) },
                                    onToggleLoop = { viewModel.toggleLoop(DeckId.A) },
                                    onTogglePlayPause = { viewModel.togglePlayPause(DeckId.A) },
                                    modifier = Modifier.weight(0.365f)
                                )

                                CenterMixerConsole(
                                    deckA = uiState.deckA,
                                    deckB = uiState.deckB,
                                    masterBpm = uiState.masterBpm,
                                    beatStep = uiState.beatStep,
                                    keyLockEnabled = uiState.keyLockEnabled,
                                    crossfader = uiState.crossfader,
                                    onTapTempo = { viewModel.tapTempo() },
                                    onNudgeBpm = { viewModel.nudgeBpm(it) },
                                    onToggleSyncA = { viewModel.toggleSync(DeckId.A) },
                                    onToggleSyncB = { viewModel.toggleSync(DeckId.B) },
                                    onToggleKeyLock = { viewModel.toggleKeyLock() },
                                    onEqHighA = { viewModel.setDeckEqHigh(DeckId.A, it) },
                                    onEqMidA = { viewModel.setDeckEqMid(DeckId.A, it) },
                                    onEqLowA = { viewModel.setDeckEqLow(DeckId.A, it) },
                                    onFilterA = { viewModel.setDeckFilter(DeckId.A, it) },
                                    onEqHighB = { viewModel.setDeckEqHigh(DeckId.B, it) },
                                    onEqMidB = { viewModel.setDeckEqMid(DeckId.B, it) },
                                    onEqLowB = { viewModel.setDeckEqLow(DeckId.B, it) },
                                    onFilterB = { viewModel.setDeckFilter(DeckId.B, it) },
                                    onVolumeA = { viewModel.setDeckVolume(DeckId.A, it) },
                                    onVolumeB = { viewModel.setDeckVolume(DeckId.B, it) },
                                    onCrossfaderChange = { viewModel.setCrossfader(it) },
                                    modifier = Modifier.weight(0.27f)
                                )

                                DeckPanel(
                                    deck = uiState.deckB,
                                    exoPlayer = viewModel.exoPlayerFor(DeckId.B),
                                    libraryCount = if (uiState.deckB.sourceTab == MusicSourceTab.ONLINE_CATALOG &&
                                        uiState.remoteCatalogTracks.isNotEmpty()
                                    ) uiState.remoteCatalogTracks.size else uiState.localTracks.size,
                                    effectiveBpm = viewModel.effectiveBpmFor(uiState.deckB),
                                    onOpenTrackPicker = { viewModel.setTrackPickerDeck(DeckId.B) },
                                    onOpenVideoPicker = {
                                        viewModel.openDeckMediaPicker(
                                            DeckId.B,
                                            if (uiState.deckB.mediaMode == DeckMediaMode.YOUTUBE_VIDEO) MediaPickerTab.YOUTUBE_SEARCH
                                            else MediaPickerTab.PHONE_VIDEOS
                                        )
                                    },
                                    onToggleVideoViewport = { viewModel.toggleDeckVideoViewport(DeckId.B) },
                                    onSwipeTrack = { delta -> viewModel.switchTrack(DeckId.B, delta) },
                                    onSeekFraction = { viewModel.seekDeckFraction(DeckId.B, it) },
                                    onScratchStart = { viewModel.onScratchStart(DeckId.B) },
                                    onScratchDelta = { viewModel.onScratchDelta(DeckId.B, it) },
                                    onScratchEnd = { viewModel.onScratchEnd(DeckId.B) },
                                    onXyMove = { x, y -> viewModel.onXyPadMove(DeckId.B, x, y) },
                                    onXyRelease = { viewModel.onXyPadRelease(DeckId.B) },
                                    onToggleShiftLock = { viewModel.toggleShiftLock(DeckId.B) },
                                    onSelectFx = { viewModel.selectDeckFx(DeckId.B, it) },
                                    onStepLoopBeats = { viewModel.stepLoopBeats(DeckId.B, it) },
                                    onToggleLoop = { viewModel.toggleLoop(DeckId.B) },
                                    onTogglePlayPause = { viewModel.togglePlayPause(DeckId.B) },
                                    modifier = Modifier.weight(0.365f)
                                )
                            }
                        }

                    MixerSkin.NEON_JOG_SPECTRUM -> NeonJogMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.FULL_FADER_STRIP -> FullFaderMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.STUDIO_CLUB_RACK -> StudioRackMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.CYBER_WAVE_DUAL -> CyberWaveMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.HYBRID_PAD_ARC -> HybridArcMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.VORTEX_ARC_HEXPAD -> VortexArcMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.MATRIX_LED_DUAL -> MatrixLedMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.GRAPHIC_EQ_14BAND -> GraphicEq14BandMixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.PRO_POWER_AMP_RACK -> ProAmpRack10MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.TOUR_AMP_RACK_11 -> TourAmpRack11MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.PRO_DISTRIBUTOR_RACK_12 -> TourAmpRack12MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.NA_COMSON_STACK_13 -> NaComsonStack13MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.DIGITAL_LCD_PRO_RACK_14 -> DigitalLcdRack14MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    MixerSkin.FLAGSHIP_TOURING_RACK_15 -> FlagshipTourRack15MixerUi(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                DualDeckPersistentVideoLayer(
                    deckA = uiState.deckA,
                    deckB = uiState.deckB,
                    exoPlayerA = viewModel.exoPlayerFor(DeckId.A),
                    exoPlayerB = viewModel.exoPlayerFor(DeckId.B),
                    registry = viewportRegistry,
                    isSuspended = isVideoSuspended,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // In-window "Screen" switcher menu overlay (renders over mixer & video layers without a PopupWindow)
        ScreenMenuPopup(
            expanded = uiState.showScreenMenu,
            activeSkin = uiState.activeSkin,
            screens = uiState.savedScreens,
            onDismiss = { viewModel.setScreenMenuVisible(false) },
            onSelectSkin = { skin -> viewModel.selectMixerSkin(skin) },
            onAddScreen = {
                viewModel.setScreenMenuVisible(false)
                onPickHtmlScreen()
            },
            onSelectScreen = { viewModel.openScreen(it) },
            onDeleteScreen = { viewModel.deleteScreen(it) }
        )

        // Dedicated full-overlay HTML Screen Viewer (DJ mixer audio & embedded videos are suspended while open)
        val activeScreen = uiState.activeScreen
        val activeHtml = uiState.activeScreenHtml
        if (activeScreen != null && activeHtml != null) {
            ScreenWebViewOverlay(
                screen = activeScreen,
                htmlContent = activeHtml,
                allowedRootCanonicalPath = viewModel.screensRootCanonicalPath,
                isZoomLocked = activeScreen.id in uiState.lockedZoomScreenIds,
                savedZoomPercent = uiState.screenZoomPercentById[activeScreen.id] ?: 100,
                onToggleZoomLock = { viewModel.toggleScreenZoomLock(activeScreen.id) },
                onZoomPercentChanged = { pct -> viewModel.updateScreenZoomPercent(activeScreen.id, pct) },
                onBackToMixer = { viewModel.closeScreen() }
            )
        }

        // Maintenance Lock / Kill-Switch overlay takes highest priority
        if (appControlState.isMaintenanceLocked) {
            MaintenanceLockOverlay(
                status = appControlState.config?.appStatus ?: RemoteAppStatus(),
                isChecking = appControlState.isCheckingConfig,
                onRetry = onCheckUpdate,
                onContact = onOpenExternalUrl
            )
        }

        // Compact floating feedback toast pill
        val activeStatusMessage = appControlState.statusMessage ?: uiState.statusMessage
        AnimatedVisibility(
            visible = !activeStatusMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ConsoleElevatedCard.copy(alpha = 0.94f))
                    .border(1.dp, DeckACyan.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeStatusMessage.orEmpty(),
                    color = TextPrimary,
                    fontFamily = UiFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    }

    // Unified Per-Deck Media Picker modal (Phone Music + Online Music + Phone Videos + YouTube Search + Stream URL)
    val pickerDeck = uiState.trackPickerDeck
    if (pickerDeck != null) {
        LocalTrackPickerDialog(
            targetDeck = pickerDeck,
            selectedTab = uiState.selectedPickerTab,
            localTracks = uiState.localTracks,
            isScanningLocal = uiState.isScanningTracks,
            hasAudioPermission = uiState.permissions.hasAudioPermission,
            remoteTracks = uiState.remoteCatalogTracks,
            isLoadingCatalog = uiState.isLoadingCatalog,
            catalogError = uiState.catalogError,
            downloadStates = uiState.downloadStates,
            localVideos = uiState.localVideos,
            isScanningVideos = uiState.isScanningVideos,
            youtubeQuery = uiState.youtubeSearchQuery,
            youtubeResults = uiState.youtubeResults,
            isSearchingYouTube = uiState.isSearchingYouTube,
            youtubeSearchError = uiState.youtubeSearchError,
            loadedUriA = uiState.deckA.track?.uriString,
            loadedUriB = uiState.deckB.track?.uriString,
            loadedRemoteIdA = uiState.deckA.track?.remoteCatalogId,
            loadedRemoteIdB = uiState.deckB.track?.remoteCatalogId,
            loadedVideoUriA = uiState.deckA.videoState?.uriString,
            loadedVideoUriB = uiState.deckB.videoState?.uriString,
            loadedYoutubeIdA = uiState.deckA.videoState?.youtubeVideoId,
            loadedYoutubeIdB = uiState.deckB.videoState?.youtubeVideoId,
            onSelectTab = { viewModel.selectPickerTab(it) },
            onSelectLocalForDeck = { deckId, track ->
                viewModel.loadTrackOnDeck(deckId, track, autoPlay = false)
                viewModel.setTrackPickerDeck(null)
            },
            onSelectCatalogForDeck = { deckId, remoteTrack ->
                viewModel.loadCatalogTrackOnDeck(deckId, remoteTrack, autoPlay = false)
                viewModel.setTrackPickerDeck(null)
            },
            onDownloadCatalogTrack = { viewModel.downloadCatalogTrack(it) },
            onSelectVideoForDeck = { deckId, video ->
                viewModel.playLocalVideoOnDeck(deckId, video)
            },
            onSelectYouTubeForDeck = { deckId, ytResult ->
                viewModel.playYouTubeResultOnDeck(deckId, ytResult)
            },
            onPlayYouTubeIdForDeck = { deckId, videoId, titleOverride ->
                viewModel.playYouTubeVideoIdOnDeck(deckId, videoId, titleOverride)
            },
            onPlayStreamUrlForDeck = { deckId, streamUrl ->
                viewModel.playStreamVideoUrlOnDeck(deckId, streamUrl)
            },
            onYouTubeQueryChange = { viewModel.updateYouTubeQuery(it) },
            onSubmitYouTubeSearch = { query -> viewModel.submitYouTubeSearch(query, pickerDeck) },
            onBrowseAudioFile = { onPickAudioFile(pickerDeck) },
            onBrowsePhoneVideo = { onPickPhoneVideo(pickerDeck) },
            onRefreshActiveTab = {
                when (uiState.selectedPickerTab) {
                    MediaPickerTab.ONLINE_MUSIC -> viewModel.loadOnlineCatalog(forceRefresh = true)
                    MediaPickerTab.PHONE_VIDEOS -> viewModel.refreshLocalVideos()
                    MediaPickerTab.PHONE_MUSIC -> viewModel.refreshLocalLibrary(autoCueEmptyDecks = false)
                    MediaPickerTab.YOUTUBE_SEARCH -> {
                        val q = uiState.youtubeSearchQuery.ifBlank { "Myanmar DJ Remix" }
                        viewModel.submitYouTubeSearch(q, pickerDeck)
                    }
                    MediaPickerTab.DIRECT_URL -> Unit
                }
            },
            onRequestPermission = onRequestPermissions,
            onDismiss = { viewModel.setTrackPickerDeck(null) }
        )
    }

    // Master EQ & DSP settings modal
    if (uiState.showMasterSettings) {
        MasterSettingsDialog(
            dspState = uiState.masterDsp,
            onApplyPreset = { viewModel.applyMasterPreset(it) },
            onBandChange = { idx, value -> viewModel.setMasterEqBand(idx, value) },
            onBassBoostChange = { viewModel.setMasterBassBoost(it) },
            onVirtualizerChange = { viewModel.setMasterVirtualizer(it) },
            onReverbChange = { viewModel.setMasterReverb(it) },
            onLimiterToggle = { viewModel.setMasterLimiter(it) },
            onResetFlat = { viewModel.resetMasterDspFlat() },
            onDismiss = { viewModel.setMasterSettingsVisible(false) }
        )
    }

    // Runtime permission explanation fallback dialog
    if (uiState.showPermissionDialog && !appControlState.isMaintenanceLocked) {
        PermissionsRationaleDialog(
            permissions = uiState.permissions,
            onRequestPermissions = {
                viewModel.setPermissionDialogVisible(false)
                onRequestPermissions()
            },
            onOpenAppSettings = {
                viewModel.setPermissionDialogVisible(false)
                onOpenAppSettings()
            },
            onDismiss = { viewModel.setPermissionDialogVisible(false) }
        )
    }

    // Contact & Official Community Channels dialog
    if (appControlState.showContactDialog && !appControlState.isMaintenanceLocked) {
        ContactLinksDialog(
            onOpenUrl = onOpenExternalUrl,
            onDismiss = onDismissContactLinks
        )
    }

    // Remote App Update prompt (Optional or Force Update)
    val remoteUpdate = appControlState.config?.appUpdate
    if (appControlState.showUpdateDialog && !appControlState.isMaintenanceLocked && remoteUpdate != null) {
        UpdateAvailableDialog(
            update = remoteUpdate,
            downloadState = appControlState.downloadState,
            needsInstallPermission = appControlState.needsInstallPermission,
            onStartOrInstallUpdate = onStartOrInstallUpdate,
            onCancelDownload = onCancelUpdateDownload,
            onRequestInstallPermission = onRequestInstallPermission,
            onInstallApk = onInstallApk,
            onOpenBrowser = onOpenExternalUrl,
            onDismiss = onDismissUpdateDialog
        )
    }
}

@Composable
private fun MinimalTopBar(
    activeSkin: MixerSkin,
    savedScreenCount: Int,
    screenMenuExpanded: Boolean,
    isFullscreen: Boolean,
    isCheckingUpdate: Boolean,
    updateAvailable: Boolean,
    onOpenContactLinks: () -> Unit,
    onCheckUpdate: () -> Unit,
    onToggleScreenMenu: () -> Unit,
    screenMenuContent: @Composable () -> Unit,
    onOpenMasterSettings: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(ConsoleDeckSurface)
    ) {
        val isCompactPortrait = maxWidth < 520.dp
        val chipWidth = if (isCompactPortrait) 38.dp else 36.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactPortrait) 48.dp else 42.dp)
                .padding(horizontal = if (isCompactPortrait) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isCompactPortrait) Arrangement.SpaceBetween else Arrangement.Start
        ) {
            // Left zone: App Title + Contact icon + Update Check icon
            Row(
                modifier = if (isCompactPortrait) Modifier.weight(1f, fill = false) else Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompactPortrait) 6.dp else 8.dp)
                            .clip(CircleShape)
                            .background(DeckACyan)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactPortrait) 12.sp else 15.5.sp,
                        letterSpacing = if (isCompactPortrait) 0.2.sp else 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(if (isCompactPortrait) 6.dp else 12.dp))

                TopBarIconChip(
                    tag = "contact_links_button",
                    chipWidth = chipWidth,
                    onClick = onOpenContactLinks
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = stringResource(R.string.contact_button_desc),
                        tint = DeckACyan,
                        modifier = Modifier.size(if (isCompactPortrait) 15.dp else 16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(if (isCompactPortrait) 4.dp else 6.dp))

                TopBarIconChip(
                    tag = "check_update_button",
                    chipWidth = chipWidth,
                    onClick = onCheckUpdate
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = DeckACyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = stringResource(R.string.check_update_desc),
                                tint = if (updateAvailable) FilterAmber else TextPrimary,
                                modifier = Modifier.size(if (isCompactPortrait) 15.dp else 16.dp)
                            )
                        }
                        if (updateAvailable && !isCheckingUpdate) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(FilterAmber)
                            )
                        }
                    }
                }
            }

            // Center-top: Unified "Screen" switcher button (10 DJ Layouts + HTML Screens)
            Box(
                modifier = Modifier.height(if (isCompactPortrait) 48.dp else 40.dp),
                contentAlignment = Alignment.Center
            ) {
                val buttonShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .height(if (isCompactPortrait) 48.dp else 40.dp)
                        .clickable(onClick = onToggleScreenMenu)
                        .testTag("screen_menu_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .height(31.dp)
                            .clip(buttonShape)
                            .background(
                                if (screenMenuExpanded) DeckACyan.copy(alpha = 0.24f)
                                else ConsoleControlSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (screenMenuExpanded) DeckACyan else DeckACyan.copy(alpha = 0.58f),
                                shape = buttonShape
                            )
                            .padding(horizontal = if (isCompactPortrait) 8.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WebAsset,
                            contentDescription = stringResource(R.string.screen_button_desc),
                            tint = DeckACyan,
                            modifier = Modifier.size(14.dp)
                        )
                        if (!isCompactPortrait) {
                            Text(
                                text = stringResource(R.string.screen_button_label),
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ConsoleBackgroundDeep)
                                .border(0.8.dp, DeckACyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 5.dp, vertical = 0.5.dp)
                        ) {
                            Text(
                                text = if (savedScreenCount > 0) "S${activeSkin.number}·$savedScreenCount" else "S${activeSkin.number}",
                                color = DeckACyan,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                screenMenuContent()
            }

            // Right zone: Animated RGB NOVANEX badge centered in the open gap + Master Settings & Fullscreen
            Row(
                modifier = if (isCompactPortrait) Modifier else Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (!isCompactPortrait) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedNovanexRgbBadge()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 6.dp)
                ) {
                    TopBarIconChip(
                        tag = "master_settings_button",
                        chipWidth = chipWidth,
                        onClick = onOpenMasterSettings
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.master_settings_desc),
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCompactPortrait) 16.dp else 17.dp)
                        )
                    }
                    TopBarIconChip(
                        tag = "fullscreen_toggle_button",
                        chipWidth = chipWidth,
                        onClick = onToggleFullscreen
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = stringResource(R.string.fullscreen_toggle_desc),
                            tint = TextPrimary,
                            modifier = Modifier.size(if (isCompactPortrait) 17.dp else 18.dp)
                        )
                    }
                }
            }
        }

        // Hairline bottom rail bezel
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(ConsoleBorder)
        )
    }
}

@Composable
private fun TopBarIconChip(
    tag: String,
    chipWidth: androidx.compose.ui.unit.Dp = 36.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .width(chipWidth)
            .height(40.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = chipWidth, height = 30.dp)
                .clip(shape)
                .background(ConsoleControlSurface)
                .border(1.dp, ConsoleBorder, shape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
