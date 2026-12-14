package com.example.data

import com.example.model.YouTubeSearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Keyless YouTube search repository powered by OkHttp with fast, resilient multi-tier fallback:
 * 1. YouTube InnerTube public JSON API (`youtubei/v1/search`)
 * 2. YouTube Search HTML `ytInitialData` JSON extraction (with consent-bypass SOCS cookie)
 * 3. Public Piped & Invidious search API mirrors
 * Plus direct 11-character `videoId` extraction from `youtube.com` / `youtu.be` / `/shorts/` / `/live/`.
 */
class YouTubeSearchRepository(
    private val httpClient: OkHttpClient = defaultClient(),
    private val mirrorClient: OkHttpClient = fastMirrorClient()
) {

    suspend fun search(rawQuery: String): Result<List<YouTubeSearchResult>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            return@withContext Result.success(emptyList())
        }

        var lastError: Throwable? = null

        // Tier 1: YouTube InnerTube Search JSON API (fastest & most reliable, no API key required)
        val innerTubeAttempt = runCatching {
            val payload = buildInnerTubeSearchPayload(query)
            val body = executePostJson(
                url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
                jsonBody = payload
            )
            parseInnerTubeSearchJson(body)
        }
        val innerTubeList = innerTubeAttempt.getOrNull()
        if (!innerTubeList.isNullOrEmpty()) {
            return@withContext Result.success(innerTubeList)
        }
        innerTubeAttempt.exceptionOrNull()?.let { lastError = it }

        val encoded = URLEncoder.encode(query, "UTF-8")

        // Tier 2: YouTube Search HTML `ytInitialData` fallback (with SOCS consent cookie)
        val htmlAttempt = runCatching {
            val url = "https://www.youtube.com/results?search_query=$encoded&sp=EgIQAQ%253D%253D"
            val html = executeGet(
                client = httpClient,
                url = url,
                acceptJson = false,
                extraHeaders = mapOf("Cookie" to "SOCS=CAI; CONSENSUS=YES+cb")
            )
            parseYouTubeHtmlInitialData(html)
        }
        val htmlList = htmlAttempt.getOrNull()
        if (!htmlList.isNullOrEmpty()) {
            return@withContext Result.success(htmlList)
        }
        htmlAttempt.exceptionOrNull()?.let { lastError = it }

        // Tier 3: Fast-failing Piped Search API mirrors
        for (baseUrl in PIPED_MIRRORS) {
            val attempt = runCatching {
                val url = "$baseUrl/search?q=$encoded&filter=videos"
                val body = executeGet(client = mirrorClient, url = url, acceptJson = true)
                parsePipedSearchJson(body)
            }
            val list = attempt.getOrNull()
            if (!list.isNullOrEmpty()) {
                return@withContext Result.success(list)
            }
            attempt.exceptionOrNull()?.let { lastError = it }
        }

        // Tier 4: Fast-failing Invidious Search API mirrors
        for (baseUrl in INVIDIOUS_MIRRORS) {
            val attempt = runCatching {
                val url = "$baseUrl/api/v1/search?q=$encoded&type=video"
                val body = executeGet(client = mirrorClient, url = url, acceptJson = true)
                parseInvidiousSearchJson(body)
            }
            val list = attempt.getOrNull()
            if (!list.isNullOrEmpty()) {
                return@withContext Result.success(list)
            }
            attempt.exceptionOrNull()?.let { lastError = it }
        }

        Result.failure(lastError ?: IOException("No YouTube results available right now."))
    }

    private fun executePostJson(url: String, jsonBody: String): String {
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            .header("Accept", "application/json, */*")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", INNERTUBE_CLIENT_VERSION)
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

    private fun executeGet(
        client: OkHttpClient,
        url: String,
        acceptJson: Boolean,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val requestBuilder = Request.Builder()
            .url(url)
            .get()
            .header(
                "User-Agent",
                if (acceptJson) "SoundBox-Android/1.0"
                else "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept", if (acceptJson) "application/json, */*" else "text/html,application/xhtml+xml,*/*")

        extraHeaders.forEach { (k, v) -> requestBuilder.header(k, v) }

        client.newCall(requestBuilder.build()).execute().use { response ->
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
        val QUICK_CATEGORIES = listOf("Myanmar DJ", "Remix", "Club Visuals", "Karaoke")

        private const val INNERTUBE_CLIENT_VERSION = "2.20241126.01.00"

        private val PIPED_MIRRORS = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.r4fo.com",
            "https://api.piped.private.coffee",
            "https://pipedapi.adminforge.de"
        )

        private val INVIDIOUS_MIRRORS = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://iv.ggtyler.dev",
            "https://yewtu.be"
        )

        private val YOUTUBE_URL_PATTERNS = listOf(
            Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/watch\?(?:[^#&\s]*&)*v=([A-Za-z0-9_-]{11})"""),
            Regex("""(?:https?://)?youtu\.be/([A-Za-z0-9_-]{11})"""),
            Regex("""(?:https?://)?(?:www\.|m\.)?youtube\.com/(?:shorts|embed|live)/([A-Za-z0-9_-]{11})"""),
            Regex("""/watch\?(?:[^#&\s]*&)*v=([A-Za-z0-9_-]{11})""")
        )

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        fun fastMirrorClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        internal fun buildInnerTubeSearchPayload(query: String): String {
            val escaped = JSONObject.quote(query)
            return """
                {"context":{"client":{"clientName":"WEB","clientVersion":"$INNERTUBE_CLIENT_VERSION","hl":"en","gl":"US"}},"query":$escaped,"params":"EgIQAQ%3D%3D"}
            """.trimIndent()
        }

        /**
         * Extracts the 11-character YouTube `videoId` from standard `youtube.com/watch?v=...`,
         * `youtu.be/...`, `/shorts/...`, `/embed/...`, or `/live/...` links.
         */
        fun extractYouTubeVideoId(input: String): String? {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return null
            for (pattern in YOUTUBE_URL_PATTERNS) {
                val match = pattern.find(trimmed)
                val id = match?.groupValues?.getOrNull(1)
                if (!id.isNullOrBlank() && id.length == 11) {
                    return id
                }
            }
            return null
        }

        fun buildDefaultThumbnailUrl(videoId: String): String =
            "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        fun formatDurationSeconds(seconds: Long): String {
            if (seconds <= 0L) return "LIVE"
            val hrs = seconds / 3600L
            val mins = (seconds % 3600L) / 60L
            val secs = seconds % 60L
            return if (hrs > 0L) {
                String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
            } else {
                String.format(Locale.US, "%02d:%02d", mins, secs)
            }
        }

        fun parseInnerTubeSearchJson(rawJson: String): List<YouTubeSearchResult> {
            val root = JSONObject(rawJson.trim())
            return parseYouTubeTwoColumnResults(root)
        }

        fun parsePipedSearchJson(rawJson: String): List<YouTubeSearchResult> {
            val root = JSONObject(rawJson.trim())
            val items = root.optJSONArray("items") ?: return emptyList()
            val out = ArrayList<YouTubeSearchResult>(items.length())
            val seenIds = HashSet<String>()

            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val type = obj.optString("type").trim()
                if (type.isNotEmpty() && !type.equals("stream", ignoreCase = true)) continue

                val itemUrl = obj.optString("url").trim()
                val videoId = extractYouTubeVideoId(itemUrl)
                    ?: obj.optString("id").trim().takeIf { it.length == 11 }
                    ?: continue
                if (!seenIds.add(videoId)) continue

                val title = obj.optString("title").trim().ifEmpty { "YouTube Video" }
                val channel = obj.optString("uploaderName").trim().ifEmpty { "YouTube" }
                val durationSec = obj.optLong("duration", -1L)
                val durationText = if (durationSec >= 0L) formatDurationSeconds(durationSec) else ""
                val thumb = obj.optString("thumbnail").trim().ifEmpty { buildDefaultThumbnailUrl(videoId) }
                val views = obj.optLong("views", -1L)
                val viewText = if (views > 0L) formatCompactViews(views) else ""

                out += YouTubeSearchResult(
                    videoId = videoId,
                    title = title,
                    channelName = channel,
                    durationText = durationText,
                    thumbnailUrl = thumb,
                    viewCountText = viewText
                )
            }
            return out
        }

        fun parseInvidiousSearchJson(rawJson: String): List<YouTubeSearchResult> {
            val array = JSONArray(rawJson.trim())
            val out = ArrayList<YouTubeSearchResult>(array.length())
            val seenIds = HashSet<String>()

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val type = obj.optString("type").trim()
                if (type.isNotEmpty() && !type.equals("video", ignoreCase = true)) continue

                val videoId = obj.optString("videoId").trim().takeIf { it.length == 11 } ?: continue
                if (!seenIds.add(videoId)) continue

                val title = obj.optString("title").trim().ifEmpty { "YouTube Video" }
                val channel = obj.optString("author").trim().ifEmpty { "YouTube" }
                val lengthSec = obj.optLong("lengthSeconds", -1L)
                val durationText = if (lengthSec >= 0L) formatDurationSeconds(lengthSec) else ""

                val thumbs = obj.optJSONArray("videoThumbnails")
                var thumbUrl = ""
                if (thumbs != null && thumbs.length() > 0) {
                    for (t in 0 until thumbs.length()) {
                        val tObj = thumbs.optJSONObject(t) ?: continue
                        val candidate = tObj.optString("url").trim()
                        if (candidate.startsWith("http")) {
                            thumbUrl = candidate
                            if (tObj.optString("quality").contains("medium", ignoreCase = true) ||
                                tObj.optString("quality").contains("high", ignoreCase = true)
                            ) {
                                break
                            }
                        }
                    }
                }
                if (thumbUrl.isEmpty()) thumbUrl = buildDefaultThumbnailUrl(videoId)

                val viewText = obj.optString("viewCountText").trim().ifEmpty {
                    val v = obj.optLong("viewCount", -1L)
                    if (v > 0L) formatCompactViews(v) else ""
                }

                out += YouTubeSearchResult(
                    videoId = videoId,
                    title = title,
                    channelName = channel,
                    durationText = durationText,
                    thumbnailUrl = thumbUrl,
                    viewCountText = viewText
                )
            }
            return out
        }

        fun parseYouTubeHtmlInitialData(html: String): List<YouTubeSearchResult> {
            val jsonSlice = extractBalancedYtInitialDataJson(html) ?: return emptyList()
            val root = JSONObject(jsonSlice)
            return parseYouTubeTwoColumnResults(root)
        }

        private fun parseYouTubeTwoColumnResults(root: JSONObject): List<YouTubeSearchResult> {
            val sectionContents = root
                .optJSONObject("contents")
                ?.optJSONObject("twoColumnSearchResultsRenderer")
                ?.optJSONObject("primaryContents")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents")
                ?: return emptyList()

            val out = ArrayList<YouTubeSearchResult>()
            val seenIds = HashSet<String>()

            for (s in 0 until sectionContents.length()) {
                val itemSection = sectionContents.optJSONObject(s)
                    ?.optJSONObject("itemSectionRenderer")
                    ?.optJSONArray("contents")
                    ?: continue

                for (c in 0 until itemSection.length()) {
                    val renderer = itemSection.optJSONObject(c)
                        ?.optJSONObject("videoRenderer")
                        ?: continue

                    val videoId = renderer.optString("videoId").trim().takeIf { it.length == 11 } ?: continue
                    if (!seenIds.add(videoId)) continue

                    val title = readRunsOrSimpleText(renderer.optJSONObject("title")).ifEmpty { "YouTube Video" }
                    val channel = readRunsOrSimpleText(renderer.optJSONObject("ownerText"))
                        .ifEmpty { readRunsOrSimpleText(renderer.optJSONObject("longBylineText")) }
                        .ifEmpty { "YouTube" }
                    val durationText = readRunsOrSimpleText(renderer.optJSONObject("lengthText"))
                        .ifEmpty {
                            val liveText = renderer.optJSONArray("badges")
                                ?.optJSONObject(0)
                                ?.optJSONObject("metadataBadgeRenderer")
                                ?.optString("label")
                                ?.trim()
                                .orEmpty()
                            if (liveText.contains("LIVE", ignoreCase = true)) "LIVE" else ""
                        }
                    val viewText = readRunsOrSimpleText(renderer.optJSONObject("shortViewCountText"))

                    val thumbs = renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    var thumbUrl = ""
                    if (thumbs != null && thumbs.length() > 0) {
                        thumbUrl = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty().trim()
                    }
                    if (thumbUrl.startsWith("//")) thumbUrl = "https:$thumbUrl"
                    if (!thumbUrl.startsWith("http")) thumbUrl = buildDefaultThumbnailUrl(videoId)

                    out += YouTubeSearchResult(
                        videoId = videoId,
                        title = title,
                        channelName = channel,
                        durationText = durationText,
                        thumbnailUrl = thumbUrl,
                        viewCountText = viewText
                    )
                }
            }
            return out
        }

        internal fun extractBalancedYtInitialDataJson(html: String): String? {
            val markers = listOf(
                "var ytInitialData =",
                "window[\"ytInitialData\"] =",
                "ytInitialData ="
            )
            var braceStart = -1
            for (marker in markers) {
                val idx = html.indexOf(marker)
                if (idx >= 0) {
                    val found = html.indexOf('{', idx + marker.length)
                    if (found >= 0) {
                        braceStart = found
                        break
                    }
                }
            }
            if (braceStart < 0) return null

            var depth = 0
            var inString = false
            var escaped = false
            for (i in braceStart until html.length) {
                val ch = html[i]
                if (inString) {
                    if (escaped) {
                        escaped = false
                    } else if (ch == '\\') {
                        escaped = true
                    } else if (ch == '"') {
                        inString = false
                    }
                } else {
                    when (ch) {
                        '"' -> inString = true
                        '{' -> depth++
                        '}' -> {
                            depth--
                            if (depth == 0) {
                                return html.substring(braceStart, i + 1)
                            }
                        }
                    }
                }
            }
            return null
        }

        private fun readRunsOrSimpleText(obj: JSONObject?): String {
            if (obj == null) return ""
            val simple = obj.optString("simpleText").trim()
            if (simple.isNotEmpty()) return simple
            val runs = obj.optJSONArray("runs") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until runs.length()) {
                val part = runs.optJSONObject(i)?.optString("text").orEmpty()
                sb.append(part)
            }
            return sb.toString().trim()
        }

        private fun formatCompactViews(views: Long): String {
            return when {
                views >= 1_000_000_000L -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
                views >= 1_000_000L -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
                views >= 1_000L -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
                else -> "$views views"
            }
        }
    }
}
