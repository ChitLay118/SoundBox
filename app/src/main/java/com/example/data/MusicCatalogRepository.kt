package com.example.data

import android.content.Context
import com.example.model.RemoteCatalogTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Fetches and caches the remote GitHub music.json catalog with HTTP redirect support,
 * timeout handling, and strict JSON schema parsing.
 */
class MusicCatalogRepository(private val appContext: Context) {

    private val cacheDir: File
        get() = File(appContext.filesDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }
    private val cacheFile: File
        get() = File(cacheDir, CACHE_FILE_NAME)

    suspend fun fetchCatalog(forceRefresh: Boolean = false): Result<List<RemoteCatalogTrack>> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                readCachedCatalog()?.takeIf { it.isNotEmpty() }?.let { cached ->
                    // Still attempt network refresh if needed by caller, or return cached quickly?
                    // Only return cached immediately when caller didn't force refresh and network fails.
                    val networkAttempt = fetchRemoteCatalogJson()
                    if (networkAttempt.isSuccess) {
                        val json = networkAttempt.getOrThrow()
                        val parsed = parseMusicCatalogJson(json)
                        if (parsed.isNotEmpty()) {
                            writeCacheSafely(json)
                            return@withContext Result.success(parsed)
                        }
                    }
                    return@withContext Result.success(cached)
                }
            }

            fetchRemoteCatalogJson().mapCatching { rawJson ->
                val tracks = parseMusicCatalogJson(rawJson)
                require(tracks.isNotEmpty()) { "Remote catalog returned no playable tracks." }
                writeCacheSafely(rawJson)
                tracks
            }.recoverCatching { err ->
                val fallback = readCachedCatalog()
                if (!fallback.isNullOrEmpty()) {
                    fallback
                } else {
                    throw err
                }
            }
        }

    fun loadCachedOnly(): List<RemoteCatalogTrack> = readCachedCatalog().orEmpty()

    private fun readCachedCatalog(): List<RemoteCatalogTrack>? {
        val file = cacheFile
        if (!file.isFile || file.length() <= 2L) return null
        return runCatching {
            parseMusicCatalogJson(file.readText(StandardCharsets.UTF_8))
        }.getOrNull()
    }

    private fun writeCacheSafely(rawJson: String) {
        runCatching {
            val tmp = File(cacheDir, "$CACHE_FILE_NAME.tmp")
            tmp.writeText(rawJson, StandardCharsets.UTF_8)
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(rawJson, StandardCharsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private fun fetchRemoteCatalogJson(): Result<String> = runCatching {
        openUrlFollowingRedirects(CATALOG_URL).useAndDisconnect { conn ->
            conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        }
    }

    companion object {
        const val CATALOG_URL =
            "https://raw.githubusercontent.com/ChitLay118/SoundBox-Music-Data/main/music.json"
        private const val CACHE_DIR_NAME = "catalog_cache"
        private const val CACHE_FILE_NAME = "music_catalog.json"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 25_000
        private const val MAX_REDIRECTS = 8

        fun parseMusicCatalogJson(rawJson: String): List<RemoteCatalogTrack> {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return emptyList()
            val array = JSONArray(trimmed)
            val tracks = ArrayList<RemoteCatalogTrack>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optLong("id", (i + 1).toLong())
                val streamUrl = obj.optString("stream_url").trim()
                val downloadUrl = obj.optString("download_url").trim().ifEmpty { streamUrl }
                if (streamUrl.isEmpty() && downloadUrl.isEmpty()) continue

                val rawFilename = obj.optString("filename").trim()
                val fileFormat = obj.optString("file_format").trim().ifEmpty {
                    rawFilename.substringAfterLast('.', "mp3")
                }
                val title = obj.optString("title").trim().ifEmpty {
                    rawFilename.substringBeforeLast('.').ifEmpty { "Track $id" }
                }
                val artist = obj.optString("artist").trim().ifEmpty { "Unknown Artist" }
                val album = obj.optString("album").trim()
                val fileSize = obj.optLong("file_size", 0L).coerceAtLeast(0L)
                val releaseTag = obj.optString("release_tag").trim()

                val effectiveFilename = rawFilename.ifEmpty {
                    "track_${id}.${fileFormat.lowercase().ifEmpty { "mp3" }}"
                }

                tracks += RemoteCatalogTrack(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    filename = effectiveFilename,
                    fileSize = fileSize,
                    fileFormat = fileFormat,
                    downloadUrl = downloadUrl.ifEmpty { streamUrl },
                    streamUrl = streamUrl.ifEmpty { downloadUrl },
                    releaseTag = releaseTag
                )
            }
            return tracks
        }

        internal fun openUrlFollowingRedirects(initialUrl: String): HttpURLConnection {
            var currentUrl = initialUrl
            var hops = 0
            while (hops < MAX_REDIRECTS) {
                val url = URL(currentUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "SoundBox-Android/1.0")
                    setRequestProperty("Accept", "application/json, audio/*, */*")
                }
                conn.connect()
                val code = conn.responseCode
                if (code in 200..299) {
                    return conn
                }
                if (code in setOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) {
                        throw IOException("Redirect response ($code) missing Location header.")
                    }
                    currentUrl = URL(url, location).toString()
                    hops++
                    continue
                }
                val message = conn.responseMessage ?: "HTTP $code"
                conn.disconnect()
                throw IOException("Server returned HTTP $code: $message")
            }
            throw IOException("Too many HTTP redirects while connecting to $initialUrl")
        }

        private inline fun <T> HttpURLConnection.useAndDisconnect(block: (HttpURLConnection) -> T): T {
            return try {
                block(this)
            } finally {
                disconnect()
            }
        }
    }
}
