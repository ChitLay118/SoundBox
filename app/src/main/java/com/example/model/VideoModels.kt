package com.example.model

/**
 * Active media mode for an individual DJ Deck (Deck A or Deck B).
 */
enum class DeckMediaMode {
    AUDIO,
    LOCAL_VIDEO,
    YOUTUBE_VIDEO
}

/**
 * Unified tabs inside the Per-Deck Media Picker modal.
 */
enum class MediaPickerTab(val label: String) {
    PHONE_MUSIC("Phone Music"),
    ONLINE_MUSIC("Online Music"),
    PHONE_VIDEOS("Phone Videos"),
    YOUTUBE_SEARCH("YouTube Search"),
    DIRECT_URL("Stream URL")
}

/**
 * Playback resolution tier for embedded YouTube decks:
 * - [RESOLVING]: probing Piped/Invidious mirrors for direct ExoPlayer streams
 * - [EXO_STREAM]: playing direct MP4/WebM stream inside ExoPlayer with full DSP mixer control
 * - [MOBILE_WEB]: playing via direct `m.youtube.com/watch` + `<video>` DOM JS bridge fallback
 */
enum class YouTubePlaybackTier {
    NONE,
    RESOLVING,
    EXO_STREAM,
    MOBILE_WEB
}

/**
 * Video source loaded onto an individual deck (local file, stream URL, or YouTube video).
 */
data class DeckVideoState(
    val title: String,
    val subtitle: String = "",
    val uriString: String = "",
    val youtubeVideoId: String? = null,
    val channelName: String = "",
    val thumbnailUrl: String = "",
    val isRemoteStream: Boolean = false,
    val playbackTier: YouTubePlaybackTier = YouTubePlaybackTier.NONE,
    val resolvedVideoUrl: String? = null,
    val resolvedAudioUrl: String? = null
) {
    val isYouTube: Boolean
        get() = !youtubeVideoId.isNullOrBlank()

    val isUsingExoPlayer: Boolean
        get() = !isYouTube || playbackTier == YouTubePlaybackTier.EXO_STREAM
}

/**
 * Legacy helper enum retained for compatibility with video helper utilities & tests.
 */
enum class VideoSourceTab(val label: String) {
    PHONE_VIDEOS("Phone Videos"),
    YOUTUBE_SEARCH("YouTube Search"),
    DIRECT_URL("Direct URL")
}

/**
 * Size presets retained for helper tests.
 */
enum class FloatingVideoSize(
    val shortLabel: String,
    val widthDp: Int,
    val heightDp: Int
) {
    SMALL("S", 214, 146),
    MEDIUM("M", 292, 194),
    LARGE("L", 376, 246);

    fun next(): FloatingVideoSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> LARGE
        LARGE -> SMALL
    }
}

sealed interface VideoSource {
    val displayTitle: String
    val displaySubtitle: String

    data class LocalOrStream(
        val uriString: String,
        override val displayTitle: String,
        override val displaySubtitle: String = "",
        val isRemoteStream: Boolean = false
    ) : VideoSource

    data class YouTube(
        val videoId: String,
        override val displayTitle: String,
        val channelName: String = "YouTube",
        val durationText: String = "",
        val thumbnailUrl: String = ""
    ) : VideoSource {
        override val displaySubtitle: String
            get() = if (durationText.isNotBlank()) "$channelName · $durationText" else channelName
    }
}

/**
 * Video item scanned from MediaStore or picked via Android Photo Picker / SAF.
 */
data class LocalVideoItem(
    val id: Long,
    val title: String,
    val uriString: String,
    val durationMs: Long,
    val sizeBytes: Long = 0L,
    val resolutionLabel: String = ""
) {
    val stableKey: String
        get() = "video:$uriString"
}

/**
 * YouTube search result parsed from InnerTube/YouTube HTML/Piped/Invidious endpoints.
 */
data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val channelName: String,
    val durationText: String,
    val thumbnailUrl: String,
    val viewCountText: String = ""
)

data class FloatingVideoUiState(
    val activeSource: VideoSource? = null,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val volume: Float = 0.72f,
    val windowSize: FloatingVideoSize = FloatingVideoSize.MEDIUM,
    val controlsVisible: Boolean = true
)
