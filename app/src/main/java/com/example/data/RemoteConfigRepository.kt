package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

private val Context.remoteConfigDataStore by preferencesDataStore(name = "soundbox_remote_config_prefs")

data class RemoteAppStatus(
    val isMaintenance: Boolean = false,
    val maintenanceTitle: String = "App ခေတ္တပိတ်ထားပါသည်",
    val maintenanceMessage: String = "စနစ်ပိုင်းဆိုင်ရာ ပြုပြင်မွမ်းမံမှုများ ပြုလုပ်နေပါသဖြင့် ခေတ္တစောင့်ဆိုင်းပေးပါ။",
    val contactUrl: String = RemoteConfigRepository.DEFAULT_CONTACT_URL
)

data class RemoteAppUpdate(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val forceUpdate: Boolean = false,
    val updateTitle: String = "ဗားရှင်းအသစ် ထွက်ရှိပါပြီ",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val directApkUrl: String = ""
) {
    val preferredInstallUrl: String
        get() = directApkUrl.trim().ifBlank { downloadUrl.trim() }

    val hasDirectApkDownload: Boolean
        get() {
            val direct = directApkUrl.trim()
            if (direct.startsWith("https://", ignoreCase = true) ||
                direct.startsWith("http://", ignoreCase = true)
            ) {
                return true
            }
            val fallback = downloadUrl.trim()
            return fallback.substringBefore('?').endsWith(".apk", ignoreCase = true)
        }
}

data class RemoteAppConfig(
    val appStatus: RemoteAppStatus = RemoteAppStatus(),
    val appUpdate: RemoteAppUpdate = RemoteAppUpdate()
)

enum class ContactPlatform {
    TELEGRAM_DIRECT,
    TELEGRAM_OFFICIAL_CHANNEL,
    SOUNDBOX_CHANNEL,
    TIKTOK_NOVANEX_TECH,
    TIKTOK_NOVANEX_2
}

data class ContactLinkItem(
    val platform: ContactPlatform,
    val titleRes: Int,
    val subtitleRes: Int,
    val url: String
)

/**
 * Fetches and caches SoundBox's remote GitHub Raw JSON configuration with strict
 * cache-busting so Maintenance Lock / Kill-Switch and App Update checks apply immediately,
 * while degrading gracefully when offline.
 */
class RemoteConfigRepository(private val appContext: Context) {

    private object Keys {
        val cachedConfigJson = stringPreferencesKey("cached_remote_config_json")
    }

    suspend fun fetchRemoteConfig(): Result<RemoteAppConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheBustedUrl = "$CONFIG_URL?t=${System.currentTimeMillis()}"
            val rawJson = openNoCacheConnection(cacheBustedUrl).useAndDisconnect { conn ->
                conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            }
            val parsed = parseConfigJson(rawJson)
            saveCachedConfigJson(rawJson)
            parsed
        }
    }

    suspend fun loadCachedConfig(): RemoteAppConfig? = withContext(Dispatchers.IO) {
        val raw = runCatching {
            appContext.remoteConfigDataStore.data.first()[Keys.cachedConfigJson]
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return@withContext null
        runCatching { parseConfigJson(raw) }.getOrNull()
    }

    private suspend fun saveCachedConfigJson(rawJson: String) {
        runCatching {
            appContext.remoteConfigDataStore.edit { prefs ->
                prefs[Keys.cachedConfigJson] = rawJson
            }
        }
    }

    companion object {
        const val CONFIG_URL =
            "https://raw.githubusercontent.com/ChitLay118/SoundBox-Music-Data/refs/heads/main/soundboxappconfig.json"
        const val DEFAULT_CONTACT_URL = "https://t.me/waiyanfelix"

        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 6

        val CONTACT_LINKS = listOf(
            ContactLinkItem(
                platform = ContactPlatform.TELEGRAM_DIRECT,
                titleRes = com.example.R.string.contact_telegram_direct,
                subtitleRes = com.example.R.string.contact_telegram_direct_sub,
                url = "https://t.me/waiyanfelix"
            ),
            ContactLinkItem(
                platform = ContactPlatform.TELEGRAM_OFFICIAL_CHANNEL,
                titleRes = com.example.R.string.contact_telegram_official,
                subtitleRes = com.example.R.string.contact_telegram_official_sub,
                url = "https://t.me/+-EuNt7sR9hdkYWJl"
            ),
            ContactLinkItem(
                platform = ContactPlatform.SOUNDBOX_CHANNEL,
                titleRes = com.example.R.string.contact_soundbox_channel,
                subtitleRes = com.example.R.string.contact_soundbox_channel_sub,
                url = "https://t.me/novanexsoundbox"
            ),
            ContactLinkItem(
                platform = ContactPlatform.TIKTOK_NOVANEX_TECH,
                titleRes = com.example.R.string.contact_tiktok_tech,
                subtitleRes = com.example.R.string.contact_tiktok_tech_sub,
                url = "https://www.tiktok.com/@novanextech?_r=1&_t=ZS-9CAUkhnVVxs"
            ),
            ContactLinkItem(
                platform = ContactPlatform.TIKTOK_NOVANEX_2,
                titleRes = com.example.R.string.contact_tiktok_2,
                subtitleRes = com.example.R.string.contact_tiktok_2_sub,
                url = "https://www.tiktok.com/@novanex2.0?_r=1&_t=ZS-9CAUmonhUwA"
            )
        )

        fun parseConfigJson(rawJson: String): RemoteAppConfig {
            val root = JSONObject(rawJson.trim())
            val statusObj = root.optJSONObject("app_status")
            val updateObj = root.optJSONObject("app_update")

            val appStatus = if (statusObj != null) {
                RemoteAppStatus(
                    isMaintenance = statusObj.optBoolean("is_maintenance", false),
                    maintenanceTitle = statusObj.optString("maintenance_title")
                        .trim()
                        .ifEmpty { "App ခေတ္တပိတ်ထားပါသည်" },
                    maintenanceMessage = statusObj.optString("maintenance_message")
                        .trim()
                        .ifEmpty { "စနစ်ပိုင်းဆိုင်ရာ ပြုပြင်မွမ်းမံမှုများ ပြုလုပ်နေပါသဖြင့် ခေတ္တစောင့်ဆိုင်းပေးပါ။" },
                    contactUrl = sanitizeUrl(statusObj.optString("contact_url"))
                        .ifEmpty { DEFAULT_CONTACT_URL }
                )
            } else {
                RemoteAppStatus()
            }

            val appUpdate = if (updateObj != null) {
                RemoteAppUpdate(
                    latestVersionCode = updateObj.optInt("latest_version_code", 1),
                    latestVersionName = updateObj.optString("latest_version_name")
                        .trim()
                        .ifEmpty { "1.0.0" },
                    forceUpdate = updateObj.optBoolean("force_update", false),
                    updateTitle = updateObj.optString("update_title")
                        .trim()
                        .ifEmpty { "ဗားရှင်းအသစ် ထွက်ရှိပါပြီ" },
                    releaseNotes = updateObj.optString("release_notes").trim(),
                    downloadUrl = sanitizeUrl(updateObj.optString("download_url")),
                    directApkUrl = sanitizeUrl(updateObj.optString("direct_apk_url"))
                )
            } else {
                RemoteAppUpdate()
            }

            return RemoteAppConfig(appStatus = appStatus, appUpdate = appUpdate)
        }

        internal fun sanitizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            // Handle accidental markdown-wrapped URLs cleanly if any appear in JSON
            val mdLinkMatch = Regex("""\[[^]]*]\((https?://[^)]+)\)""").find(trimmed)
            return mdLinkMatch?.groupValues?.getOrNull(1)?.trim() ?: trimmed
        }

        private fun openNoCacheConnection(initialUrl: String): HttpURLConnection {
            var currentUrl = initialUrl
            var hops = 0
            while (hops < MAX_REDIRECTS) {
                val url = URL(currentUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    useCaches = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                    setRequestProperty("Pragma", "no-cache")
                    setRequestProperty("Expires", "0")
                    setRequestProperty("User-Agent", "SoundBox-Android/1.0")
                    setRequestProperty("Accept", "application/json")
                }
                conn.connect()
                val code = conn.responseCode
                if (code in 200..299) return conn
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
                val msg = conn.responseMessage ?: "HTTP $code"
                conn.disconnect()
                throw IOException("HTTP $code: $msg")
            }
            throw IOException("Too many HTTP redirects fetching remote config.")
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
