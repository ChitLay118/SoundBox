package com.example.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class DeckId {
    A,
    B
}

enum class MusicSourceTab {
    PHONE_MUSIC,
    ONLINE_CATALOG
}

enum class FxType(val displayName: String, val shortLabel: String) {
    LOW_PASS("FX 1: Low-Pass Filter", "LPF"),
    ECHO("FX 2: Echo", "ECHO"),
    FLANGER("FX 3: Flanger", "FLNG"),
    REVERB("FX 4: Reverb", "VERB")
}

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val uriString: String,
    val durationMs: Long,
    val estimatedBpm: Float = 128f,
    val waveform: List<Float> = emptyList(),
    val isRemote: Boolean = false,
    val isDownloadedOffline: Boolean = false,
    val remoteCatalogId: Long? = null,
    val album: String = "",
    val fileFormat: String = "",
    val fileSizeBytes: Long = 0L
) {
    val stableKey: String
        get() = if (remoteCatalogId != null) "remote:$remoteCatalogId" else "local:$uriString"
}

data class RemoteCatalogTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val filename: String,
    val fileSize: Long,
    val fileFormat: String,
    val downloadUrl: String,
    val streamUrl: String,
    val releaseTag: String
)

sealed interface TrackDownloadStatus {
    data object NotDownloaded : TrackDownloadStatus
    data class Downloading(
        val progress: Float,
        val bytesRead: Long,
        val totalBytes: Long
    ) : TrackDownloadStatus

    data class Downloaded(
        val localFilePath: String,
        val fileSizeBytes: Long
    ) : TrackDownloadStatus

    data class Failed(val message: String) : TrackDownloadStatus
}

data class SavedScreenItem(
    val id: String,
    val screenNumber: Int,
    val label: String,
    val originalFileName: String,
    val storedFileName: String,
    val addedAtMillis: Long
)

data class MasterEqPreset(
    val name: String,
    val bands: List<Float>,
    val bassBoost: Float,
    val virtualizer: Float
)

data class MasterDspState(
    val selectedPreset: String = "Flat",
    val eqBands: List<Float> = List(5) { 0f },
    val bassBoost: Float = 0.2f,
    val virtualizer: Float = 0.15f,
    val reverbLevel: Float = 0f,
    val limiterEnabled: Boolean = true
)

data class PermissionState(
    val hasAudioPermission: Boolean = false,
    val hasRecordPermission: Boolean = false
)

data class DeckUiState(
    val deckId: DeckId,
    val track: LocalAudioTrack? = null,
    val trackIndex: Int = -1,
    val sourceTab: MusicSourceTab = MusicSourceTab.PHONE_MUSIC,
    val isPlaying: Boolean = false,
    val isScratching: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val gain: Float = 0.7f,
    val eqHigh: Float = 0.5f,
    val eqMidHigh: Float = 0.5f,
    val eqMid: Float = 0.5f,
    val eqLow: Float = 0.5f,
    val eqSubBass: Float = 0.5f,
    val filter: Float = 0.5f,
    val volume: Float = 0.85f,
    val pitchPercent: Float = 0f,
    val cuePointMs: Long = 0L,
    val activePadIndex: Int = -1,
    val fxDepth: Float = 0.5f,
    val fxRate: Float = 0.5f,
    val fxBeat: Float = 0.5f,
    val fxWetDry: Float = 0f,
    val xyX: Float = 0.5f,
    val xyY: Float = 0.5f,
    val selectedFx: FxType = FxType.LOW_PASS,
    val isShiftLocked: Boolean = false,
    val loopBeats: Int = 4,
    val isLoopActive: Boolean = false,
    val loopStartMs: Long = 0L,
    val loopEndMs: Long = 0L,
    val isSynced: Boolean = false,
    val vuLevel: Float = 0f,
    val vuPeak: Float = 0f,
    val graphicEq14: List<Float> = List(14) { 0.5f },
    val graphicEqEnabled: Boolean = true,
    val activeEqPreset: String = "FLAT",
    val lowCut: Float = 0f,
    val highCut: Float = 1f,
    val sweepKnob: Float = 0.5f,
    val subBassLevel: Float = 0.5f,
    val mediaMode: DeckMediaMode = DeckMediaMode.AUDIO,
    val videoState: DeckVideoState? = null,
    val isVideoViewportVisible: Boolean = true
) {
    val hasVideoLoaded: Boolean
        get() = videoState != null

    val showEmbeddedVideo: Boolean
        get() = mediaMode != DeckMediaMode.AUDIO && videoState != null && isVideoViewportVisible

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class MixerUiState(
    val activeSkin: MixerSkin = MixerSkin.CLASSIC_VINYL,
    val deckA: DeckUiState = DeckUiState(DeckId.A),
    val deckB: DeckUiState = DeckUiState(DeckId.B),
    val masterBpm: Float = 140f,
    val beatStep: Int = 0,
    val keyLockEnabled: Boolean = true,
    val crossfader: Float = 0f,
    val masterVolume: Float = 0.85f,
    val cueMix: Float = 0.5f,
    val boothVolume: Float = 0.75f,
    val linkEqChAB: Boolean = false,
    val isFullscreen: Boolean = true,
    val localTracks: List<LocalAudioTrack> = emptyList(),
    val isScanningTracks: Boolean = false,
    val remoteCatalogTracks: List<RemoteCatalogTrack> = emptyList(),
    val isLoadingCatalog: Boolean = false,
    val catalogError: String? = null,
    val downloadStates: Map<Long, TrackDownloadStatus> = emptyMap(),
    val selectedLibraryTab: MusicSourceTab = MusicSourceTab.PHONE_MUSIC,
    val selectedPickerTab: MediaPickerTab = MediaPickerTab.PHONE_MUSIC,
    val savedScreens: List<SavedScreenItem> = emptyList(),
    val activeScreen: SavedScreenItem? = null,
    val activeScreenHtml: String? = null,
    val lockedZoomScreenIds: Set<String> = emptySet(),
    val screenZoomPercentById: Map<String, Int> = emptyMap(),
    val showScreenMenu: Boolean = false,
    val showMasterSettings: Boolean = false,
    val trackPickerDeck: DeckId? = null,
    val showPermissionDialog: Boolean = false,
    val permissions: PermissionState = PermissionState(),
    val masterDsp: MasterDspState = MasterDspState(),
    val statusMessage: String? = null,
    val showVideoPicker: Boolean = false,
    val selectedVideoTab: VideoSourceTab = VideoSourceTab.PHONE_VIDEOS,
    val localVideos: List<LocalVideoItem> = emptyList(),
    val isScanningVideos: Boolean = false,
    val youtubeSearchQuery: String = "",
    val youtubeResults: List<YouTubeSearchResult> = emptyList(),
    val isSearchingYouTube: Boolean = false,
    val youtubeSearchError: String? = null,
    val floatingVideo: FloatingVideoUiState = FloatingVideoUiState()
)

val LOOP_BEAT_OPTIONS = listOf(1, 2, 4, 8, 16, 32)

val MASTER_EQ_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

val MASTER_EQ_PRESETS = listOf(
    MasterEqPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f), bassBoost = 0.15f, virtualizer = 0.10f),
    MasterEqPreset("Club", listOf(0.55f, 0.25f, -0.05f, 0.30f, 0.48f), bassBoost = 0.58f, virtualizer = 0.36f),
    MasterEqPreset("Bass", listOf(0.85f, 0.48f, 0.0f, 0.10f, 0.18f), bassBoost = 0.84f, virtualizer = 0.24f),
    MasterEqPreset("Vocal", listOf(-0.20f, 0.12f, 0.55f, 0.45f, 0.15f), bassBoost = 0.15f, virtualizer = 0.30f),
    MasterEqPreset("Live", listOf(0.32f, 0.15f, 0.20f, 0.40f, 0.52f), bassBoost = 0.40f, virtualizer = 0.55f)
)

fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}

/**
 * Generates a deterministic bar envelope seeded strictly from the selected track URI so
 * the waveform stays responsive while compressed audio framing is sampled asynchronously.
 */
fun buildSeededWaveformShape(seedKey: String, barCount: Int = 88): List<Float> {
    if (barCount <= 0) return emptyList()
    val rng = Random(seedKey.hashCode())
    val phase = rng.nextDouble(0.0, Math.PI * 2.0)
    return List(barCount) { idx ->
        val norm = idx.toFloat() / barCount.coerceAtLeast(1)
        val macro = 0.55f + 0.30f * sin(norm * Math.PI * 6.0 + phase).toFloat()
        val pulse = 0.12f * abs(sin(norm * Math.PI * 22.0)).toFloat()
        val jitter = rng.nextFloat() * 0.32f
        val edgeTaper = when {
            norm < 0.04f -> norm / 0.04f
            norm > 0.96f -> (1f - norm) / 0.04f
            else -> 1f
        }.coerceIn(0.28f, 1f)
        ((macro + pulse + jitter - 0.18f) * edgeTaper).coerceIn(0.14f, 0.96f)
    }
}
