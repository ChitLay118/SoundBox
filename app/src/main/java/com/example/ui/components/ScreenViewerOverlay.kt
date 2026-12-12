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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiFontFamily
import java.io.File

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
 * dual-deck audio playback. Supports system Back navigation and an explicit "Back to Mixer" button.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ScreenWebViewOverlay(
    screen: SavedScreenItem,
    htmlContent: String,
    allowedRootCanonicalPath: String,
    onBackToMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToMixer)

    var reloadNonce by remember(screen.id) { mutableIntStateOf(0) }
    var lastLoadedKey by remember { mutableStateOf("") }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        pendingFileCallback = null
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
        // Slim overlay control bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(ConsoleDeckSurface)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeckACyan.copy(alpha = 0.16f))
                    .border(1.dp, DeckACyan.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackToMixer)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("back_to_mixer_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = screen.label,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1
                )
                Text(
                    text = "  ·  ${screen.originalFileName}",
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
