package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartDisplay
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.YouTubeSearchRepository
import com.example.model.DeckId
import com.example.model.LocalAudioTrack
import com.example.model.LocalVideoItem
import com.example.model.MediaPickerTab
import com.example.model.PermissionState
import com.example.model.RemoteCatalogTrack
import com.example.model.TrackDownloadStatus
import com.example.model.YouTubeSearchResult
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
import com.example.ui.theme.VuRed
import kotlin.math.roundToInt

/**
 * Unified Per-Deck Media Picker modal allowing Deck A or Deck B to load:
 * 1. Phone Music (`MediaStore.Audio` + SAF Browse File)
 * 2. Online Music (`music.json` 517+ catalog with streaming & offline downloads)
 * 3. Phone Videos (`MediaStore.Video.Media` + zero-permission Android Photo Picker)
 * 4. In-App YouTube Search (keyless InnerTube/YouTube HTML/Piped/Invidious + link ID extraction)
 * 5. Direct Stream URL (`.mp4` / `.mkv` / `.webm` / `.m3u8` / YouTube link)
 */
@Composable
fun LocalTrackPickerDialog(
    targetDeck: DeckId,
    selectedTab: MediaPickerTab,
    localTracks: List<LocalAudioTrack>,
    isScanningLocal: Boolean,
    hasAudioPermission: Boolean,
    remoteTracks: List<RemoteCatalogTrack>,
    isLoadingCatalog: Boolean,
    catalogError: String?,
    downloadStates: Map<Long, TrackDownloadStatus>,
    localVideos: List<LocalVideoItem>,
    isScanningVideos: Boolean,
    youtubeQuery: String,
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYouTube: Boolean,
    youtubeSearchError: String?,
    loadedUriA: String?,
    loadedUriB: String?,
    loadedRemoteIdA: Long?,
    loadedRemoteIdB: Long?,
    loadedVideoUriA: String?,
    loadedVideoUriB: String?,
    loadedYoutubeIdA: String?,
    loadedYoutubeIdB: String?,
    onSelectTab: (MediaPickerTab) -> Unit,
    onSelectLocalForDeck: (DeckId, LocalAudioTrack) -> Unit,
    onSelectCatalogForDeck: (DeckId, RemoteCatalogTrack) -> Unit,
    onDownloadCatalogTrack: (RemoteCatalogTrack) -> Unit,
    onSelectVideoForDeck: (DeckId, LocalVideoItem) -> Unit,
    onSelectYouTubeForDeck: (DeckId, YouTubeSearchResult) -> Unit,
    onPlayYouTubeIdForDeck: (DeckId, String, String?) -> Unit,
    onPlayStreamUrlForDeck: (DeckId, String) -> Unit,
    onYouTubeQueryChange: (String) -> Unit,
    onSubmitYouTubeSearch: (String) -> Unit,
    onBrowseAudioFile: () -> Unit,
    onBrowsePhoneVideo: () -> Unit,
    onRefreshActiveTab: () -> Unit,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var streamUrlInput by remember { mutableStateOf("") }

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
    val filteredVideos = remember(localVideos, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) localVideos
        else localVideos.filter { it.title.contains(q, ignoreCase = true) }
    }
    val detectedYouTubeId = remember(youtubeQuery) {
        YouTubeSearchRepository.extractYouTubeVideoId(youtubeQuery)
    }
    val targetAccent = if (targetDeck == DeckId.A) DeckACyan else DeckBCrimson

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .widthIn(max = 820.dp)
                .fillMaxHeight(0.92f)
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
                        imageVector = if (selectedTab == MediaPickerTab.PHONE_VIDEOS ||
                            selectedTab == MediaPickerTab.YOUTUBE_SEARCH ||
                            selectedTab == MediaPickerTab.DIRECT_URL
                        ) Icons.Filled.OndemandVideo else Icons.Filled.LibraryMusic,
                        contentDescription = null,
                        tint = targetAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.media_picker_title, targetDeck.name),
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
                    if (selectedTab == MediaPickerTab.PHONE_VIDEOS) {
                        OutlinedButton(
                            onClick = onBrowsePhoneVideo,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, targetAccent.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = targetAccent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("browse_video_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.video_browse_gallery),
                                fontFamily = UiFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                    } else if (selectedTab == MediaPickerTab.PHONE_MUSIC || selectedTab == MediaPickerTab.ONLINE_MUSIC) {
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
                    }

                    if (selectedTab != MediaPickerTab.DIRECT_URL &&
                        (selectedTab != MediaPickerTab.PHONE_MUSIC || hasAudioPermission)
                    ) {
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

            // Unified 5-Tab Bar: Phone Music | Online Music | Phone Videos | YouTube Search | Stream URL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(9.dp))
                    .background(ConsoleBackgroundDeep)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(9.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SourceTabChip(
                    icon = Icons.Filled.PhoneAndroid,
                    label = "${stringResource(R.string.tab_phone_music)} (${localTracks.size})",
                    selected = selectedTab == MediaPickerTab.PHONE_MUSIC,
                    accent = targetAccent,
                    tag = "tab_phone_music",
                    onClick = { onSelectTab(MediaPickerTab.PHONE_MUSIC) }
                )
                val catalogCountLabel = if (remoteTracks.isNotEmpty()) {
                    "${remoteTracks.size}"
                } else {
                    stringResource(R.string.tab_online_catalog_placeholder)
                }
                SourceTabChip(
                    icon = Icons.Filled.CloudQueue,
                    label = "${stringResource(R.string.tab_online_music)} ($catalogCountLabel)",
                    selected = selectedTab == MediaPickerTab.ONLINE_MUSIC,
                    accent = targetAccent,
                    tag = "tab_online_catalog",
                    onClick = { onSelectTab(MediaPickerTab.ONLINE_MUSIC) }
                )
                SourceTabChip(
                    icon = Icons.Filled.Movie,
                    label = "${stringResource(R.string.video_tab_phone)} (${localVideos.size})",
                    selected = selectedTab == MediaPickerTab.PHONE_VIDEOS,
                    accent = targetAccent,
                    tag = "tab_phone_videos",
                    onClick = { onSelectTab(MediaPickerTab.PHONE_VIDEOS) }
                )
                SourceTabChip(
                    icon = Icons.Filled.SmartDisplay,
                    label = stringResource(R.string.video_tab_youtube),
                    selected = selectedTab == MediaPickerTab.YOUTUBE_SEARCH,
                    accent = FilterAmber,
                    tag = "tab_youtube_search",
                    onClick = { onSelectTab(MediaPickerTab.YOUTUBE_SEARCH) }
                )
                SourceTabChip(
                    icon = Icons.Filled.Link,
                    label = stringResource(R.string.video_tab_url),
                    selected = selectedTab == MediaPickerTab.DIRECT_URL,
                    accent = targetAccent,
                    tag = "tab_direct_url",
                    onClick = { onSelectTab(MediaPickerTab.DIRECT_URL) }
                )
            }

            // Tab-specific Search / Query Controls
            when (selectedTab) {
                MediaPickerTab.PHONE_MUSIC,
                MediaPickerTab.ONLINE_MUSIC,
                MediaPickerTab.PHONE_VIDEOS -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(
                                    if (selectedTab == MediaPickerTab.PHONE_VIDEOS) R.string.video_search_local_hint
                                    else R.string.search_songs_hint
                                ),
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
                            .fillMaxWidth()
                            .testTag("track_search_input")
                    )
                }

                MediaPickerTab.YOUTUBE_SEARCH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = youtubeQuery,
                                onValueChange = onYouTubeQueryChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmitYouTubeSearch(youtubeQuery) }),
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.video_search_youtube_hint),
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
                                        tint = FilterAmber,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (youtubeQuery.isNotEmpty()) {
                                        IconButton(onClick = { onYouTubeQueryChange("") }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = null,
                                                tint = TextMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FilterAmber,
                                    unfocusedBorderColor = ConsoleBorder,
                                    focusedContainerColor = ConsoleBackgroundDeep,
                                    unfocusedContainerColor = ConsoleBackgroundDeep,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = FilterAmber
                                ),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("youtube_search_input")
                            )

                            Button(
                                onClick = { onSubmitYouTubeSearch(youtubeQuery) },
                                enabled = !isSearchingYouTube && youtubeQuery.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FilterAmber,
                                    contentColor = ConsoleBackgroundDeep
                                ),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("youtube_search_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.video_search_button),
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        // Quick DJ Category Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(YouTubeSearchRepository.QUICK_CATEGORIES) { chipLabel ->
                                val selected = youtubeQuery.equals(chipLabel, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) FilterAmber.copy(alpha = 0.24f)
                                            else ConsoleControlSurface
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) FilterAmber else ConsoleBorder,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onYouTubeQueryChange(chipLabel)
                                            onSubmitYouTubeSearch(chipLabel)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = chipLabel,
                                        color = if (selected) FilterAmber else TextSecondary,
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }

                        if (detectedYouTubeId != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FilterAmber.copy(alpha = 0.16f))
                                    .border(1.dp, FilterAmber.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .clickable { onPlayYouTubeIdForDeck(targetDeck, detectedYouTubeId, null) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = FilterAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${stringResource(R.string.video_youtube_play_link)} to Deck ${targetDeck.name} ($detectedYouTubeId)",
                                    color = FilterAmber,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                MediaPickerTab.DIRECT_URL -> Unit
            }

            // Tab Content Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleBackgroundDeep)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
            ) {
                when (selectedTab) {
                    MediaPickerTab.PHONE_MUSIC -> {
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
                    }

                    MediaPickerTab.ONLINE_MUSIC -> {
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

                    MediaPickerTab.PHONE_VIDEOS -> {
                        PhoneVideosListContent(
                            videos = localVideos,
                            filtered = filteredVideos,
                            isScanning = isScanningVideos,
                            targetDeck = targetDeck,
                            targetAccent = targetAccent,
                            loadedVideoUriA = loadedVideoUriA,
                            loadedVideoUriB = loadedVideoUriB,
                            onSelectForDeck = onSelectVideoForDeck,
                            onBrowseVideo = onBrowsePhoneVideo
                        )
                    }

                    MediaPickerTab.YOUTUBE_SEARCH -> {
                        YouTubeResultsListContent(
                            results = youtubeResults,
                            isSearching = isSearchingYouTube,
                            errorMessage = youtubeSearchError,
                            targetDeck = targetDeck,
                            loadedYoutubeIdA = loadedYoutubeIdA,
                            loadedYoutubeIdB = loadedYoutubeIdB,
                            onSelectForDeck = onSelectYouTubeForDeck,
                            onRetry = { onSubmitYouTubeSearch(youtubeQuery) }
                        )
                    }

                    MediaPickerTab.DIRECT_URL -> {
                        DirectVideoUrlContent(
                            urlInput = streamUrlInput,
                            targetDeck = targetDeck,
                            accent = targetAccent,
                            onUrlChange = { streamUrlInput = it },
                            onLoadUrlForDeck = { deckId, raw -> onPlayStreamUrlForDeck(deckId, raw) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneVideosListContent(
    videos: List<LocalVideoItem>,
    filtered: List<LocalVideoItem>,
    isScanning: Boolean,
    targetDeck: DeckId,
    targetAccent: Color,
    loadedVideoUriA: String?,
    loadedVideoUriB: String?,
    onSelectForDeck: (DeckId, LocalVideoItem) -> Unit,
    onBrowseVideo: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        when {
            isScanning && videos.isEmpty() -> {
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
                        text = stringResource(R.string.scanning_videos),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.5.sp
                    )
                }
            }

            videos.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.video_empty_local),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onBrowseVideo,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = targetAccent,
                            contentColor = ConsoleBackgroundDeep
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.video_browse_gallery),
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
                    itemsIndexed(filtered, key = { _, item -> item.uriString }) { index, video ->
                        val onA = video.uriString == loadedVideoUriA
                        val onB = video.uriString == loadedVideoUriB
                        val meta = buildList {
                            if (video.durationMs > 0L) add(formatTimeMs(video.durationMs))
                            if (video.resolutionLabel.isNotBlank()) add(video.resolutionLabel)
                            val sizeStr = formatFileSize(video.sizeBytes)
                            if (sizeStr.isNotBlank()) add(sizeStr)
                        }.joinToString(" · ")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectForDeck(targetDeck, video) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("local_video_row_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleOutline,
                                contentDescription = null,
                                tint = targetAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    color = if (onA && targetDeck == DeckId.A) DeckACyan
                                    else if (onB && targetDeck == DeckId.B) DeckBCrimson
                                    else TextPrimary,
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        color = TextMuted,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            DeckLoadChip(
                                label = stringResource(R.string.deck_a_short),
                                active = onA,
                                accent = DeckACyan,
                                onClick = { onSelectForDeck(DeckId.A, video) }
                            )
                            DeckLoadChip(
                                label = stringResource(R.string.deck_b_short),
                                active = onB,
                                accent = DeckBCrimson,
                                onClick = { onSelectForDeck(DeckId.B, video) }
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
private fun YouTubeResultsListContent(
    results: List<YouTubeSearchResult>,
    isSearching: Boolean,
    errorMessage: String?,
    targetDeck: DeckId,
    loadedYoutubeIdA: String?,
    loadedYoutubeIdB: String?,
    onSelectForDeck: (DeckId, YouTubeSearchResult) -> Unit,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        when {
            isSearching -> {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = FilterAmber,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.searching_youtube_status),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.5.sp
                    )
                }
            }

            errorMessage != null && results.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = errorMessage,
                        color = VuRed,
                        fontFamily = UiFontFamily,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FilterAmber,
                            contentColor = ConsoleBackgroundDeep
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.retry_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            results.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SmartDisplay,
                        contentDescription = null,
                        tint = FilterAmber,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = stringResource(R.string.video_youtube_empty),
                        color = TextSecondary,
                        fontFamily = UiFontFamily,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(results, key = { _, item -> item.videoId }) { index, item ->
                        val onA = item.videoId == loadedYoutubeIdA
                        val onB = item.videoId == loadedYoutubeIdB
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectForDeck(targetDeck, item) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("youtube_result_row_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ConsoleControlSurface)
                                    .border(0.8.dp, ConsoleBorder, RoundedCornerShape(6.dp))
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().fillMaxHeight()
                                )
                                if (item.durationText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.Black.copy(alpha = 0.8f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = item.durationText,
                                            color = Color.White,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    color = if (onA && targetDeck == DeckId.A) DeckACyan
                                    else if (onB && targetDeck == DeckId.B) DeckBCrimson
                                    else TextPrimary,
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOf(item.channelName, item.viewCountText)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        color = TextMuted,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            DeckLoadChip(
                                label = stringResource(R.string.deck_a_short),
                                active = onA,
                                accent = DeckACyan,
                                onClick = { onSelectForDeck(DeckId.A, item) }
                            )
                            DeckLoadChip(
                                label = stringResource(R.string.deck_b_short),
                                active = onB,
                                accent = DeckBCrimson,
                                onClick = { onSelectForDeck(DeckId.B, item) }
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
private fun DirectVideoUrlContent(
    urlInput: String,
    targetDeck: DeckId,
    accent: Color,
    onUrlChange: (String) -> Unit,
    onLoadUrlForDeck: (DeckId, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.direct_url_subtitle, targetDeck.name),
            color = TextSecondary,
            fontFamily = UiFontFamily,
            fontSize = 12.sp
        )
        OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.video_url_hint),
                    color = TextMuted,
                    fontSize = 11.5.sp
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = ConsoleBorder,
                focusedContainerColor = ConsoleElevatedCard,
                unfocusedContainerColor = ConsoleElevatedCard,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = accent
            ),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("direct_video_url_input")
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onLoadUrlForDeck(DeckId.A, urlInput) },
                enabled = urlInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeckACyan,
                    contentColor = ConsoleBackgroundDeep
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("load_stream_deck_a")
            ) {
                Text("Load to Deck A", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
            Button(
                onClick = { onLoadUrlForDeck(DeckId.B, urlInput) },
                enabled = urlInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeckBCrimson,
                    contentColor = ConsoleBackgroundDeep
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("load_stream_deck_b")
            ) {
                Text("Load to Deck B", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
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
