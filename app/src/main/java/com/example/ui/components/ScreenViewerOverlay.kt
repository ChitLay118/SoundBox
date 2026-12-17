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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import com.example.model.MixerSkin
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
 * Unified in-window menu overlay anchored under the center-top "Screen" button with two sections:
 * 1. DJ PLAYER LAYOUTS (15 Skins) — instant UI switch without interrupting audio.
 * 2. CUSTOM HTML SCREENS — "+ Add Screen" and saved HTML files (`Screen 1`, `Screen 2`, ...).
 *
 * Rendered inside the main Compose window rather than a native Android PopupWindow so rapid
 * Landscape <-> Portrait skin switches never collide with PopupWindow BLASTBufferQueue teardown.
 */
@Composable
fun ScreenMenuPopup(
    expanded: Boolean,
    activeSkin: MixerSkin,
    screens: List<SavedScreenItem>,
    onDismiss: () -> Unit,
    onSelectSkin: (MixerSkin) -> Unit,
    onAddScreen: () -> Unit,
    onSelectScreen: (SavedScreenItem) -> Unit,
    onDeleteScreen: (SavedScreenItem) -> Unit
) {
    BackHandler(enabled = expanded) { onDismiss() }

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ConsoleBackgroundDeep.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(top = 46.dp, start = 10.dp, end = 10.dp, bottom = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val menuShape = RoundedCornerShape(10.dp)
            Surface(
                shape = menuShape,
                color = ConsoleElevatedCard,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .widthIn(min = 292.dp, max = 352.dp)
                    .heightIn(max = 360.dp)
                    .border(1.dp, ConsoleBorder, menuShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("screen_menu_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp)
                ) {
                    // Section 1: DJ PLAYER LAYOUTS (15 Skins)
                    Text(
                        text = stringResource(R.string.screen_section_dj_layouts),
                        color = DeckACyan,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )

            MixerSkin.entries.forEach { skin ->
                val isSelected = skin == activeSkin
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) DeckACyan.copy(alpha = 0.16f)
                            else ConsoleDeckSurface.copy(alpha = 0.45f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) DeckACyan.copy(alpha = 0.78f) else ConsoleBorder.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectSkin(skin) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("skin_option_${skin.testTagSuffix}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) DeckACyan else ConsoleControlSurface)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) DeckACyan else ConsoleBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = ConsoleBackgroundDeep,
                                modifier = Modifier.size(12.dp)
                            )
                        } else {
                            Text(
                                text = "${skin.number}",
                                color = TextSecondary,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = skin.title,
                            color = if (isSelected) DeckACyan else TextPrimary,
                            fontFamily = UiFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = skin.subtitle,
                            color = TextMuted,
                            fontFamily = UiFontFamily,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                color = ConsoleBorder,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // Section 2: CUSTOM HTML SCREENS
            Text(
                text = stringResource(R.string.screen_section_html_screens),
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // Prominent "+ Add Screen" row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeckACyan.copy(alpha = 0.16f))
                    .border(1.dp, DeckACyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onAddScreen)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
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
                    fontSize = 12.5.sp
                )
            }

            if (screens.isEmpty()) {
                Text(
                    text = stringResource(R.string.screen_menu_empty),
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            } else {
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
                                fontSize = 12.5.sp,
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
                            modifier = Modifier.testTag("delete_screen_${item.screenNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.delete_screen_desc, item.label),
                                tint = DeckBCrimson.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    }
                }
            }
        }
        }
    }
}

/**
 * Pure zoom math mapping the user-facing `-500% .. +1000%` extreme zoom range
 * smoothly onto WebView scale factors (`0.05f .. 10.0f`) and a normalized slider (`0f .. 1f`)
 * with `100%` anchored cleanly at `0.4f`.
 */
object ScreenZoomMath {
    const val MIN_PERCENT = -500
    const val DEFAULT_PERCENT = 100
    const val MAX_PERCENT = 1000
    private const val DEFAULT_SLIDER_POS = 0.4f

    fun clampPercent(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)

    fun zoomPercentToScale(percent: Int): Float {
        val p = clampPercent(percent)
        return if (p <= DEFAULT_PERCENT) {
            val t = (p - MIN_PERCENT).toFloat() / (DEFAULT_PERCENT - MIN_PERCENT).toFloat()
            (0.05f + t * 0.95f).coerceIn(0.05f, 1.0f)
        } else {
            (p.toFloat() / 100f).coerceIn(1.0f, 10.0f)
        }
    }

    fun zoomPercentToInitialScale(percent: Int): Int {
        return (zoomPercentToScale(percent) * 100f).roundToInt().coerceIn(5, 1000)
    }

    fun zoomPercentToSlider(percent: Int): Float {
        val p = clampPercent(percent)
        return if (p <= DEFAULT_PERCENT) {
            val t = (p - MIN_PERCENT).toFloat() / (DEFAULT_PERCENT - MIN_PERCENT).toFloat()
            (t * DEFAULT_SLIDER_POS).coerceIn(0f, DEFAULT_SLIDER_POS)
        } else {
            val t = (p - DEFAULT_PERCENT).toFloat() / (MAX_PERCENT - DEFAULT_PERCENT).toFloat()
            (DEFAULT_SLIDER_POS + t * (1f - DEFAULT_SLIDER_POS)).coerceIn(DEFAULT_SLIDER_POS, 1f)
        }
    }

    fun sliderToZoomPercent(slider: Float): Int {
        val s = slider.coerceIn(0f, 1f)
        val raw = if (s <= DEFAULT_SLIDER_POS) {
            val t = s / DEFAULT_SLIDER_POS
            MIN_PERCENT + t * (DEFAULT_PERCENT - MIN_PERCENT)
        } else {
            val t = (s - DEFAULT_SLIDER_POS) / (1f - DEFAULT_SLIDER_POS)
            DEFAULT_PERCENT + t * (MAX_PERCENT - DEFAULT_PERCENT)
        }
        // Snap gently near 100% for effortless reset while dragging
        val rounded = raw.roundToInt()
        return if (abs(rounded - DEFAULT_PERCENT) <= 8) DEFAULT_PERCENT else clampPercent(rounded)
    }

    fun stepZoomPercent(current: Int, direction: Int): Int {
        val p = clampPercent(current)
        val step = when {
            direction > 0 && p >= 500 -> 100
            direction < 0 && p > 500 -> 100
            direction > 0 && p >= 200 -> 50
            direction < 0 && p > 200 -> 50
            else -> 25
        }
        val next = p + if (direction >= 0) step else -step
        return clampPercent(next)
    }

    fun formatZoomPercent(percent: Int): String {
        val p = clampPercent(percent)
        return if (p > 100) "+$p%" else "$p%"
    }
}

/**
 * Full-overlay WebView Screen Viewer rendered exclusively when an HTML screen is opened.
 * Dual-deck DJ mixer audio and tickers are suspended while this screen is active so the
 * WebView gets uninterrupted audio focus. Provides extreme zoom (`-500%` to `+1000%`),
 * smooth slider, `Reset 100%`, and `Zoom Lock` controls ONLY inside this viewer.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ScreenWebViewOverlay(
    screen: SavedScreenItem,
    htmlContent: String,
    allowedRootCanonicalPath: String,
    isZoomLocked: Boolean,
    savedZoomPercent: Int,
    onToggleZoomLock: () -> Unit,
    onZoomPercentChanged: (Int) -> Unit,
    onBackToMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToMixer)

    var reloadNonce by remember(screen.id) { mutableIntStateOf(0) }
    var lastLoadedKey by remember { mutableStateOf("") }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var zoomPercent by remember(screen.id) {
        mutableIntStateOf(ScreenZoomMath.clampPercent(savedZoomPercent))
    }

    val latestIsZoomLocked by rememberUpdatedState(isZoomLocked)
    val latestZoomPercent by rememberUpdatedState(zoomPercent)
    val latestOnZoomPercentChanged by rememberUpdatedState(onZoomPercentChanged)

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        pendingFileCallback = null
    }

    fun applyZoomToWebView(wv: WebView, percent: Int, locked: Boolean) {
        val clamped = ScreenZoomMath.clampPercent(percent)
        val scale = ScreenZoomMath.zoomPercentToScale(clamped)
        wv.setInitialScale(ScreenZoomMath.zoomPercentToInitialScale(clamped))
        wv.settings.setSupportZoom(!locked)
        wv.evaluateJavascript(buildApplyZoomJs(scale = scale, reset = clamped == ScreenZoomMath.DEFAULT_PERCENT, locked = locked), null)
    }

    fun commitZoomPercent(nextPercent: Int) {
        if (latestIsZoomLocked) return
        val clamped = ScreenZoomMath.clampPercent(nextPercent)
        zoomPercent = clamped
        latestOnZoomPercentChanged(clamped)
        webViewRef?.let { wv -> applyZoomToWebView(wv, clamped, false) }
    }

    LaunchedEffect(isZoomLocked, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.settings.setSupportZoom(!isZoomLocked)
        wv.evaluateJavascript(
            if (isZoomLocked) JS_LOCK_TOUCH_ZOOM else JS_UNLOCK_TOUCH_ZOOM,
            null
        )
        if (!isZoomLocked) {
            wv.evaluateJavascript(JS_ALLOW_VIEWPORT_ZOOM, null)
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleBackground)
            .testTag("screen_webview_overlay")
    ) {
        // Overlay control bar: Back | Title | [-] Slider [100%] [+] | Lock | Reload
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(ConsoleDeckSurface)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeckACyan.copy(alpha = 0.16f))
                    .border(1.dp, DeckACyan.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackToMixer)
                    .padding(horizontal = 10.dp)
                    .testTag("back_to_mixer_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = screen.label,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = screen.originalFileName,
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Extreme Zoom Control Strip (-500% to +1000%) — HTML Screen Viewer ONLY
            val zoomControlsEnabled = !isZoomLocked
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ConsoleControlSurface)
                    .border(
                        width = 1.dp,
                        color = if (isZoomLocked) FilterAmber.copy(alpha = 0.65f) else ConsoleBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val outEnabled = zoomControlsEnabled && zoomPercent > ScreenZoomMath.MIN_PERCENT
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .alpha(if (outEnabled) 1f else 0.35f)
                        .clickable(enabled = outEnabled) {
                            commitZoomPercent(ScreenZoomMath.stepZoomPercent(zoomPercent, -1))
                        }
                        .testTag("screen_zoom_out_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomOut,
                        contentDescription = stringResource(R.string.zoom_out_desc),
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                androidx.compose.material3.Slider(
                    value = ScreenZoomMath.zoomPercentToSlider(zoomPercent),
                    onValueChange = { sliderVal ->
                        commitZoomPercent(ScreenZoomMath.sliderToZoomPercent(sliderVal))
                    },
                    enabled = zoomControlsEnabled,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = if (isZoomLocked) FilterAmber else DeckACyan,
                        activeTrackColor = if (isZoomLocked) FilterAmber.copy(alpha = 0.6f) else DeckACyan,
                        inactiveTrackColor = ConsoleBackgroundDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("screen_zoom_slider")
                )

                val inEnabled = zoomControlsEnabled && zoomPercent < ScreenZoomMath.MAX_PERCENT
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .alpha(if (inEnabled) 1f else 0.35f)
                        .clickable(enabled = inEnabled) {
                            commitZoomPercent(ScreenZoomMath.stepZoomPercent(zoomPercent, 1))
                        }
                        .testTag("screen_zoom_in_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = stringResource(R.string.zoom_in_desc),
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(ConsoleBorder)
                )

                // Readout + Reset 100% chip
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (zoomPercent == ScreenZoomMath.DEFAULT_PERCENT) ConsoleBackgroundDeep
                            else DeckACyan.copy(alpha = 0.16f)
                        )
                        .clickable(enabled = zoomControlsEnabled) {
                            commitZoomPercent(ScreenZoomMath.DEFAULT_PERCENT)
                        }
                        .padding(horizontal = 7.dp)
                        .testTag("screen_zoom_reset_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ScreenZoomMath.formatZoomPercent(zoomPercent),
                        color = if (isZoomLocked) FilterAmber else TextPrimary,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1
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
                    .padding(horizontal = 8.dp)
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
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(
                        if (isZoomLocked) R.string.zoom_locked_label else R.string.zoom_lock_label
                    ),
                    color = if (isZoomLocked) FilterAmber else TextSecondary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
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
                    .clickable { reloadNonce++ }
                    .testTag("reload_screen_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.reload_screen_desc),
                    tint = TextPrimary,
                    modifier = Modifier.size(16.dp)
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
                        setInitialScale(ScreenZoomMath.zoomPercentToInitialScale(latestZoomPercent))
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
                            setSupportZoom(!latestIsZoomLocked)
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
                                applyZoomToWebView(wv, latestZoomPercent, latestIsZoomLocked)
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
                        webView.setInitialScale(ScreenZoomMath.zoomPercentToInitialScale(latestZoomPercent))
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

private fun buildApplyZoomJs(scale: Float, reset: Boolean, locked: Boolean): String {
    val scaleFormatted = String.format(java.util.Locale.US, "%.4f", scale)
    val overflowLine = if (reset) {
        """
        if (html.dataset.sbOrigOverflow !== undefined) { html.style.overflow = html.dataset.sbOrigOverflow; }
        if (body.dataset.sbOrigOverflow !== undefined) { body.style.overflow = body.dataset.sbOrigOverflow; }
        body.style.zoom = '1';
        """
    } else {
        """
        if (html.dataset.sbOrigOverflow === undefined) { html.dataset.sbOrigOverflow = html.style.overflow || ''; }
        if (body.dataset.sbOrigOverflow === undefined) { body.dataset.sbOrigOverflow = body.style.overflow || ''; }
        html.style.overflow = 'auto';
        body.style.overflow = 'auto';
        body.style.zoom = '$scaleFormatted';
        """
    }
    val touchLine = if (locked) {
        """
        if (html.dataset.sbOrigTouchAction === undefined) { html.dataset.sbOrigTouchAction = html.style.touchAction || ''; }
        html.style.touchAction = 'pan-x pan-y';
        """
    } else {
        """
        if (html.dataset.sbOrigTouchAction !== undefined) { html.style.touchAction = html.dataset.sbOrigTouchAction; }
        """
    }
    return """
    (function() {
      var html = document.documentElement;
      var body = document.body;
      if (!html || !body) return;
      $overflowLine
      $touchLine
    })();
    """.trimIndent()
}

private const val JS_ALLOW_VIEWPORT_ZOOM = """
(function() {
  var meta = document.querySelector('meta[name="viewport"]');
  if (meta) {
    var content = meta.getAttribute('content') || '';
    var updated = content
      .replace(/user-scalable\s*=\s*[^,]+/ig, 'user-scalable=yes')
      .replace(/minimum-scale\s*=\s*[^,]+/ig, 'minimum-scale=0.05')
      .replace(/maximum-scale\s*=\s*[^,]+/ig, 'maximum-scale=10.0');
    if (!/user-scalable/i.test(updated)) updated += ', user-scalable=yes';
    if (!/minimum-scale/i.test(updated)) updated += ', minimum-scale=0.05';
    if (!/maximum-scale/i.test(updated)) updated += ', maximum-scale=10.0';
    meta.setAttribute('content', updated);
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
