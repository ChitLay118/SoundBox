package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.DeckId
import com.example.model.LocalAudioTrack
import com.example.model.MusicSourceTab
import com.example.model.PermissionState
import com.example.model.RemoteCatalogTrack
import com.example.model.TrackDownloadStatus
import com.example.model.formatFileSize
import com.example.model.formatTimeMs
import com.example.ui.theme.ConsoleBackgroundDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleControlSurface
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
import com.example.ui.theme.VuGreen
import kotlin.math.roundToInt

/**
 * Dual-source Music Library Picker modal allowing both Deck A and Deck B to load tracks
 * from either local Phone Storage (`MediaStore` + SAF Browse File) or the Remote Online Catalog
 * (`music.json`) with instant streaming and no-duplicate offline downloads.
 */
@Composable
fun LocalTrackPickerDialog(
    targetDeck: DeckId,
    selectedTab: MusicSourceTab,
    localTracks: List<LocalAudioTrack>,
    isScanningLocal: Boolean,
    hasAudioPermission: Boolean,
    remoteTracks: List<RemoteCatalogTrack>,
    isLoadingCatalog: Boolean,
    catalogError: String?,
    downloadStates: Map<Long, TrackDownloadStatus>,
    loadedUriA: String?,
    loadedUriB: String?,
    loadedRemoteIdA: Long?,
    loadedRemoteIdB: Long?,
    onSelectTab: (MusicSourceTab) -> Unit,
    onSelectLocalForDeck: (DeckId, LocalAudioTrack) -> Unit,
    onSelectCatalogForDeck: (DeckId, RemoteCatalogTrack) -> Unit,
    onDownloadCatalogTrack: (RemoteCatalogTrack) -> Unit,
    onBrowseAudioFile: () -> Unit,
    onRefreshActiveTab: () -> Unit,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredLocal = remember(localTracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) localTracks
        else localTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }
    val filteredRemote = remember(remoteTracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) remoteTracks
        else remoteTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }
    val targetAccent = if (targetDeck == DeckId.A) DeckACyan else DeckBCrimson

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 760.dp)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(14.dp))
                .background(ConsoleElevatedCard)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("local_track_picker_dialog"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryMusic,
                        contentDescription = null,
                        tint = targetAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.track_picker_title, targetDeck.name),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = onBrowseAudioFile,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, targetAccent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = targetAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("browse_audio_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.browse_audio_file),
                            fontFamily = UiFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                    if (selectedTab == MusicSourceTab.ONLINE_CATALOG || hasAudioPermission) {
                        IconButton(
                            onClick = onRefreshActiveTab,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("rescan_library_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.rescan_library_desc),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("close_track_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close_dialog_desc),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Dual source segmented tabs + Search bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(ConsoleBackgroundDeep)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(9.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SourceTabChip(
                        icon = Icons.Filled.PhoneAndroid,
                        label = "${stringResource(R.string.tab_phone_music)} (${localTracks.size})",
                        selected = selectedTab == MusicSourceTab.PHONE_MUSIC,
                        accent = targetAccent,
                        tag = "tab_phone_music",
                        onClick = { onSelectTab(MusicSourceTab.PHONE_MUSIC) }
                    )
                    val catalogCountLabel = if (remoteTracks.isNotEmpty()) {
                        "${remoteTracks.size}"
                    } else {
                        stringResource(R.string.tab_online_catalog_placeholder)
                    }
                    SourceTabChip(
                        icon = Icons.Filled.CloudQueue,
                        label = "${stringResource(R.string.tab_online_catalog)} ($catalogCountLabel)",
                        selected = selectedTab == MusicSourceTab.ONLINE_CATALOG,
                        accent = targetAccent,
                        tag = "tab_online_catalog",
                        onClick = { onSelectTab(MusicSourceTab.ONLINE_CATALOG) }
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_songs_hint),
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = targetAccent,
                        unfocusedBorderColor = ConsoleBorder,
                        focusedContainerColor = ConsoleBackgroundDeep,
                        unfocusedContainerColor = ConsoleBackgroundDeep,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = targetAccent
                    ),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("track_search_input")
                )
            }

            // Song list container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleBackgroundDeep)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
            ) {
                if (selectedTab == MusicSourceTab.PHONE_MUSIC) {
                    LocalSongsListContent(
                        tracks = localTracks,
                        filtered = filteredLocal,
                        isScanning = isScanningLocal,
                        hasAudioPermission = hasAudioPermission,
                        targetDeck = targetDeck,
                        targetAccent = targetAccent,
                        loadedUriA = loadedUriA,
                        loadedUriB = loadedUriB,
                        onSelectForDeck = onSelectLocalForDeck,
                        onRequestPermission = onRequestPermission
                    )
                } else {
                    OnlineCatalogListContent(
                        tracks = remoteTracks,
                        filtered = filteredRemote,
                        isLoading = isLoadingCatalog,
                        errorMessage = catalogError,
                        downloadStates = downloadStates,
                        targetDeck = targetDeck,
                        targetAccent = targetAccent,
                        loadedRemoteIdA = loadedRemoteIdA,
                        loadedRemoteIdB = loadedRemoteIdB,
                        onSelectForDeck = onSelectCatalogForDeck,
                        onDownloadTrack = onDownloadCatalogTrack,
                        onRetry = onRefreshActiveTab
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accent else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontFamily = DisplayFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun LocalSongsListContent(
    tracks: List<LocalAudioTrack>,
    filtered: List<LocalAudioTrack>,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    targetDeck: DeckId,
    targetAccent: Color,
    loadedUriA: String?,
    loadedUriB: String?,
    onSelectForDeck: (DeckId, LocalAudioTrack) -> Unit,
    onRequestPermission: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        when {
            isScanning -> {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = targetAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.scanning_songs),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.5.sp
                    )
                }
            }

            tracks.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.empty_library_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = stringResource(R.string.empty_library_body),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!hasAudioPermission) {
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = targetAccent,
                                contentColor = ConsoleBackgroundDeep
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("picker_grant_permission_button")
                        ) {
                            Text(
                                text = stringResource(R.string.grant_audio_permission),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            filtered.isEmpty() -> {
                Text(
                    text = stringResource(R.string.no_matching_songs),
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 12.5.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(filtered, key = { _, item -> item.uriString }) { index, track ->
                        val onA = track.uriString == loadedUriA
                        val onB = track.uriString == loadedUriB
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectForDeck(targetDeck, track) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("local_track_row_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = if (onA && targetDeck == DeckId.A) DeckACyan
                                    else if (onB && targetDeck == DeckId.B) DeckBCrimson
                                    else TextPrimary,
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist}  ·  ${formatTimeMs(track.durationMs)}",
                                    color = TextMuted,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            DeckLoadChip(
                                label = stringResource(R.string.deck_a_short),
                                active = onA,
                                accent = DeckACyan,
                                onClick = { onSelectForDeck(DeckId.A, track) }
                            )
                            DeckLoadChip(
                                label = stringResource(R.string.deck_b_short),
                                active = onB,
                                accent = DeckBCrimson,
                                onClick = { onSelectForDeck(DeckId.B, track) }
                            )
                        }
                        HorizontalDivider(color = ConsoleBorder.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineCatalogListContent(
    tracks: List<RemoteCatalogTrack>,
    filtered: List<RemoteCatalogTrack>,
    isLoading: Boolean,
    errorMessage: String?,
    downloadStates: Map<Long, TrackDownloadStatus>,
    targetDeck: DeckId,
    targetAccent: Color,
    loadedRemoteIdA: Long?,
    loadedRemoteIdB: Long?,
    onSelectForDeck: (DeckId, RemoteCatalogTrack) -> Unit,
    onDownloadTrack: (RemoteCatalogTrack) -> Unit,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        when {
            isLoading && tracks.isEmpty() -> {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = targetAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.loading_online_catalog),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.5.sp
                    )
                }
            }

            tracks.isEmpty() && errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.catalog_error_title),
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = errorMessage,
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = targetAccent,
                            contentColor = ConsoleBackgroundDeep
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("retry_catalog_button")
                    ) {
                        Text(
                            text = stringResource(R.string.retry_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            filtered.isEmpty() -> {
                Text(
                    text = stringResource(R.string.no_matching_songs),
                    color = TextMuted,
                    fontFamily = UiFontFamily,
                    fontSize = 12.5.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(filtered, key = { _, item -> item.id }) { index, track ->
                        val onA = loadedRemoteIdA == track.id
                        val onB = loadedRemoteIdB == track.id
                        val status = downloadStates[track.id] ?: TrackDownloadStatus.NotDownloaded
                        val sizeStr = formatFileSize(track.fileSize)
                        val metaLine = buildString {
                            append(track.artist)
                            if (track.album.isNotBlank()) {
                                append(" · ")
                                append(track.album)
                            }
                            if (track.fileFormat.isNotBlank()) {
                                append(" · ")
                                append(track.fileFormat.uppercase())
                            }
                            if (sizeStr.isNotBlank()) {
                                append(" · ")
                                append(sizeStr)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectForDeck(targetDeck, track) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("online_track_row_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = if (onA && targetDeck == DeckId.A) DeckACyan
                                    else if (onB && targetDeck == DeckId.B) DeckBCrimson
                                    else TextPrimary,
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaLine,
                                    color = TextMuted,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            CatalogDownloadControl(
                                track = track,
                                status = status,
                                accent = targetAccent,
                                onDownload = { onDownloadTrack(track) }
                            )

                            DeckLoadChip(
                                label = stringResource(R.string.deck_a_short),
                                active = onA,
                                accent = DeckACyan,
                                onClick = { onSelectForDeck(DeckId.A, track) }
                            )
                            DeckLoadChip(
                                label = stringResource(R.string.deck_b_short),
                                active = onB,
                                accent = DeckBCrimson,
                                onClick = { onSelectForDeck(DeckId.B, track) }
                            )
                        }
                        HorizontalDivider(color = ConsoleBorder.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogDownloadControl(
    track: RemoteCatalogTrack,
    status: TrackDownloadStatus,
    accent: Color,
    onDownload: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    when (status) {
        is TrackDownloadStatus.Downloaded -> {
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(shape)
                    .background(VuGreen.copy(alpha = 0.16f))
                    .border(1.dp, VuGreen.copy(alpha = 0.72f), shape)
                    .padding(horizontal = 8.dp)
                    .testTag("downloaded_badge_${track.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = VuGreen,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.downloaded_check_label),
                    color = VuGreen,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        is TrackDownloadStatus.Downloading -> {
            val pct = (status.progress.coerceIn(0f, 1f) * 100f).roundToInt()
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(shape)
                    .background(ConsoleControlSurface)
                    .border(1.dp, accent.copy(alpha = 0.65f), shape)
                    .padding(horizontal = 8.dp)
                    .testTag("downloading_progress_${track.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (status.totalBytes > 0L) {
                    CircularProgressIndicator(
                        progress = { status.progress.coerceIn(0.05f, 1f) },
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$pct%",
                        color = accent,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                } else {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "…",
                        color = accent,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        is TrackDownloadStatus.NotDownloaded,
        is TrackDownloadStatus.Failed -> {
            val isRetry = status is TrackDownloadStatus.Failed
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(shape)
                    .background(if (isRetry) FilterAmber.copy(alpha = 0.16f) else ConsoleControlSurface)
                    .border(
                        width = 1.dp,
                        color = if (isRetry) FilterAmber.copy(alpha = 0.78f) else accent.copy(alpha = 0.55f),
                        shape = shape
                    )
                    .clickable(onClick = onDownload)
                    .padding(horizontal = 8.dp)
                    .testTag("download_track_${track.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = stringResource(R.string.download_track_desc, track.title),
                    tint = if (isRetry) FilterAmber else accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(if (isRetry) R.string.retry_label else R.string.download_label),
                    color = if (isRetry) FilterAmber else TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DeckLoadChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (active) accent else ConsoleControlSurface)
            .border(1.dp, if (active) accent else accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (active) ConsoleBackgroundDeep else accent,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp
        )
    }
}

@Composable
fun PermissionsRationaleDialog(
    permissions: PermissionState,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ConsoleElevatedCard)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
                .padding(16.dp)
                .testTag("permissions_rationale_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.permissions_title),
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = stringResource(R.string.permissions_body),
                color = TextSecondary,
                fontFamily = UiFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            PermissionStatusRow(
                icon = Icons.Filled.LibraryMusic,
                title = stringResource(R.string.permission_audio_title),
                description = stringResource(R.string.permission_audio_desc),
                granted = permissions.hasAudioPermission
            )
            PermissionStatusRow(
                icon = Icons.Filled.GraphicEq,
                title = stringResource(R.string.permission_visualizer_title),
                description = stringResource(R.string.permission_visualizer_desc),
                granted = permissions.hasRecordPermission
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.not_now_label), color = TextSecondary, fontSize = 12.sp)
                }
                TextButton(onClick = onOpenAppSettings) {
                    Text(stringResource(R.string.open_settings_label), color = DeckACyan, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeckACyan,
                        contentColor = ConsoleBackgroundDeep
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("dialog_allow_permissions_button")
                ) {
                    Text(
                        text = stringResource(R.string.allow_permissions_label),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleBackgroundDeep)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) VuGreen else DeckACyan,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontFamily = UiFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Text(
                text = description,
                color = TextMuted,
                fontFamily = UiFontFamily,
                fontSize = 10.5.sp,
                lineHeight = 13.5.sp
            )
        }
        Text(
            text = stringResource(if (granted) R.string.permission_granted else R.string.permission_not_granted),
            color = if (granted) VuGreen else DeckBCrimson,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}
