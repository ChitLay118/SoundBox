package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.SavedScreenItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

/**
 * Persists user-imported HTML screen files inside internal app storage (`filesDir/screens/`)
 * with sequential automatic labels (`Screen 1`, `Screen 2`, `Screen 3`, ...).
 */
class SavedScreenRepository(private val appContext: Context) {

    private val mutex = Mutex()
    private val screensDir: File
        get() = File(appContext.filesDir, SCREENS_DIR_NAME).apply { if (!exists()) mkdirs() }
    private val indexFile: File
        get() = File(screensDir, INDEX_FILE_NAME)

    suspend fun loadScreens(): List<SavedScreenItem> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readIndexLocked().items
        }
    }

    suspend fun addScreenFromUri(uri: Uri): Result<SavedScreenItem> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val originalName = queryDisplayName(uri)
                    ?.trim()
                    ?.ifBlank { "page.html" }
                    ?: "page.html"

                val mimeType = appContext.contentResolver.getType(uri)
                    .orEmpty()
                    .lowercase(Locale.US)
                val ext = originalName.substringAfterLast('.', "").lowercase(Locale.US)
                val isHtmlCandidate = mimeType.contains("html") ||
                    ext == "html" ||
                    ext == "htm" ||
                    ext == "xhtml" ||
                    mimeType == "text/plain" ||
                    mimeType.isBlank() ||
                    mimeType == "application/octet-stream"
                require(isHtmlCandidate) { "Please select an HTML (.html or .htm) file." }

                val bytes = readUriBytesBounded(uri, MAX_HTML_BYTES)
                require(bytes.isNotEmpty()) { "The selected HTML file is empty." }
                require(!containsBinaryNullByte(bytes)) { "The selected file is not a readable HTML document." }

                val state = readIndexLocked()
                val nextNumber = nextSequentialNumber(
                    existingNumbers = state.items.map { it.screenNumber },
                    storedCounter = state.nextCounter
                )
                val id = UUID.randomUUID().toString()
                val storedFileName = "screen_${nextNumber}_${id.take(8)}.html"
                val destination = resolveConfinedFile(storedFileName)
                    ?: error("Unable to prepare internal storage path.")

                destination.writeBytes(bytes)

                val item = SavedScreenItem(
                    id = id,
                    screenNumber = nextNumber,
                    label = formatScreenLabel(nextNumber),
                    originalFileName = originalName,
                    storedFileName = storedFileName,
                    addedAtMillis = System.currentTimeMillis()
                )
                val updatedItems = (state.items + item).sortedBy { it.screenNumber }
                writeIndexLocked(IndexState(nextCounter = nextNumber + 1, items = updatedItems))
                item
            }
        }
    }

    suspend fun readScreenHtml(item: SavedScreenItem): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = resolveConfinedFile(item.storedFileName) ?: return@withLock null
            if (!file.isFile) return@withLock null
            runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull()
        }
    }

    suspend fun deleteScreen(id: String): List<SavedScreenItem> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val state = readIndexLocked()
            val target = state.items.firstOrNull { it.id == id }
            if (target != null) {
                resolveConfinedFile(target.storedFileName)?.delete()
            }
            val remaining = state.items.filterNot { it.id == id }
            val nextCounter = if (remaining.isEmpty()) 1 else state.nextCounter
            writeIndexLocked(IndexState(nextCounter = nextCounter, items = remaining))
            remaining
        }
    }

    fun screensRootCanonicalPath(): String = screensDir.canonicalPath

    private fun resolveConfinedFile(storedFileName: String): File? {
        if (storedFileName.isBlank() ||
            storedFileName.contains('/') ||
            storedFileName.contains('\\') ||
            storedFileName.contains("..")
        ) {
            return null
        }
        val rootCanonical = screensDir.canonicalPath
        val candidate = File(screensDir, storedFileName)
        val candidateCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (candidateCanonical.startsWith(rootCanonical + File.separator)) {
            candidate
        } else {
            null
        }
    }

    private fun readIndexLocked(): IndexState {
        val file = indexFile
        if (!file.isFile) return IndexState(nextCounter = 1, items = emptyList())
        return runCatching {
            val root = JSONObject(file.readText(StandardCharsets.UTF_8))
            val storedCounter = root.optInt("nextCounter", 1).coerceAtLeast(1)
            val array = root.optJSONArray("screens") ?: JSONArray()
            val items = mutableListOf<SavedScreenItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val stored = obj.optString("storedFileName").trim()
                val number = obj.optInt("screenNumber", i + 1).coerceAtLeast(1)
                if (id.isBlank() || stored.isBlank()) continue
                val confined = resolveConfinedFile(stored)
                if (confined == null || !confined.isFile) continue
                items += SavedScreenItem(
                    id = id,
                    screenNumber = number,
                    label = obj.optString("label").ifBlank { formatScreenLabel(number) },
                    originalFileName = obj.optString("originalFileName").ifBlank { stored },
                    storedFileName = stored,
                    addedAtMillis = obj.optLong("addedAtMillis", 0L)
                )
            }
            items.sortBy { it.screenNumber }
            val adjustedCounter = if (items.isEmpty()) 1 else maxOf(storedCounter, items.maxOf { it.screenNumber } + 1)
            IndexState(nextCounter = adjustedCounter, items = items)
        }.getOrElse {
            IndexState(nextCounter = 1, items = emptyList())
        }
    }

    private fun writeIndexLocked(state: IndexState) {
        val array = JSONArray()
        for (item in state.items) {
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("screenNumber", item.screenNumber)
                    put("label", item.label)
                    put("originalFileName", item.originalFileName)
                    put("storedFileName", item.storedFileName)
                    put("addedAtMillis", item.addedAtMillis)
                }
            )
        }
        val payload = JSONObject().apply {
            put("nextCounter", state.nextCounter)
            put("screens", array)
        }.toString()

        val temp = File(screensDir, "$INDEX_FILE_NAME.tmp")
        temp.writeText(payload, StandardCharsets.UTF_8)
        if (!temp.renameTo(indexFile)) {
            indexFile.writeText(payload, StandardCharsets.UTF_8)
            temp.delete()
        }
    }

    private fun readUriBytesBounded(uri: Uri, maxBytes: Int): ByteArray {
        val stream = appContext.contentResolver.openInputStream(uri)
            ?: error("Could not open the selected file.")
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                require(total <= maxBytes) { "HTML file exceeds the 15 MB size limit." }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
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

    private data class IndexState(
        val nextCounter: Int,
        val items: List<SavedScreenItem>
    )

    companion object {
        const val SCREENS_DIR_NAME = "screens"
        private const val INDEX_FILE_NAME = "screens_index.json"
        private const val MAX_HTML_BYTES = 15 * 1024 * 1024

        fun nextSequentialNumber(existingNumbers: Collection<Int>, storedCounter: Int): Int {
            if (existingNumbers.isEmpty()) return 1
            val maxExisting = existingNumbers.maxOrNull() ?: 0
            return maxOf(storedCounter.coerceAtLeast(1), maxExisting + 1)
        }

        fun formatScreenLabel(number: Int): String = "Screen $number"

        internal fun containsBinaryNullByte(bytes: ByteArray): Boolean {
            val sampleLen = minOf(bytes.size, 4096)
            for (i in 0 until sampleLen) {
                if (bytes[i] == 0.toByte()) return true
            }
            return false
        }
    }
}
