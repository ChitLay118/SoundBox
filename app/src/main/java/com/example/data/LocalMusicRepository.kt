package com.example.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toUri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LocalAudioTrack
import com.example.model.MasterDspState
import com.example.model.buildSeededWaveformShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

private val Context.mixerPrefsDataStore by preferencesDataStore(name = "soundbox_mixer_prefs")

/**
 * Loads audio tracks strictly from the user's device storage via MediaStore and SAF
 * pickers, derives waveform amplitude envelopes from the selected file, and persists
 * master EQ/DSP preferences in DataStore.
 */
class LocalMusicRepository(private val appContext: Context) {

    private object Keys {
        val preset = stringPreferencesKey("master_eq_preset")
        val bands = stringPreferencesKey("master_eq_bands")
        val bassBoost = floatPreferencesKey("master_bass_boost")
        val virtualizer = floatPreferencesKey("master_virtualizer")
        val reverb = floatPreferencesKey("master_reverb")
        val limiter = booleanPreferencesKey("master_limiter")
    }

    val masterDspFlow: Flow<MasterDspState> = appContext.mixerPrefsDataStore.data.map { prefs ->
        val parsedBands = prefs[Keys.bands]
            ?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull()?.coerceIn(-1f, 1f) }
            ?.takeIf { it.size == 5 }
            ?: List(5) { 0f }

        MasterDspState(
            selectedPreset = prefs[Keys.preset] ?: "Flat",
            eqBands = parsedBands,
            bassBoost = (prefs[Keys.bassBoost] ?: 0.2f).coerceIn(0f, 1f),
            virtualizer = (prefs[Keys.virtualizer] ?: 0.15f).coerceIn(0f, 1f),
            reverbLevel = (prefs[Keys.reverb] ?: 0f).coerceIn(0f, 1f),
            limiterEnabled = prefs[Keys.limiter] ?: true
        )
    }

    suspend fun saveMasterDsp(state: MasterDspState) = withContext(Dispatchers.IO) {
        appContext.mixerPrefsDataStore.edit { prefs ->
            prefs[Keys.preset] = state.selectedPreset
            prefs[Keys.bands] = state.eqBands.take(5).joinToString(",")
            prefs[Keys.bassBoost] = state.bassBoost.coerceIn(0f, 1f)
            prefs[Keys.virtualizer] = state.virtualizer.coerceIn(0f, 1f)
            prefs[Keys.reverb] = state.reverbLevel.coerceIn(0f, 1f)
            prefs[Keys.limiter] = state.limiterEnabled
        }
    }

    suspend fun scanDeviceAudio(): List<LocalAudioTrack> = withContext(Dispatchers.IO) {
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE
        )

        val selection = "${MediaStore.Audio.Media.SIZE} > ?"
        val selectionArgs = arrayOf("16384")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val results = mutableListOf<LocalAudioTrack>()
        runCatching {
            appContext.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(displayCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty().lowercase(Locale.US)
                    if (!isSupportedAudio(mime, displayName)) continue

                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                    if (duration in 1L..2_999L) continue // Skip tiny notification chimes

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val fallbackName = displayName.substringBeforeLast('.').trim()
                    val cleanTitle = rawTitle.ifBlank { fallbackName }.ifBlank { "Track $id" }

                    val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                    val cleanArtist = if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                        "Local Audio"
                    } else {
                        rawArtist
                    }

                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    results += LocalAudioTrack(
                        id = id,
                        title = cleanTitle,
                        artist = cleanArtist,
                        uriString = contentUri,
                        durationMs = duration,
                        estimatedBpm = 128f,
                        waveform = buildSeededWaveformShape(contentUri)
                    )
                }
            }
        }
        results
    }

    suspend fun resolvePickedAudioTrack(uri: Uri): LocalAudioTrack? = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val displayName = queryDisplayName(uri).orEmpty()
        var title = displayName.substringBeforeLast('.').trim()
        var artist = "Local Audio"
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(appContext, uri)
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
            val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            if (!metaTitle.isNullOrBlank()) title = metaTitle
            if (!metaArtist.isNullOrBlank() && !metaArtist.equals("<unknown>", ignoreCase = true)) {
                artist = metaArtist
            }
            if (metaDuration != null && metaDuration > 0L) durationMs = metaDuration
        }.also {
            runCatching { retriever.release() }
        }

        val uriString = uri.toString()
        if (title.isBlank()) {
            title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?.ifBlank { "Audio File" } ?: "Audio File"
        }

        LocalAudioTrack(
            id = -abs(uriString.hashCode().toLong()).coerceAtLeast(1L),
            title = title,
            artist = artist,
            uriString = uriString,
            durationMs = durationMs,
            estimatedBpm = 128f,
            waveform = extractWaveformEnvelope(uriString)
        )
    }

    /**
     * Samples compressed frame energy evenly across the audio file timeline using MediaExtractor.
     * Fast across MP3/AAC/M4A/FLAC/OGG/WAV without loading large decoded PCM buffers into RAM.
     */
    suspend fun extractWaveformEnvelope(uriString: String, barCount: Int = 88): List<Float> =
        withContext(Dispatchers.IO) {
            val extractor = MediaExtractor()
            val sampled = runCatching {
                extractor.setDataSource(appContext, uriString.toUri(), null)
                var audioTrackIndex = -1
                var durationUs = 0L
                var maxInputSize = 256 * 1024
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        if (format.containsKey(android.media.MediaFormat.KEY_DURATION)) {
                            durationUs = format.getLong(android.media.MediaFormat.KEY_DURATION)
                        }
                        if (format.containsKey(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            maxInputSize = format
                                .getInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)
                                .coerceIn(32 * 1024, 1024 * 1024)
                        }
                        break
                    }
                }
                if (audioTrackIndex < 0 || durationUs <= 0L) return@runCatching null

                extractor.selectTrack(audioTrackIndex)
                val fallbackBuffer = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                    ByteBuffer.allocate(maxInputSize)
                } else {
                    null
                }
                val raw = FloatArray(barCount)
                var maxEnergy = 0f
                val framesPerBucket = 4
                for (bar in 0 until barCount) {
                    val targetUs = ((bar.toDouble() + 0.5) / barCount.toDouble() * durationUs).toLong()
                    extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    var sum = 0f
                    var count = 0
                    repeat(framesPerBucket) {
                        val sz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            extractor.sampleSize
                        } else {
                            val buf = fallbackBuffer!!
                            buf.clear()
                            runCatching { extractor.readSampleData(buf, 0).toLong() }.getOrDefault(-1L)
                        }
                        if (sz > 0L) {
                            sum += sz.toFloat()
                            count++
                        }
                        if (!extractor.advance()) return@repeat
                    }
                    val avg = if (count > 0) sum / count else 0f
                    raw[bar] = avg
                    if (avg > maxEnergy) maxEnergy = avg
                }

                if (maxEnergy <= 0f) return@runCatching null
                var minNonZero = Float.MAX_VALUE
                for (v in raw) {
                    if (v > 0f && v < minNonZero) minNonZero = v
                }
                val spread = maxEnergy - if (minNonZero < Float.MAX_VALUE) minNonZero else 0f
                if (spread < maxEnergy * 0.04f) {
                    // Constant bitrate stream where frame sizes are identical — keep readable contour
                    return@runCatching null
                }

                raw.map { v ->
                    val normalized = ((v - minNonZero).coerceAtLeast(0f) / spread).coerceIn(0f, 1f)
                    (0.16f + normalized.toDouble().pow(0.75).toFloat() * 0.82f).coerceIn(0.14f, 0.98f)
                }
            }.getOrNull().also {
                runCatching { extractor.release() }
            }

            sampled ?: buildSeededWaveformShape(uriString, barCount)
        }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else null
            }
        }.getOrNull()
    }

    private fun isSupportedAudio(mime: String, displayName: String): Boolean {
        if (mime.startsWith("audio/")) return true
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in SUPPORTED_AUDIO_EXTENSIONS
    }

    companion object {
        private val SUPPORTED_AUDIO_EXTENSIONS = setOf(
            "mp3", "wav", "m4a", "aac", "flac", "ogg", "opus", "wma", "amr", "3gp", "webm"
        )
    }
}
