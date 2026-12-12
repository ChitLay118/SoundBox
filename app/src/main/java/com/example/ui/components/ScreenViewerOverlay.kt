package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.SavedScreenItem
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
import com.example.ui.theme.ConsoleDeckSurface
import com.example.ui.theme.ConsoleElevatedCard
import com.example.ui.theme.DeckACyan
import com.example.ui.theme.DeckBCrimson
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FilterAmber
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SANDBOX_BASE_URL = "https://soundbox.local/"

/**
 * Clean popup menu anchored to the center-top "Screen" button. Displays "+ Add Screen" at the
 * top followed by sequentially labeled imported HTML screens (`Screen 1`, `Screen 2`, ...).
 */
@Composable
fun ScreenMenuPopup(
    expanded: Boolean,
    screens: List<SavedScreenItem>,
    onDismiss: () -> Unit,
    onAddScreen: () -> Unit,
    onSelectScreen: (SavedScreenItem) -> Unit,
    onDeleteScreen: (SavedScreenItem) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = ConsoleElevatedCard,
        modifier = Modifier
            .widthIn(min = 232.dp, max = 286.dp)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
    ) {
        // Prominent "+ Add Screen" row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(DeckACyan.copy(alpha = 0.16f))
                .border(1.dp, DeckACyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                .clickable(onClick = onAddScreen)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("add_screen_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_screen_desc),
                tint = DeckACyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.add_screen_label),
                color = DeckACyan,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        HorizontalDivider(
            color = ConsoleBorder,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        if (screens.isEmpty()) {
            Text(
                text = stringResource(R.string.screen_menu_empty),
                color = TextMuted,
                fontFamily = UiFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                screens.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectScreen(item) }
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("saved_screen_item_${item.screenNumber}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WebAsset,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                color = TextPrimary,
                                fontFamily = UiFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.originalFileName,
                                color = TextMuted,
                                fontFamily = UiFontFamily,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteScreen(item) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_screen_${item.screenNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.delete_screen_desc, item.label),
                                tint = DeckBCrimson.copy(alpha = 0.85f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-overlay WebView Screen Viewer rendered above the live DJ mixer without interrupting
 * dual-deck audio playback. Supports Zoom In, Zoom Out, 100% Reset, and Zoom Lock (which
 * prevents accidental pinch/double-tap zooming while preserving the current zoom scale).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ScreenWebViewOverlay(
    screen: SavedScreenItem,
    htmlContent: String,
    allowedRootCanonicalPath: String,
    isZoomLocked: Boolean,
    savedZoomRatio: Float,
    onToggleZoomLock: () -> Unit,
    onZoomRatioChanged: (Float) -> Unit,
    onBackToMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToMixer)

    var reloadNonce by remember(screen.id) { mutableIntStateOf(0) }
    var lastLoadedKey by remember { mutableStateOf("") }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var baseScale by remember(screen.id) { mutableStateOf<Float?>(null) }
    var currentScale by remember(screen.id) { mutableStateOf<Float?>(null) }
    var lockedTargetScale by remember(screen.id) { mutableStateOf<Float?>(null) }
    var zoomPercent by remember(screen.id) {
        mutableIntStateOf((savedZoomRatio.coerceIn(0.5f, 3.0f) * 100f).roundToInt())
    }
    var canZoomIn by remember(screen.id) { mutableStateOf(true) }
    var canZoomOut by remember(screen.id) { mutableStateOf(savedZoomRatio > 1.02f) }
    var hasAppliedSavedZoom by remember(screen.id) { mutableStateOf(false) }
    var isRestoringLockedScale by remember(screen.id) { mutableStateOf(false) }

    val latestIsZoomLocked by rememberUpdatedState(isZoomLocked)
    val latestSavedZoomRatio by rememberUpdatedState(savedZoomRatio)
    val latestOnZoomRatioChanged by rememberUpdatedState(onZoomRatioChanged)

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        pendingFileCallback = null
    }

    LaunchedEffect(isZoomLocked, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isZoomLocked) {
            @Suppress("DEPRECATION")
            val activeScale = currentScale ?: wv.scale.takeIf { it > 0f }
            if (activeScale != null) {
                lockedTargetScale = activeScale
            }
            wv.evaluateJavascript(JS_LOCK_TOUCH_ZOOM, null)
        } else {
            lockedTargetScale = null
            wv.evaluateJavascript(JS_UNLOCK_TOUCH_ZOOM, null)
            wv.evaluateJavascript(JS_ALLOW_VIEWPORT_ZOOM, null)
            wv.post {
                val base = baseScale ?: 1f
                @Suppress("DEPRECATION")
                val ratio = (wv.scale / base).coerceIn(0.5f, 3.0f)
                canZoomIn = wv.canZoomIn() || ratio < 2.95f
                canZoomOut = wv.canZoomOut() || ratio > 0.55f
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webViewRef?.apply {
                stopLoading()
                webChromeClient = null
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    fun syncZoomMetrics(wv: WebView) {
        wv.post {
            @Suppress("DEPRECATION")
            val measured = wv.scale.takeIf { it > 0f } ?: return@post
            val base = baseScale ?: measured.also { baseScale = it }
            val ratio = (measured / base).coerceIn(0.5f, 3.0f)
            currentScale = measured
            zoomPercent = (ratio * 100f).roundToInt()
            latestOnZoomRatioChanged(ratio)
            canZoomIn = wv.canZoomIn() || ratio < 2.95f
            canZoomOut = wv.canZoomOut() || ratio > 0.55f
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleBackground)
            .testTag("screen_webview_overlay")
    ) {
        // Overlay control bar: Back to Mixer | Screen title | Zoom (- / % / + / Lock) | Reload
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(ConsoleDeckSurface)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeckACyan.copy(alpha = 0.16f))
                    .border(1.dp, DeckACyan.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackToMixer)
                    .padding(horizontal = 11.dp)
                    .testTag("back_to_mixer_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_mixer),
                    tint = DeckACyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.back_to_mixer),
                    color = DeckACyan,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = screen.label,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = " · ${screen.originalFileName}",
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Zoom Out / Zoom % Reset / Zoom In control pill
            val zoomControlsEnabled = !isZoomLocked
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleControlSurface)
                    .border(
                        width = 1.dp,
                        color = if (isZoomLocked) FilterAmber.copy(alpha = 0.65f) else ConsoleBorder,
                        shape = RoundedCornerShape(8.dp)
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val outEnabled = zoomControlsEnabled && canZoomOut
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .alpha(if (outEnabled) 1f else 0.35f)
                        .clickable(enabled = outEnabled) {
                            val wv = webViewRef ?: return@clickable
                            if (!wv.zoomOut()) {
                                val base = baseScale ?: 1f
                                @Suppress("DEPRECATION")
                                if (wv.scale / base > 0.55f) {
                                    wv.zoomBy(0.84f)
                                }
                            }
                            syncZoomMetrics(wv)
                        }
                        .testTag("screen_zoom_out_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomOut,
                        contentDescription = stringResource(R.string.zoom_out_desc),
                        tint = TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Spacer(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(ConsoleBorder)
                )

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable(enabled = zoomControlsEnabled) {
                            val wv = webViewRef ?: return@clickable
                            val base = baseScale ?: return@clickable
                            @Suppress("DEPRECATION")
                            val curr = wv.scale.takeIf { it > 0f } ?: return@clickable
                            val factor = (base / curr).coerceIn(0.25f, 4f)
                            if (abs(factor - 1f) > 0.01f) {
                                wv.zoomBy(factor)
                            }
                            wv.postDelayed({ syncZoomMetrics(wv) }, 40L)
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("screen_zoom_reset_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$zoomPercent%",
                        color = if (isZoomLocked) FilterAmber else TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }

                Spacer(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(ConsoleBorder)
                )

                val inEnabled = zoomControlsEnabled && canZoomIn
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .alpha(if (inEnabled) 1f else 0.35f)
                        .clickable(enabled = inEnabled) {
                            val wv = webViewRef ?: return@clickable
                            if (!wv.zoomIn()) {
                                wv.zoomBy(1.18f)
                            }
                            syncZoomMetrics(wv)
                        }
                        .testTag("screen_zoom_in_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = stringResource(R.string.zoom_in_desc),
                        tint = TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Zoom Lock Toggle Chip
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isZoomLocked) FilterAmber.copy(alpha = 0.22f)
                        else ConsoleControlSurface
                    )
                    .border(
                        width = 1.dp,
                        color = if (isZoomLocked) FilterAmber else ConsoleBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onToggleZoomLock)
                    .padding(horizontal = 9.dp)
                    .testTag("screen_zoom_lock_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isZoomLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = stringResource(
                        if (isZoomLocked) R.string.zoom_unlock_desc else R.string.zoom_lock_desc
                    ),
                    tint = if (isZoomLocked) FilterAmber else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(
                        if (isZoomLocked) R.string.zoom_locked_label else R.string.zoom_lock_label
                    ),
                    color = if (isZoomLocked) FilterAmber else TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }

            // Reload Screen Button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleControlSurface)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        baseScale = null
                        hasAppliedSavedZoom = false
                        reloadNonce++
                    }
                    .testTag("reload_screen_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.reload_screen_desc),
                    tint = TextPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        HorizontalDivider(color = ConsoleBorder)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ConsoleBackgroundDeep)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.parseColor("#0D1017"))
                        @Suppress("DEPRECATION")
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            allowFileAccess = true
                            allowContentAccess = true
                            allowFileAccessFromFileURLs = false
                            allowUniversalAccessFromFileURLs = false
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return true
                                return !isAllowedWebViewUri(uri, allowedRootCanonicalPath)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val wv = view ?: return
                                wv.evaluateJavascript(JS_ALLOW_VIEWPORT_ZOOM, null)
                                if (latestIsZoomLocked) {
                                    wv.evaluateJavascript(JS_LOCK_TOUCH_ZOOM, null)
                                } else {
                                    wv.evaluateJavascript(JS_UNLOCK_TOUCH_ZOOM, null)
                                }
                                wv.post {
                                    @Suppress("DEPRECATION")
                                    val initial = wv.scale.takeIf { it > 0f } ?: 1f
                                    if (baseScale == null) {
                                        baseScale = initial
                                    }
                                    val base = baseScale ?: initial
                                    val targetRatio = latestSavedZoomRatio.coerceIn(0.5f, 3.0f)
                                    if (!hasAppliedSavedZoom && abs(targetRatio - 1f) > 0.02f) {
                                        hasAppliedSavedZoom = true
                                        @Suppress("DEPRECATION")
                                        val desiredScale = base * targetRatio
                                        val factor = (desiredScale / initial).coerceIn(0.25f, 4f)
                                        wv.zoomBy(factor)
                                        currentScale = desiredScale
                                        if (latestIsZoomLocked) {
                                            lockedTargetScale = desiredScale
                                        }
                                        zoomPercent = (targetRatio * 100f).roundToInt()
                                    } else {
                                        currentScale = initial
                                        if (latestIsZoomLocked) {
                                            lockedTargetScale = initial
                                        }
                                        zoomPercent = ((initial / base).coerceIn(0.5f, 3.0f) * 100f).roundToInt()
                                    }
                                    canZoomIn = wv.canZoomIn()
                                    canZoomOut = wv.canZoomOut()
                                }
                            }

                            override fun onScaleChanged(view: WebView?, oldScale: Float, newScale: Float) {
                                super.onScaleChanged(view, oldScale, newScale)
                                if (newScale <= 0f) return
                                val base = baseScale ?: oldScale.takeIf { it > 0f } ?: newScale
                                if (baseScale == null && base > 0f) {
                                    baseScale = base
                                }

                                if (latestIsZoomLocked) {
                                    val target = lockedTargetScale ?: (base * latestSavedZoomRatio.coerceIn(0.5f, 3.0f))
                                    if (!isRestoringLockedScale && abs(newScale - target) > 0.015f) {
                                        isRestoringLockedScale = true
                                        val correction = (target / newScale).coerceIn(0.25f, 4f)
                                        view?.post {
                                            view.zoomBy(correction)
                                            isRestoringLockedScale = false
                                        }
                                    }
                                    return
                                }

                                currentScale = newScale
                                val ratio = (newScale / base).coerceIn(0.5f, 3.0f)
                                zoomPercent = (ratio * 100f).roundToInt()
                                latestOnZoomRatioChanged(ratio)
                                view?.let {
                                    canZoomIn = it.canZoomIn() || ratio < 2.95f
                                    canZoomOut = it.canZoomOut() || ratio > 0.55f
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = filePathCallback
                                val acceptTypes = fileChooserParams?.acceptTypes
                                    ?.filter { it.isNotBlank() }
                                    ?.toTypedArray()
                                    ?.takeIf { it.isNotEmpty() }
                                    ?: arrayOf("*/*")
                                return runCatching {
                                    fileChooserLauncher.launch(acceptTypes)
                                    true
                                }.getOrElse {
                                    pendingFileCallback?.onReceiveValue(null)
                                    pendingFileCallback = null
                                    false
                                }
                            }
                        }
                        webViewRef = this
                    }
                },
                update = { webView ->
                    val loadKey = "${screen.id}#$reloadNonce"
                    if (lastLoadedKey != loadKey) {
                        lastLoadedKey = loadKey
                        baseScale = null
                        currentScale = null
                        lockedTargetScale = null
                        hasAppliedSavedZoom = false
                        webView.loadDataWithBaseURL(
                            SANDBOX_BASE_URL,
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }
            )
        }
    }
}

private const val JS_ALLOW_VIEWPORT_ZOOM = """
(function() {
  var meta = document.querySelector('meta[name="viewport"]');
  if (meta) {
    var content = meta.getAttribute('content') || '';
    if (/user-scalable\s*=\s*(no|0)|maximum-scale\s*=\s*1(\.0+)?\b/i.test(content)) {
      var updated = content
        .replace(/user-scalable\s*=\s*[^,]+/ig, 'user-scalable=yes')
        .replace(/maximum-scale\s*=\s*[^,]+/ig, 'maximum-scale=5.0');
      if (!/user-scalable/i.test(updated)) updated += ', user-scalable=yes';
      meta.setAttribute('content', updated);
    }
  }
})();
"""

private const val JS_LOCK_TOUCH_ZOOM = """
(function() {
  var el = document.documentElement;
  if (el) {
    if (el.dataset.sbOrigTouchAction === undefined) {
      el.dataset.sbOrigTouchAction = el.style.touchAction || '';
    }
    el.style.touchAction = 'pan-x pan-y';
  }
})();
"""

private const val JS_UNLOCK_TOUCH_ZOOM = """
(function() {
  var el = document.documentElement;
  if (el && el.dataset.sbOrigTouchAction !== undefined) {
    el.style.touchAction = el.dataset.sbOrigTouchAction;
  }
})();
"""

private fun isAllowedWebViewUri(uri: Uri, allowedRootCanonicalPath: String): Boolean {
    return when (uri.scheme?.lowercase()) {
        "https", "about", "blob", "data" -> true
        "file" -> {
            val path = uri.path ?: return false
            val canonical = runCatching { File(path).canonicalPath }.getOrNull() ?: return false
            canonical.startsWith(allowedRootCanonicalPath + File.separator)
        }
        else -> false
    }
}
