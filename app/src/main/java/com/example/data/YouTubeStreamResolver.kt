package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedYouTubeStream(
    val videoId: String,
    val videoUrl: String,
    val audioUrl: String? = null,
    val durationMs: Long = 0L,
    val qualityLabel: String = "",
    val sourceMirror: String = ""
)

/**
 * Resolves a YouTube 11-character `videoId` into direct progressive or adaptive video+audio
 * stream URLs via public Piped and Invidious APIs using OkHttp (zero API key required),
 * allowing Media3 ExoPlayer + [com.example.audio.DjDeckAudioProcessor] to run native DSP
 * (EQ, Filter, Pitch/Tempo, Crossfader, Seek, PCM VU) on YouTube videos.
 */
class YouTubeStreamResolver(
    private val httpClient: OkHttpClient = defaultResolverClient()
) {
    private data class CachedEntry(
        val stream: ResolvedYouTubeStream,
        val cachedAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CachedEntry>()

    suspend fun resolveStream(videoId: String): Result<ResolvedYouTubeStream> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length != 11) {
            return@withContext Result.failure(IllegalArgumentException("Invalid YouTube videoId"))
        }

        val now = System.currentTimeMillis()
        val cached = cache[cleanId]
        if (cached != null && now - cached.cachedAtMs < CACHE_TTL_MS) {
            return@withContext Result.success(cached.stream)
        }

        var lastError: Throwable? = null

        // 1. Try public Piped /streams/<id> mirrors
        for (baseUrl in PIPED_MIRRORS) {
            val attempt = runCatching {
                val json = executeGetJson("$baseUrl/streams/$cleanId")
                parsePipedStreamsJson(cleanId, baseUrl, json)
                    ?: throw IOException("No compatible MP4/WebM streams from $baseUrl")
            }
            val resolved = attempt.getOrNull()
            if (resolved != null) {
                cache[cleanId] = CachedEntry(resolved, now)
                return@withContext Result.success(resolved)
            }
            attempt.exceptionOrNull()?.let { lastError = it }
        }

        // 2. Try public Invidious /api/v1/videos/<id> mirrors
        for (baseUrl in INVIDIOUS_MIRRORS) {
            val attempt = runCatching {
                val json = executeGetJson("$baseUrl/api/v1/videos/$cleanId")
                parseInvidiousVideoJson(cleanId, baseUrl, json)
                    ?: throw IOException("No compatible MP4/WebM streams from $baseUrl")
            }
            val resolved = attempt.getOrNull()
            if (resolved != null) {
                cache[cleanId] = CachedEntry(resolved, now)
                return@withContext Result.success(resolved)
            }
            attempt.exceptionOrNull()?.let { lastError = it }
        }

        Result.failure(lastError ?: IOException("No direct stream mirrors available for $cleanId"))
    }

    fun invalidateCache(videoId: String) {
        cache.remove(videoId.trim())
    }

    private fun executeGetJson(url: String): String {
        val request = Request.Builder()
            .url(url)
            .get()
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "application/json, */*")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} from $url")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) {
                throw IOException("Empty response from $url")
            }
            return body
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 8 * 60 * 1000L

        private val PIPED_MIRRORS = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.r4fo.com",
            "https://api.piped.private.coffee",
            "https://pipedapi.adminforge.de"
        )

        private val INVIDIOUS_MIRRORS = listOf(
            "https://iv.ggtyler.dev",
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be"
        )

        fun defaultResolverClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(3500, TimeUnit.MILLISECONDS)
            .readTimeout(4500, TimeUnit.MILLISECONDS)
            .callTimeout(5500, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        internal data class StreamCandidate(
            val url: String,
            val mimeType: String,
            val bitrate: Int,
            val height: Int,
            val videoOnly: Boolean,
            val quality: String
        )

        internal fun parsePipedStreamsJson(
            videoId: String,
            sourceMirror: String,
            rawJson: String
        ): ResolvedYouTubeStream? {
            val root = JSONObject(rawJson)
            if (root.has("error") && !root.isNull("error")) {
                return null
            }
            val durationSec = root.optLong("duration", 0L).coerceAtLeast(0L)
            val durationMs = durationSec * 1000L

            val videoList = parsePipedCandidateList(root.optJSONArray("videoStreams"), defaultVideoOnly = false)
            val audioList = parsePipedCandidateList(root.optJSONArray("audioStreams"), defaultVideoOnly = true)

            return selectBestStreams(
                videoId = videoId,
                videoCandidates = videoList,
                audioCandidates = audioList,
                durationMs = durationMs,
                sourceMirror = sourceMirror
            )
        }

        private fun parsePipedCandidateList(
            arr: JSONArray?,
            defaultVideoOnly: Boolean
        ): List<StreamCandidate> {
            if (arr == null) return emptyList()
            val out = ArrayList<StreamCandidate>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").trim()
                if (!url.startsWith("http")) continue
                val mime = obj.optString("mimeType").ifBlank { obj.optString("format") }.lowercase()
                val quality = obj.optString("quality").trim()
                val height = obj.optInt("height", 0).takeIf { it > 0 } ?: parseHeightFromLabel(quality)
                val bitrate = obj.optInt("bitrate", 0)
                val videoOnly = obj.optBoolean("videoOnly", defaultVideoOnly)
                out += StreamCandidate(
                    url = url,
                    mimeType = mime,
                    bitrate = bitrate,
                    height = height,
                    videoOnly = videoOnly,
                    quality = quality
                )
            }
            return out
        }

        internal fun parseInvidiousVideoJson(
            videoId: String,
            sourceMirror: String,
            rawJson: String
        ): ResolvedYouTubeStream? {
            val root = JSONObject(rawJson)
            if (root.has("error") && !root.isNull("error")) {
                return null
            }
            val durationSec = root.optLong("lengthSeconds", 0L).coerceAtLeast(0L)
            val durationMs = durationSec * 1000L

            val videoList = ArrayList<StreamCandidate>()
            val audioList = ArrayList<StreamCandidate>()

            // formatStreams are progressive muxed streams (e.g. 360p/720p MP4)
            val formatArr = root.optJSONArray("formatStreams")
            if (formatArr != null) {
                for (i in 0 until formatArr.length()) {
                    val obj = formatArr.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (!url.startsWith("http")) continue
                    val mime = obj.optString("type").ifBlank { obj.optString("container") }.lowercase()
                    val quality = obj.optString("qualityLabel").ifBlank { obj.optString("resolution") }.trim()
                    val height = parseHeightFromLabel(quality)
                    val bitrate = obj.optString("bitrate").toIntOrNull() ?: 0
                    videoList += StreamCandidate(
                        url = url,
                        mimeType = mime,
                        bitrate = bitrate,
                        height = height,
                        videoOnly = false,
                        quality = quality
                    )
                }
            }

            // adaptiveFormats contain separate high-res video & M4A/Opus audio streams
            val adaptiveArr = root.optJSONArray("adaptiveFormats")
            if (adaptiveArr != null) {
                for (i in 0 until adaptiveArr.length()) {
                    val obj = adaptiveArr.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (!url.startsWith("http")) continue
                    val mime = obj.optString("type").ifBlank { obj.optString("container") }.lowercase()
                    val bitrate = obj.optString("bitrate").toIntOrNull() ?: obj.optInt("bitrate", 0)
                    val quality = obj.optString("qualityLabel").ifBlank { obj.optString("resolution") }.trim()
                    val height = parseHeightFromLabel(quality)
                    val candidate = StreamCandidate(
                        url = url,
                        mimeType = mime,
                        bitrate = bitrate,
                        height = height,
                        videoOnly = true,
                        quality = quality
                    )
                    if (mime.startsWith("audio/") || mime.contains("mp4a") || mime.contains("opus")) {
                        audioList += candidate
                    } else if (mime.startsWith("video/") || height > 0) {
                        videoList += candidate
                    }
                }
            }

            return selectBestStreams(
                videoId = videoId,
                videoCandidates = videoList,
                audioCandidates = audioList,
                durationMs = durationMs,
                sourceMirror = sourceMirror
            )
        }

        internal fun parseHeightFromLabel(label: String): Int {
            val match = Regex("""(\d{3,4})[pP]""").find(label)
            return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        }

        internal fun selectBestStreams(
            videoId: String,
            videoCandidates: List<StreamCandidate>,
            audioCandidates: List<StreamCandidate>,
            durationMs: Long,
            sourceMirror: String
        ): ResolvedYouTubeStream? {
            val validVideos = videoCandidates.filter { it.url.startsWith("http") }
            if (validVideos.isEmpty()) return null

            // 1. Prefer progressive muxed streams (videoOnly == false) — single reliable connection
            // Favor MP4 360p..720p first for fast buffering inside mini DJ deck viewports.
            val muxed = validVideos.filter { !it.videoOnly }
            if (muxed.isNotEmpty()) {
                val bestMuxed = muxed.maxWithOrNull(
                    compareBy<StreamCandidate>(
                        { it.mimeType.contains("mp4") || it.mimeType.contains("avc") },
                        { it.height in 360..720 },
                        { if (it.height <= 720) it.height else 720 - (it.height - 720) / 4 },
                        { it.bitrate }
                    )
                )
                if (bestMuxed != null) {
                    return ResolvedYouTubeStream(
                        videoId = videoId,
                        videoUrl = bestMuxed.url,
                        audioUrl = null,
                        durationMs = durationMs,
                        qualityLabel = bestMuxed.quality.ifBlank { "${bestMuxed.height}p" },
                        sourceMirror = sourceMirror
                    )
                }
            }

            // 2. Adaptive video + separate audio via ExoPlayer MergingMediaSource
            val validAudio = audioCandidates.filter { it.url.startsWith("http") }
            if (validAudio.isNotEmpty()) {
                val bestVideo = validVideos.maxWithOrNull(
                    compareBy<StreamCandidate>(
                        { it.mimeType.contains("mp4") || it.mimeType.contains("avc") },
                        { it.height in 360..720 },
                        { if (it.height <= 720) it.height else 720 - (it.height - 720) / 4 },
                        { it.bitrate }
                    )
                )
                val bestAudio = validAudio.maxWithOrNull(
                    compareBy<StreamCandidate>(
                        { it.mimeType.contains("mp4") || it.mimeType.contains("m4a") },
                        { it.bitrate }
                    )
                )
                if (bestVideo != null && bestAudio != null) {
                    return ResolvedYouTubeStream(
                        videoId = videoId,
                        videoUrl = bestVideo.url,
                        audioUrl = bestAudio.url,
                        durationMs = durationMs,
                        qualityLabel = bestVideo.quality.ifBlank { "${bestVideo.height}p" },
                        sourceMirror = sourceMirror
                    )
                }
            }

            return null
        }
    }
}
