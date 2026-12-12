package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LocalAudioTrack
import com.example.model.RemoteCatalogTrack
import com.example.model.TrackDownloadStatus
import com.example.model.buildSeededWaveformShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

private val Context.downloadsDataStore by preferencesDataStore(name = "soundbox_downloads_prefs")

data class DownloadedTrackRecord(
    val trackId: Long,
    val sanitizedFilename: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val title: String,
    val artist: String,
    val releaseTag: String,
    val downloadedAtMillis: Long
)

/**
 * Manages offline downloads into `context.filesDir/downloaded_music/<filename>`,
 * persists downloaded track metadata in DataStore, strictly prevents duplicate downloads,
 * and resolves the playable URI (offline local file when downloaded, otherwise `stream_url`).
 */
class TrackDownloader(private val appContext: Context) {

    private object Keys {
        val downloadedRegistryJson = stringPreferencesKey("downloaded_tracks_registry_json")
    }

    private val registryMutex = Mutex()
    private val activeDownloads = ConcurrentHashMap<Long, Boolean>()

    private val downloadsDir: File
        get() = File(appContext.filesDir, DOWNLOADED_MUSIC_DIR).apply { if (!exists()) mkdirs() }

    private val _downloadStates = MutableStateFlow<Map<Long, TrackDownloadStatus>>(emptyMap())
    val downloadStates: StateFlow<Map<Long, TrackDownloadStatus>> = _downloadStates.asStateFlow()

    private val cachedRegistry = ConcurrentHashMap<Long, DownloadedTrackRecord>()

    /**
     * Reconciles DataStore metadata and actual files in `filesDir/downloaded_music/`
     * against the provided catalog so existing downloads show `Downloaded ✓` immediately
     * and cannot be re-downloaded.
     */
    suspend fun syncDownloadStates(catalog: List<RemoteCatalogTrack>) = withContext(Dispatchers.IO) {
        val records = loadRegistryRecords()
        registryMutex.withLock {
            cachedRegistry.clear()
            for (rec in records) {
                val file = File(rec.filePath)
                if (isConfinedValidFile(file)) {
                    cachedRegistry[rec.trackId] = rec
                }
            }
        }

        val resolvedMap = LinkedHashMap<Long, TrackDownloadStatus>(catalog.size)
        for (track in catalog) {
            val current = _downloadStates.value[track.id]
            if (current is TrackDownloadStatus.Downloading) {
                resolvedMap[track.id] = current
                continue
            }
            val existingFile = findExistingDownloadedFile(track)
            if (existingFile != null) {
                resolvedMap[track.id] = TrackDownloadStatus.Downloaded(
                    localFilePath = existingFile.absolutePath,
                    fileSizeBytes = existingFile.length()
                )
            } else {
                resolvedMap[track.id] = TrackDownloadStatus.NotDownloaded
            }
        }
        _downloadStates.value = resolvedMap
    }

    fun isTrackDownloaded(track: RemoteCatalogTrack): Boolean {
        return findExistingDownloadedFile(track) != null
    }

    fun findExistingDownloadedFile(track: RemoteCatalogTrack): File? {
        // 1. Check persisted DataStore registry entry
        val reg = cachedRegistry[track.id]
        if (reg != null) {
            val regFile = File(reg.filePath)
            if (isConfinedValidFile(regFile) && isAcceptableSize(regFile.length(), track.fileSize)) {
                return regFile
            }
        }
        // 2. Check deterministic sanitized filename in filesDir/downloaded_music/
        val safeName = sanitizeFilename(track.filename, track.id, track.fileFormat)
        val candidate = resolveConfinedFile(safeName) ?: return null
        if (isConfinedValidFile(candidate) && isAcceptableSize(candidate.length(), track.fileSize)) {
            return candidate
        }
        return null
    }

    fun toPlayableTrack(track: RemoteCatalogTrack): LocalAudioTrack {
        val offlineFile = findExistingDownloadedFile(track)
        val playableUri = if (offlineFile != null) {
            Uri.fromFile(offlineFile).toString()
        } else {
            track.streamUrl
        }
        return LocalAudioTrack(
            id = 100_000_000L + track.id,
            title = track.title,
            artist = track.artist,
            uriString = playableUri,
            durationMs = 0L,
            estimatedBpm = 128f,
            waveform = buildSeededWaveformShape("remote:${track.id}:${track.filename}"),
            isRemote = true,
            isDownloadedOffline = offlineFile != null,
            remoteCatalogId = track.id,
            album = track.album,
            fileFormat = track.fileFormat,
            fileSizeBytes = offlineFile?.length() ?: track.fileSize
        )
    }

    /**
     * Downloads the track into `filesDir/downloaded_music/<sanitizedFilename>` unless it already
     * exists locally or is already registered in DataStore. Never re-downloads existing files.
     */
    suspend fun downloadTrack(track: RemoteCatalogTrack): Result<TrackDownloadStatus.Downloaded> =
        withContext(Dispatchers.IO) {
            // Ensure registry is hydrated even if called before syncDownloadStates
            if (cachedRegistry.isEmpty()) {
                val records = loadRegistryRecords()
                registryMutex.withLock {
                    records.forEach { rec ->
                        val file = File(rec.filePath)
                        if (isConfinedValidFile(file)) cachedRegistry[rec.trackId] = rec
                    }
                }
            }

            findExistingDownloadedFile(track)?.let { existing ->
                val done = TrackDownloadStatus.Downloaded(
                    localFilePath = existing.absolutePath,
                    fileSizeBytes = existing.length()
                )
                updateTrackStatus(track.id, done)
                return@withContext Result.success(done)
            }

            if (activeDownloads.putIfAbsent(track.id, true) != null) {
                return@withContext Result.failure(IllegalStateException("Download already in progress."))
            }

            val safeName = sanitizeFilename(track.filename, track.id, track.fileFormat)
            val destination = resolveConfinedFile(safeName)
                ?: run {
                    activeDownloads.remove(track.id)
                    return@withContext Result.failure(IOException("Invalid target filename."))
                }
            val partFile = File(downloadsDir, "$safeName.part")

            try {
                updateTrackStatus(
                    track.id,
                    TrackDownloadStatus.Downloading(
                        progress = 0f,
                        bytesRead = 0L,
                        totalBytes = track.fileSize
                    )
                )

                val sourceUrl = track.downloadUrl.ifBlank { track.streamUrl }
                require(sourceUrl.startsWith("https://", ignoreCase = true) ||
                    sourceUrl.startsWith("http://", ignoreCase = true)
                ) {
                    "Unsupported download URL."
                }

                val conn = MusicCatalogRepository.openUrlFollowingRedirects(sourceUrl)
                try {
                    val headerLen = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
                    val expectedTotal = if (headerLen > 0L) headerLen else track.fileSize

                    if (partFile.exists()) partFile.delete()
                    var bytesWritten = 0L
                    var lastEmitTimeMs = 0L

                    conn.inputStream.use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                bytesWritten += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitTimeMs >= 80L) {
                                    lastEmitTimeMs = now
                                    val progress = if (expectedTotal > 0L) {
                                        (bytesWritten.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 0.99f)
                                    } else {
                                        0f
                                    }
                                    updateTrackStatus(
                                        track.id,
                                        TrackDownloadStatus.Downloading(
                                            progress = progress,
                                            bytesRead = bytesWritten,
                                            totalBytes = expectedTotal
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    require(bytesWritten > 0L) { "Downloaded file was empty." }
                    if (destination.exists()) destination.delete()
                    if (!partFile.renameTo(destination)) {
                        partFile.copyTo(destination, overwrite = true)
                        partFile.delete()
                    }

                    val record = DownloadedTrackRecord(
                        trackId = track.id,
                        sanitizedFilename = safeName,
                        filePath = destination.absolutePath,
                        fileSizeBytes = destination.length(),
                        title = track.title,
                        artist = track.artist,
                        releaseTag = track.releaseTag,
                        downloadedAtMillis = System.currentTimeMillis()
                    )
                    saveRegistryRecord(record)

                    val done = TrackDownloadStatus.Downloaded(
                        localFilePath = destination.absolutePath,
                        fileSizeBytes = destination.length()
                    )
                    updateTrackStatus(track.id, done)
                    Result.success(done)
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                runCatching { if (partFile.exists()) partFile.delete() }
                val message = t.localizedMessage ?: "Download failed."
                updateTrackStatus(track.id, TrackDownloadStatus.Failed(message))
                Result.failure(t)
            } finally {
                activeDownloads.remove(track.id)
            }
        }

    private fun updateTrackStatus(trackId: Long, status: TrackDownloadStatus) {
        _downloadStates.update { it + (trackId to status) }
    }

    private fun resolveConfinedFile(safeName: String): File? {
        if (safeName.isBlank() || safeName.contains('/') || safeName.contains('\\') || safeName.contains("..")) {
            return null
        }
        val rootCanonical = runCatching { downloadsDir.canonicalPath }.getOrNull() ?: return null
        val candidate = File(downloadsDir, safeName)
        val candidateCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (candidateCanonical.startsWith(rootCanonical + File.separator)) candidate else null
    }

    private fun isConfinedValidFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return false
        val rootCanonical = runCatching { downloadsDir.canonicalPath }.getOrNull() ?: return false
        val fileCanonical = runCatching { file.canonicalPath }.getOrNull() ?: return false
        return fileCanonical.startsWith(rootCanonical + File.separator)
    }

    private suspend fun loadRegistryRecords(): List<DownloadedTrackRecord> {
        val prefs = appContext.downloadsDataStore.data.first()
        val raw = prefs[Keys.downloadedRegistryJson].orEmpty()
        if (raw.isBlank()) return emptyList()
        return parseRegistryJson(raw)
    }

    private suspend fun saveRegistryRecord(record: DownloadedTrackRecord) {
        registryMutex.withLock {
            cachedRegistry[record.trackId] = record
            val all = cachedRegistry.values.sortedBy { it.trackId }
            val json = serializeRegistryJson(all)
            appContext.downloadsDataStore.edit { prefs ->
                prefs[Keys.downloadedRegistryJson] = json
            }
        }
    }

    companion object {
        const val DOWNLOADED_MUSIC_DIR = "downloaded_music"

        fun sanitizeFilename(rawFilename: String, trackId: Long, format: String): String {
            val baseOnly = rawFilename
                .replace('\\', '/')
                .substringAfterLast('/')
                .replace("..", "_")
                .trim()
                .trimStart('.')
            val cleaned = buildString(baseOnly.length) {
                for (ch in baseOnly) {
                    if (ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-' || ch == ' ') {
                        append(ch)
                    } else if (ch >= ' ') {
                        append('_')
                    }
                }
            }.trim().trim('.', '_')

            val ext = format.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "mp3" }
            return when {
                cleaned.isBlank() || cleaned.none { it.isLetterOrDigit() } -> "track_${trackId}.$ext"
                !cleaned.contains('.') -> "$cleaned.$ext"
                else -> cleaned
            }
        }

        internal fun isAcceptableSize(actualBytes: Long, expectedBytes: Long): Boolean {
            if (actualBytes <= 0L) return false
            if (expectedBytes <= 0L) return true
            // Allow minor metadata/header variance while rejecting truncated partial files
            return actualBytes >= (expectedBytes * 0.90).toLong().coerceAtLeast(1L)
        }

        internal fun parseRegistryJson(raw: String): List<DownloadedTrackRecord> {
            return runCatching {
                val arr = JSONArray(raw)
                val list = ArrayList<DownloadedTrackRecord>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optLong("trackId", -1L)
                    val path = obj.optString("filePath")
                    if (id < 0L || path.isBlank()) continue
                    list += DownloadedTrackRecord(
                        trackId = id,
                        sanitizedFilename = obj.optString("sanitizedFilename"),
                        filePath = path,
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        title = obj.optString("title"),
                        artist = obj.optString("artist"),
                        releaseTag = obj.optString("releaseTag"),
                        downloadedAtMillis = obj.optLong("downloadedAtMillis", 0L)
                    )
                }
                list
            }.getOrElse { emptyList() }
        }

        internal fun serializeRegistryJson(records: List<DownloadedTrackRecord>): String {
            val arr = JSONArray()
            for (rec in records) {
                arr.put(
                    JSONObject().apply {
                        put("trackId", rec.trackId)
                        put("sanitizedFilename", rec.sanitizedFilename)
                        put("filePath", rec.filePath)
                        put("fileSizeBytes", rec.fileSizeBytes)
                        put("title", rec.title)
                        put("artist", rec.artist)
                        put("releaseTag", rec.releaseTag)
                        put("downloadedAtMillis", rec.downloadedAtMillis)
                    }
                )
            }
            return arr.toString()
        }
    }
}
