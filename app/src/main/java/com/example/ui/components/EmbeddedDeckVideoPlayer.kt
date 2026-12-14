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
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.UiFontFamily
import kotlin.math.roundToInt

/**
 * Provides persistent Deck A and Deck B YouTube WebView controllers across all 9 DJ Mixer skins
 * so switching skins never reloads, pauses, or interrupts video playback.
 */
val LocalDualDeckVideoHost = compositionLocalOf<DualDeckYouTubeHost?> { null }
val LocalIsVideoSuspended = compositionLocalOf { false }

@Stable
class DualDeckYouTubeHost {
    private val slotA = DeckYouTubeSlot(DeckId.A)
    private val slotB = DeckYouTubeSlot(DeckId.B)

    private fun slotFor(deckId: DeckId): DeckYouTubeSlot =
        if (deckId == DeckId.A) slotA else slotB

    fun syncDeck(
        context: Context,
        deck: DeckUiState,
        effectiveVolume: Float,
        isSuspended: Boolean
    ) {
        val slot = slotFor(deck.deckId)
        val videoId = deck.videoState?.youtubeVideoId?.takeIf {
            deck.mediaMode == DeckMediaMode.YOUTUBE_VIDEO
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
            isSuspended = isSuspended
        )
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

    fun fallbackStageFor(deckId: DeckId): Int = slotFor(deckId).fallbackStage

    fun releaseAll() {
        slotA.clear()
        slotB.clear()
    }
}

private class DeckYouTubeSlot(val deckId: DeckId) {
    var webView: WebView? = null
        private set
    var loadedVideoId: String? = null
        private set
    var fallbackStage by mutableIntStateOf(0)
        private set
    var isReady by mutableStateOf(false)
        private set

    private var desiredPlaying: Boolean = true
    private var desiredVolume0To100: Int = 85
    private var lastSuspended: Boolean = false

    fun sync(
        context: Context,
        videoId: String,
        desiredPlaying: Boolean,
        desiredVolume: Int,
        isSuspended: Boolean
    ) {
        this.desiredPlaying = desiredPlaying
        this.desiredVolume0To100 = desiredVolume

        val wv = ensureWebView(context, videoId)
        wv.visibility = if (isSuspended) View.GONE else View.VISIBLE

        if (isSuspended && !lastSuspended) {
            lastSuspended = true
            wv.post {
                wv.evaluateJavascript("if(window.pauseDeckVideo) pauseDeckVideo();", null)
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

    @SuppressLint("SetJavaScriptEnabled")
    fun ensureWebView(context: Context, videoId: String): WebView {
        val existing = webView
        if (existing != null) {
            if (loadedVideoId != videoId) {
                loadedVideoId = videoId
                fallbackStage = 0
                isReady = false
                loadStage(existing, videoId, stage = 0)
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
                    fun onPlayerReady() {
                        isReady = true
                        post { dispatchControlJs(this@apply) }
                    }

                    @JavascriptInterface
                    fun onPlayerError(code: Int) {
                        val currentId = loadedVideoId ?: return
                        if (code in EMBED_FALLBACK_ERROR_CODES && fallbackStage < 2) {
                            val nextStage = fallbackStage + 1
                            fallbackStage = nextStage
                            isReady = false
                            post { loadStage(this@apply, currentId, nextStage) }
                        }
                    }
                },
                "SoundBoxYtBridge"
            )

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val host = request?.url?.host?.lowercase().orEmpty()
                    val allowed = host.endsWith("youtube.com") ||
                        host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("ytimg.com") ||
                        host.endsWith("googlevideo.com") ||
                        host.endsWith("ggpht.com")
                    return !allowed
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (fallbackStage == 2 && view != null) {
                        isReady = true
                        view.post {
                            view.evaluateJavascript(
                                buildMobileWatchViewportJs(
                                    initialVolume = desiredVolume0To100,
                                    desiredPlaying = desiredPlaying
                                ),
                                null
                            )
                        }
                    } else if (view != null) {
                        view.post { dispatchControlJs(view) }
                    }
                }
            }
        }

        webView = created
        loadedVideoId = videoId
        fallbackStage = 0
        isReady = false
        loadStage(created, videoId, stage = 0)
        return created
    }

    private fun loadStage(wv: WebView, videoId: String, stage: Int) {
        when (stage) {
            0 -> {
                val html = buildEmbeddedYouTubeHtml(
                    videoId = videoId,
                    useNoCookie = false,
                    initialVolume = desiredVolume0To100,
                    initialPlaying = desiredPlaying
                )
                wv.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
            }
            1 -> {
                val html = buildEmbeddedYouTubeHtml(
                    videoId = videoId,
                    useNoCookie = true,
                    initialVolume = desiredVolume0To100,
                    initialPlaying = desiredPlaying
                )
                wv.loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null)
            }
            else -> {
                wv.loadUrl(
                    "https://m.youtube.com/watch?v=$videoId",
                    mapOf("Referer" to "https://www.youtube.com")
                )
            }
        }
    }

    private fun dispatchControlJs(wv: WebView) {
        val script = buildDeckYouTubeControlJs(
            play = desiredPlaying,
            volumePercent = desiredVolume0To100
        )
        wv.post { wv.evaluateJavascript(script, null) }
    }

    fun clear() {
        val wv = webView ?: return
        webView = null
        loadedVideoId = null
        fallbackStage = 0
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
        private val EMBED_FALLBACK_ERROR_CODES = setOf(2, 5, 100, 101, 150, 153)
        private const val CHROME_MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}

/**
 * Compact, hardware-accelerated embedded mini video viewport rendered directly inside Deck A
 * or Deck B across all 9 DJ Mixer skins. Supports:
 * - Local / Stream URL video rendered through the deck's ExoPlayer (`TextureView` center-cropped
 *   like `RESIZE_MODE_ZOOM` with Deck EQ/Volume/Crossfader DSP routing)
 * - YouTube IFrame WebView persisted in [DualDeckYouTubeHost] so switching between all 9 skins
 *   never pauses, reloads, or interrupts simultaneous dual-deck playback.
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
            val badgeText = if (videoState.isYouTube) "YT" else if (videoState.isRemoteStream) "LIVE" else "VID"
            val badgeColor = if (videoState.isYouTube) FilterAmber else accent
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

            // Play/Pause quick badge for local/YouTube inside viewport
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

internal fun buildEmbeddedYouTubeHtml(
    videoId: String,
    useNoCookie: Boolean,
    initialVolume: Int,
    initialPlaying: Boolean
): String {
    val safeVol = initialVolume.coerceIn(0, 100)
    val hostOrigin = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    val autoFlag = if (initialPlaying) 1 else 0
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            * { margin: 0; padding: 0; background: #000; overflow: hidden; }
            html, body, #player { width: 100%; height: 100%; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player = null;
            var __sbDesiredPlaying = ${if (initialPlaying) "true" else "false"};
            var __sbTargetVol = $safeVol;
            var __sbFocusRetryCount = 0;
            var __sbFocusWindowStart = 0;
            var __sbFallbackSent = false;

            function applyVolState(p, vol) {
              if (!p) return;
              try {
                if (vol <= 0) {
                  if (p.mute) p.mute();
                  if (p.setVolume) p.setVolume(0);
                } else {
                  if (p.unMute) p.unMute();
                  if (p.setVolume) p.setVolume(vol);
                }
              } catch(e) {}
            }

            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                videoId: '$videoId',
                host: '$hostOrigin',
                playerVars: {
                  'autoplay': $autoFlag,
                  'playsinline': 1,
                  'controls': 1,
                  'rel': 0,
                  'modestbranding': 1,
                  'enablejsapi': 1,
                  'origin': '$hostOrigin'
                },
                events: {
                  'onReady': function(event) {
                    applyVolState(event.target, __sbTargetVol);
                    if (__sbDesiredPlaying && event.target.playVideo) {
                      event.target.playVideo();
                    }
                    if (window.SoundBoxYtBridge && window.SoundBoxYtBridge.onPlayerReady) {
                      window.SoundBoxYtBridge.onPlayerReady();
                    }
                  },
                  'onStateChange': function(event) {
                    if (typeof YT !== 'undefined' && YT.PlayerState) {
                      if (event.data === YT.PlayerState.PLAYING) {
                        __sbFocusRetryCount = 0;
                      } else if (event.data === YT.PlayerState.PAUSED && __sbDesiredPlaying) {
                        var now = Date.now();
                        if (now - __sbFocusWindowStart > 3000) {
                          __sbFocusWindowStart = now;
                          __sbFocusRetryCount = 0;
                        }
                        if (__sbFocusRetryCount < 10) {
                          __sbFocusRetryCount++;
                          setTimeout(function() {
                            if (__sbDesiredPlaying && player && player.playVideo) {
                              player.playVideo();
                            }
                          }, 150);
                        }
                      }
                    }
                  },
                  'onError': function(event) {
                    if (!__sbFallbackSent && window.SoundBoxYtBridge && window.SoundBoxYtBridge.onPlayerError) {
                      __sbFallbackSent = true;
                      window.SoundBoxYtBridge.onPlayerError(event.data || 150);
                    }
                  }
                }
              });
            }

            function setDeckVolume(vol) {
              __sbTargetVol = Math.max(0, Math.min(100, vol));
              applyVolState(player, __sbTargetVol);
              var v = document.querySelector('video');
              if (v) {
                try {
                  v.volume = __sbTargetVol / 100.0;
                  v.muted = (__sbTargetVol <= 0);
                } catch(e) {}
              }
            }

            function playDeckVideo() {
              __sbDesiredPlaying = true;
              if (player && player.playVideo) {
                try { player.playVideo(); } catch(e) {}
              }
              var v = document.querySelector('video');
              if (v) {
                try { var pr = v.play(); if (pr && pr.catch) pr.catch(function(){}); } catch(e) {}
              }
            }

            function pauseDeckVideo() {
              __sbDesiredPlaying = false;
              if (player && player.pauseVideo) {
                try { player.pauseVideo(); } catch(e) {}
              }
              var v = document.querySelector('video');
              if (v) {
                try { v.pause(); } catch(e) {}
              }
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}

internal fun buildDeckYouTubeControlJs(
    play: Boolean,
    volumePercent: Int
): String {
    val safeVol = volumePercent.coerceIn(0, 100)
    val playCall = if (play) "playDeckVideo()" else "pauseDeckVideo()"
    return """
        (function() {
          if (typeof setDeckVolume === 'function') setDeckVolume($safeVol);
          if (typeof $playCall.replace('()','') === 'function') $playCall;
        })();
    """.trimIndent()
}

internal fun buildMobileWatchViewportJs(
    initialVolume: Int,
    desiredPlaying: Boolean
): String {
    val safeVol = initialVolume.coerceIn(0, 100)
    return """
        (function() {
          try {
            var styleId = '__sb_mobile_crop_style';
            if (!document.getElementById(styleId)) {
              var st = document.createElement('style');
              st.id = styleId;
              st.textContent = 'ytm-mobile-topbar-renderer, ytm-item-section-renderer, .related-chips-slot-wrapper, ytm-engagement-panel-section-list-renderer { display: none !important; } body, html { background: #000 !important; overflow: hidden !important; } .html5-video-player, #player-container-id, #movie_player, video { position: fixed !important; top: 0 !important; left: 0 !important; width: 100vw !important; height: 100vh !important; z-index: 999999 !important; background: #000 !important; object-fit: cover !important; }';
              document.head.appendChild(st);
            }
            window.__sbDesiredPlaying = ${if (desiredPlaying) "true" else "false"};
            window.__sbTargetVol = $safeVol;
            window.setDeckVolume = function(vol) {
              window.__sbTargetVol = Math.max(0, Math.min(100, vol));
              var v = document.querySelector('video');
              if (v) {
                v.volume = window.__sbTargetVol / 100.0;
                v.muted = (window.__sbTargetVol <= 0);
              }
            };
            window.playDeckVideo = function() {
              window.__sbDesiredPlaying = true;
              var v = document.querySelector('video');
              if (v) { var pr = v.play(); if (pr && pr.catch) pr.catch(function(){}); }
            };
            window.pauseDeckVideo = function() {
              window.__sbDesiredPlaying = false;
              var v = document.querySelector('video');
              if (v) { v.pause(); }
            };
            var v = document.querySelector('video');
            if (v && !v.__sbHooked) {
              v.__sbHooked = true;
              v.addEventListener('pause', function() {
                if (window.__sbDesiredPlaying) {
                  setTimeout(function() {
                    if (window.__sbDesiredPlaying) {
                      var pr = v.play();
                      if (pr && pr.catch) pr.catch(function(){});
                    }
                  }, 150);
                }
              });
            }
            window.setDeckVolume(window.__sbTargetVol);
            if (window.__sbDesiredPlaying) window.playDeckVideo();
          } catch(e) {}
        })();
    """.trimIndent()
}
