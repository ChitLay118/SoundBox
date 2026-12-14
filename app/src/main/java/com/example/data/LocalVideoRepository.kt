package com.example.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.LocalVideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

/**
 * Queries device video files from [MediaStore.Video.Media.EXTERNAL_CONTENT_URI] and resolves
 * zero-permission Android Photo Picker / SAF selected video URIs into [LocalVideoItem] entries.
 */
class LocalVideoRepository(private val appContext: Context) {

    suspend fun scanDeviceVideos(): List<LocalVideoItem> = withContext(Dispatchers.IO) {
        val collection: Uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC, ${MediaStore.Video.Media.TITLE} COLLATE NOCASE ASC"

        val results = mutableListOf<LocalVideoItem>()
        runCatching {
            appContext.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(displayCol).orEmpty()
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty().lowercase(Locale.US) else ""
                    if (mime.isNotBlank() && !mime.startsWith("video/")) continue

                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    if (sizeBytes == 0L) continue
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val fallback = displayName.substringBeforeLast('.').trim()
                    val cleanTitle = rawTitle.ifBlank { fallback }.ifBlank { "Video $id" }

                    val w = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0
                    val h = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0
                    val resolution = if (w > 0 && h > 0) "${w}x${h}" else ""

                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    results += LocalVideoItem(
                        id = id,
                        title = cleanTitle,
                        uriString = contentUri,
                        durationMs = durationMs,
                        sizeBytes = sizeBytes,
                        resolutionLabel = resolution
                    )
                }
            }
        }
        results
    }

    suspend fun resolvePickedVideo(uri: Uri): LocalVideoItem? = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val (displayName, queriedSize) = queryDisplayMeta(uri)
        var title = displayName.substringBeforeLast('.').trim()
        var durationMs = 0L
        var width = 0
        var height = 0

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(appContext, uri)
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
            val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val metaWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            val metaHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            if (!metaTitle.isNullOrBlank()) title = metaTitle
            if (metaDuration != null && metaDuration > 0L) durationMs = metaDuration
            if (metaWidth != null && metaWidth > 0) width = metaWidth
            if (metaHeight != null && metaHeight > 0) height = metaHeight
        }.also {
            runCatching { retriever.release() }
        }

        val uriString = uri.toString()
        if (title.isBlank()) {
            title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?.ifBlank { "Selected Video" } ?: "Selected Video"
        }
        val resolution = if (width > 0 && height > 0) "${width}x${height}" else ""

        LocalVideoItem(
            id = -abs(uriString.hashCode().toLong()).coerceAtLeast(1L),
            title = title,
            uriString = uriString,
            durationMs = durationMs,
            sizeBytes = queriedSize,
            resolutionLabel = resolution
        )
    }

    private fun queryDisplayMeta(uri: Uri): Pair<String, Long> {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx).coerceAtLeast(0L) else 0L
                    name to size
                } else {
                    "" to 0L
                }
            } ?: ("" to 0L)
        }.getOrDefault("" to 0L)
    }
}
