package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckMediaMode
import com.example.model.DeckUiState
import com.example.model.YouTubePlaybackTier
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Provides persistent Deck A and Deck B YouTube mobile-watch WebView fallback controllers
 * across all 9 DJ Mixer skins so switching skins never reloads, pauses, or interrupts playback.
 */
val LocalDualDeckVideoHost = compositionLocalOf<DualDeckYouTubeHost?> { null }
val LocalIsVideoSuspended = compositionLocalOf { false }

@Stable
class DualDeckYouTubeHost(
    private val onTelemetry: (DeckId, Long, Long, Boolean) -> Unit = { _, _, _, _ -> }
) {
    private val slotA = DeckYouTubeSlot(DeckId.A, onTelemetry)
    private val slotB = DeckYouTubeSlot(DeckId.B, onTelemetry)

    private fun slotFor(deckId: DeckId): DeckYouTubeSlot =
        if (deckId == DeckId.A) slotA else slotB

    fun syncDeck(
        context: Context,
        deck: DeckUiState,
        effectiveVolume: Float,
        playbackRate: Float = 1.0f,
        isSuspended: Boolean
    ) {
        val slot = slotFor(deck.deckId)
        val videoState = deck.videoState
        val videoId = videoState?.youtubeVideoId?.takeIf {
            deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO &&
                videoState.playbackTier == YouTubePlaybackTier.MOBILE_WEB
        }
        if (videoId.isNullOrBlank()) {
            slot.clear()
            return
        }
        val vol0To100 = (effectiveVolume.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
        slot.sync(
            context = context,
            videoId = videoId,
            desiredPlaying = deck.isPlaying && !isSuspended,
            desiredVolume = vol0To100,
            desiredRate = playbackRate.coerceIn(0.5f, 2.0f),
            isSuspended = isSuspended
        )
    }

    fun seekDeck(deckId: DeckId, positionMs: Long) {
        slotFor(deckId).seekToMs(positionMs)
    }

    fun attachToContainer(
        context: Context,
        deckId: DeckId,
        videoId: String,
        container: FrameLayout,
        isSuspended: Boolean
    ) {
        val slot = slotFor(deckId)
        val wv = slot.ensureWebView(context, videoId)
        wv.visibility = if (isSuspended) View.GONE else View.VISIBLE
        if (wv.parent !== container) {
            (wv.parent as? ViewGroup)?.removeView(wv)
            container.removeAllViews()
            container.addView(
                wv,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    fun detachIfCurrent(deckId: DeckId, container: FrameLayout) {
        val slot = slotFor(deckId)
        val wv = slot.webView ?: return
        if (wv.parent === container) {
            container.removeView(wv)
        }
    }

    fun releaseAll() {
        slotA.clear()
        slotB.clear()
    }
}

private class DeckYouTubeSlot(
    val deckId: DeckId,
    private val onTelemetry: (DeckId, Long, Long, Boolean) -> Unit
) {
    var webView: WebView? = null
        private set
    var loadedVideoId: String? = null
        private set
    var isReady by mutableStateOf(false)
        private set

    private var desiredPlaying: Boolean = true
    private var desiredVolume0To100: Int = 85
    private var desiredPlaybackRate: Float = 1.0f
    private var lastSuspended: Boolean = false

    fun sync(
        context: Context,
        videoId: String,
        desiredPlaying: Boolean,
        desiredVolume: Int,
        desiredRate: Float,
        isSuspended: Boolean
    ) {
        this.desiredPlaying = desiredPlaying
        this.desiredVolume0To100 = desiredVolume
        this.desiredPlaybackRate = desiredRate

        val wv = ensureWebView(context, videoId)
        wv.visibility = if (isSuspended) View.GONE else View.VISIBLE

        if (isSuspended && !lastSuspended) {
            lastSuspended = true
            wv.post {
                wv.evaluateJavascript("if(window.pauseDeckVideo) window.pauseDeckVideo();", null)
                wv.onPause()
            }
            return
        }

        if (!isSuspended && lastSuspended) {
            lastSuspended = false
            wv.post { wv.onResume() }
        }

        if (!isSuspended) {
            dispatchControlJs(wv)
        }
    }

    fun seekToMs(positionMs: Long) {
        val wv = webView ?: return
        val seconds = (positionMs.coerceAtLeast(0L) / 1000.0)
        val formatted = String.format(Locale.US, "%.3f", seconds)
        wv.post {
            wv.evaluateJavascript("if(window.seekDeckVideo) window.seekDeckVideo($formatted);", null)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun ensureWebView(context: Context, videoId: String): WebView {
        val existing = webView
        if (existing != null) {
            if (loadedVideoId != videoId) {
                loadedVideoId = videoId
                isReady = false
                loadMobileWatchUrl(existing, videoId)
            }
            return existing
        }

        val created = WebView(context.applicationContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(AndroidColor.BLACK)

            val cookieMgr = CookieManager.getInstance()
            cookieMgr.setAcceptCookie(true)
            cookieMgr.setAcceptThirdPartyCookies(this, true)
            cookieMgr.setCookie("https://m.youtube.com", "SOCS=CAI; path=/")
            cookieMgr.setCookie("https://www.youtube.com", "SOCS=CAI; path=/")
            cookieMgr.setCookie("https://m.youtube.com", "CONSENSUS=YES+cb; path=/")

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = false
                displayZoomControls = false
                allowFileAccess = false
                userAgentString = CHROME_MOBILE_USER_AGENT
            }

            webChromeClient = object : WebChromeClient() {}

            addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun onTelemetry(positionMs: Long, durationMs: Long, playing: Boolean) {
                        onTelemetry(deckId, positionMs, durationMs, playing)
                    }
                },
                "SoundBoxYtBridge"
            )

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    if (request?.isForMainFrame == false) return false
                    val url = request?.url ?: return true
                    val host = url.host?.lowercase().orEmpty()
                    val isWatchUrl = host.endsWith("youtube.com") && url.path == "/watch"
                    val allowedAuthHost = host.endsWith("consent.youtube.com") ||
                        host.endsWith("accounts.google.com")
                    return !(isWatchUrl || allowedAuthHost)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null) {
                        isReady = true
                        view.post {
                            view.evaluateJavascript(
                                buildMobileWatchBridgeJs(
                                    initialVolume = desiredVolume0To100,
                                    initialPlaybackRate = desiredPlaybackRate,
                                    desiredPlaying = desiredPlaying
                                ),
                                null
                            )
                        }
                    }
                }
            }
        }

        webView = created
        loadedVideoId = videoId
        isReady = false
        loadMobileWatchUrl(created, videoId)
        return created
    }

    private fun loadMobileWatchUrl(wv: WebView, videoId: String) {
        wv.loadUrl(
            buildMobileWatchUrl(videoId),
            mapOf("Referer" to "https://m.youtube.com/")
        )
    }

    private fun dispatchControlJs(wv: WebView) {
        val script = buildDeckYouTubeControlJs(
            play = desiredPlaying,
            volumePercent = desiredVolume0To100,
            playbackRate = desiredPlaybackRate
        )
        wv.post { wv.evaluateJavascript(script, null) }
    }

    fun clear() {
        val wv = webView ?: return
        webView = null
        loadedVideoId = null
        isReady = false
        wv.post {
            runCatching {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.onPause()
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        }
    }

    companion object {
        private const val CHROME_MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}

/**
 * Compact, hardware-accelerated embedded mini video viewport rendered directly inside Deck A
 * or Deck B across all 9 DJ Mixer skins. Supports:
 * - Tier 1 (Primary): Local video, Stream URL, and resolved YouTube MP4/WebM streams rendered via
 *   Media3 [ExoPlayer] (`TextureView` center-crop + full PCM DSP EQ/Filter/Pitch/Crossfader/VU).
 * - Tier 2 (Fallback): Direct `m.youtube.com/watch` inside a persistent [DualDeckYouTubeHost]
 *   WebView with `<video>` DOM JS bridge so Error 152-4 never occurs and Deck A/B mix cleanly.
 */
@Composable
fun EmbeddedDeckVideoPlayer(
    deck: DeckUiState,
    exoPlayer: ExoPlayer,
    onOpenVideoPicker: () -> Unit,
    onSwitchToAudioMode: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    isSuspendedForOverlay: Boolean = LocalIsVideoSuspended.current,
    compactOverlay: Boolean = false
) {
    val videoState = deck.videoState ?: return
    val isDeckA = deck.deckId == DeckId.A
    val accent = if (isDeckA) DeckACyan else DeckBCrimson
    val deckTag = if (isDeckA) "deck_a" else "deck_b"
    val context = LocalContext.current
    val videoHost = LocalDualDeckVideoHost.current

    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(
                width = 1.2.dp,
                color = if (deck.isPlaying) accent.copy(alpha = 0.85f) else accent.copy(alpha = 0.45f),
                shape = shape
            )
            .testTag("${deckTag}_embedded_video_viewport")
    ) {
        when (deck.mediaMode) {
            DeckMediaMode.LOCAL_VIDEO -> {
                DeckExoTextureSurface(
                    exoPlayer = exoPlayer,
                    isSuspended = isSuspendedForOverlay,
                    modifier = Modifier.fillMaxSize()
                )
            }

            DeckMediaMode.YOUTUBE_VIDEO -> {
                when (videoState.playbackTier) {
                    YouTubePlaybackTier.EXO_STREAM -> {
                        DeckExoTextureSurface(
                            exoPlayer = exoPlayer,
                            isSuspended = isSuspendedForOverlay,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    YouTubePlaybackTier.RESOLVING, YouTubePlaybackTier.NONE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ConsoleBackgroundDeep, Color.Black)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.2.dp,
                                    color = accent
                                )
                                Text(
                                    text = stringResource(R.string.connecting_youtube_stream),
                                    color = TextSecondary,
                                    fontFamily = UiFontFamily,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    YouTubePlaybackTier.MOBILE_WEB -> {
                        val ytId = videoState.youtubeVideoId.orEmpty()
                        if (ytId.isNotBlank() && videoHost != null) {
                            var containerRef by remember { mutableStateOf<FrameLayout?>(null) }

                            DisposableEffect(deck.deckId, ytId) {
                                onDispose {
                                    containerRef?.let { container ->
                                        videoHost.detachIfCurrent(deck.deckId, container)
                                    }
                                    containerRef = null
                                }
                            }

                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    FrameLayout(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        containerRef = this
                                        videoHost.attachToContainer(
                                            context = context,
                                            deckId = deck.deckId,
                                            videoId = ytId,
                                            container = this,
                                            isSuspended = isSuspendedForOverlay
                                        )
                                    }
                                },
                                update = { container ->
                                    containerRef = container
                                    videoHost.attachToContainer(
                                        context = context,
                                        deckId = deck.deckId,
                                        videoId = ytId,
                                        container = container,
                                        isSuspended = isSuspendedForOverlay
                                    )
                                }
                            )
                        }
                    }
                }
            }

            DeckMediaMode.AUDIO -> Unit
        }

        // Sleek slim top control overlay inside the mini video frame
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)
                    )
                )
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val badgeText = when {
                videoState.isYouTube && videoState.playbackTier == YouTubePlaybackTier.EXO_STREAM -> "YT HD"
                videoState.isYouTube && videoState.playbackTier == YouTubePlaybackTier.RESOLVING -> "YT..."
                videoState.isYouTube -> "YT WEB"
                videoState.isRemoteStream -> "LIVE"
                else -> "VID"
            }
            val badgeColor = if (videoState.isYouTube) {
                if (videoState.playbackTier == YouTubePlaybackTier.EXO_STREAM) accent else FilterAmber
            } else {
                accent
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(badgeColor.copy(alpha = 0.22f))
                    .border(0.7.dp, badgeColor.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp
                )
            }

            Text(
                text = videoState.title,
                color = TextPrimary,
                fontFamily = UiFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compactOverlay) 8.sp else 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Play/Pause quick badge inside viewport
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleControlSurface.copy(alpha = 0.85f))
                    .border(0.7.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("${deckTag}_video_play_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (deck.isPlaying) R.string.pause_desc else R.string.play_desc),
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Pick another Video / YouTube
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleControlSurface.copy(alpha = 0.85f))
                    .border(0.7.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenVideoPicker)
                    .testTag("${deckTag}_video_swap_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.OndemandVideo,
                    contentDescription = stringResource(R.string.pick_video_youtube_desc),
                    tint = TextPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Toggle back to Audio Mode / Turntable View
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleControlSurface.copy(alpha = 0.85f))
                    .border(0.7.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onSwitchToAudioMode)
                    .padding(horizontal = 4.dp)
                    .testTag("${deckTag}_video_to_audio_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Audiotrack,
                        contentDescription = stringResource(R.string.switch_to_audio_mode_desc),
                        tint = accent,
                        modifier = Modifier.size(10.dp)
                    )
                    if (!compactOverlay) {
                        Text(
                            text = stringResource(R.string.audio_mode_short),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders an [ExoPlayer] video stream on a hardware-accelerated [TextureView] with
 * `RESIZE_MODE_ZOOM` center-crop scaling so the deck's video fills its mini viewport cleanly
 * without SurfaceView hole-punching artifacts when switching across the 9 DJ Mixer skins.
 */
@Composable
private fun DeckExoTextureSurface(
    exoPlayer: ExoPlayer,
    isSuspended: Boolean,
    modifier: Modifier = Modifier
) {
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var videoWidth by remember { mutableIntStateOf(exoPlayer.videoSize.width) }
    var videoHeight by remember { mutableIntStateOf(exoPlayer.videoSize.height) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoWidth = videoSize.width
                videoHeight = videoSize.height
                textureViewRef?.let { tv -> applyCenterCropMatrix(tv, videoWidth, videoHeight) }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    applyCenterCropMatrix(this, videoWidth, videoHeight)
                }
                textureViewRef = this
                exoPlayer.setVideoTextureView(this)
                applyCenterCropMatrix(this, videoWidth, videoHeight)
            }
        },
        update = { tv ->
            textureViewRef = tv
            tv.visibility = if (isSuspended) View.GONE else View.VISIBLE
            exoPlayer.setVideoTextureView(tv)
            applyCenterCropMatrix(tv, videoWidth, videoHeight)
        }
    )
}

private fun applyCenterCropMatrix(view: TextureView, videoW: Int, videoH: Int) {
    val viewW = view.width.toFloat()
    val viewH = view.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoW <= 0 || videoH <= 0) return

    val videoAspect = videoW.toFloat() / videoH.toFloat()
    val viewAspect = viewW / viewH
    var scaleX = 1f
    var scaleY = 1f
    if (videoAspect > viewAspect) {
        scaleX = videoAspect / viewAspect
    } else {
        scaleY = viewAspect / videoAspect
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewW * 0.5f, viewH * 0.5f)
    view.setTransform(matrix)
}

internal fun buildMobileWatchUrl(videoId: String): String =
    "https://m.youtube.com/watch?v=${videoId.trim()}"

internal fun buildDeckYouTubeControlJs(
    play: Boolean,
    volumePercent: Int,
    playbackRate: Float = 1.0f
): String {
    val safeVol = volumePercent.coerceIn(0, 100)
    val safeRate = String.format(Locale.US, "%.3f", playbackRate.coerceIn(0.5f, 2.0f))
    val playCall = if (play) "window.playDeckVideo();" else "window.pauseDeckVideo();"
    return """
        (function() {
          if (typeof window.setDeckVolume === 'function') window.setDeckVolume($safeVol);
          if (typeof window.setDeckPlaybackRate === 'function') window.setDeckPlaybackRate($safeRate);
          if (typeof window.${if (play) "playDeckVideo" else "pauseDeckVideo"} === 'function') $playCall
        })();
    """.trimIndent()
}

internal fun buildMobileWatchBridgeJs(
    initialVolume: Int,
    initialPlaybackRate: Float = 1.0f,
    desiredPlaying: Boolean
): String {
    val safeVol = initialVolume.coerceIn(0, 100)
    val safeRate = String.format(Locale.US, "%.3f", initialPlaybackRate.coerceIn(0.5f, 2.0f))
    return """
        (function() {
          try {
            var styleId = '__sb_mobile_crop_style';
            function injectStyle() {
              if (!document.getElementById(styleId) && document.head) {
                var st = document.createElement('style');
                st.id = styleId;
                st.textContent = 'ytm-mobile-topbar-renderer, ytm-item-section-renderer, .related-chips-slot-wrapper, ytm-engagement-panel-section-list-renderer, ytm-autonav-bar, .mobile-topbar-header, #header-bar, ytm-pivot-bar-renderer, ytm-mealbar-promo-renderer, ytm-consent-bump-v2-lightbox, .ytp-chrome-top, .ytp-chrome-bottom { display: none !important; opacity: 0 !important; pointer-events: none !important; } body, html { background: #000 !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; } .html5-video-player, #player-container-id, #movie_player, video { position: fixed !important; top: 0 !important; left: 0 !important; width: 100vw !important; height: 100vh !important; max-width: 100vw !important; max-height: 100vh !important; z-index: 999999 !important; background: #000 !important; object-fit: cover !important; }';
                document.head.appendChild(st);
              }
            }
            injectStyle();

            window.__sbDesiredPlaying = ${if (desiredPlaying) "true" else "false"};
            window.__sbTargetVol = $safeVol;
            window.__sbTargetRate = $safeRate;

            function applyStateToVideo(v) {
              if (!v) return;
              try {
                var targetVol = Math.max(0, Math.min(1, window.__sbTargetVol / 100.0));
                if (Math.abs(v.volume - targetVol) > 0.01) v.volume = targetVol;
                var wantMute = (window.__sbTargetVol <= 0);
                if (v.muted !== wantMute) v.muted = wantMute;
                if (Math.abs(v.playbackRate - window.__sbTargetRate) > 0.01) {
                  v.playbackRate = window.__sbTargetRate;
                }
              } catch(e) {}
            }

            function dismissOverlays() {
              var selectors = [
                '.ytp-unmute',
                '.ytm-mute-button',
                '.ytp-large-play-button',
                'button[aria-label*="Unmute" i]',
                'button[aria-label*="Tap to unmute" i]',
                'button[aria-label="Play"]'
              ];
              for (var i = 0; i < selectors.length; i++) {
                var btn = document.querySelector(selectors[i]);
                if (btn && btn.offsetParent !== null) {
                  try { btn.click(); } catch(e) {}
                }
              }
            }

            window.setDeckVolume = function(vol) {
              window.__sbTargetVol = Math.max(0, Math.min(100, vol));
              applyStateToVideo(document.querySelector('video'));
            };

            window.setDeckPlaybackRate = function(rate) {
              window.__sbTargetRate = Math.max(0.5, Math.min(2.0, rate));
              applyStateToVideo(document.querySelector('video'));
            };

            window.seekDeckVideo = function(sec) {
              var v = document.querySelector('video');
              if (v && isFinite(sec)) {
                try { v.currentTime = Math.max(0, sec); } catch(e) {}
              }
            };

            window.playDeckVideo = function() {
              window.__sbDesiredPlaying = true;
              dismissOverlays();
              var v = document.querySelector('video');
              if (v) {
                applyStateToVideo(v);
                try {
                  var pr = v.play();
                  if (pr && pr.catch) pr.catch(function(){});
                } catch(e) {}
              }
            };

            window.pauseDeckVideo = function() {
              window.__sbDesiredPlaying = false;
              var v = document.querySelector('video');
              if (v) {
                try { v.pause(); } catch(e) {}
              }
            };

            function hookVideo() {
              injectStyle();
              var v = document.querySelector('video');
              if (!v) return;
              if (!v.__sbHooked) {
                v.__sbHooked = true;
                v.addEventListener('pause', function() {
                  if (window.__sbDesiredPlaying && !v.ended) {
                    setTimeout(function() {
                      if (window.__sbDesiredPlaying && v.paused && !v.ended) {
                        var pr = v.play();
                        if (pr && pr.catch) pr.catch(function(){});
                      }
                    }, 120);
                  }
                });
              }
              applyStateToVideo(v);
            }

            if (!window.__sbObserverInstalled && document.documentElement) {
              window.__sbObserverInstalled = true;
              var obs = new MutationObserver(function() { hookVideo(); });
              obs.observe(document.documentElement, { childList: true, subtree: true });
            }

            if (!window.__sbSyncInterval) {
              window.__sbSyncInterval = setInterval(function() {
                hookVideo();
                var v = document.querySelector('video');
                if (v) {
                  if (window.__sbDesiredPlaying) {
                    dismissOverlays();
                    if (v.paused && !v.ended) {
                      try {
                        var pr = v.play();
                        if (pr && pr.catch) pr.catch(function(){});
                      } catch(e) {}
                    }
                  } else if (!v.paused) {
                    try { v.pause(); } catch(e) {}
                  }
                  if (window.SoundBoxYtBridge && window.SoundBoxYtBridge.onTelemetry) {
                    var posMs = Math.round((v.currentTime || 0) * 1000);
                    var durMs = Math.round((isFinite(v.duration) ? v.duration : 0) * 1000);
                    var isPlaying = !v.paused && !v.ended;
                    window.SoundBoxYtBridge.onTelemetry(posMs, durMs, isPlaying);
                  }
                }
              }, 150);
            }

            hookVideo();
            if (window.__sbDesiredPlaying) window.playDeckVideo();
          } catch(e) {}
        })();
    """.trimIndent()
}
