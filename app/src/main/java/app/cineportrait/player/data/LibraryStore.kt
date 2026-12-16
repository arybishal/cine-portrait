package app.cineportrait.player.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** A reference or app-owned copy the user explicitly added to the library. */
data class ImportedEntry(
    val key: String,
    val uri: Uri,
    val title: String,
    val fileName: String,
    val folderName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val source: VideoSource,
) {
    fun toVideoItem(available: Boolean): VideoItem = VideoItem(
        id = -1L,
        uri = uri,
        title = title,
        folderId = MediaLibrary.folderIdFor(folderName),
        folderName = folderName,
        durationMs = durationMs,
        width = width,
        height = height,
        sizeBytes = sizeBytes,
        key = key,
        source = source,
        available = available,
    )
}

/**
 * Local library state: imported references (never copied by default), classification
 * overrides, and availability checks for referenced files. SharedPreferences + JSON
 * keep this phase dependency-free on low-end phones.
 */
class LibraryStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("cine_portrait_library", Context.MODE_PRIVATE)

    /** Overrides are stored per stable item key and always beat the heuristic. */
    fun overrides(): Map<String, Classification> {
        val result = mutableMapOf<String, Classification>()
        prefs.all.forEach { (storedKey, value) ->
            if (storedKey.startsWith(KEY_OVERRIDE) && value is String) {
                runCatching { Classification.valueOf(value) }
                    .getOrNull()
                    ?.let { result[storedKey.removePrefix(KEY_OVERRIDE)] = it }
            }
        }
        return result
    }

    fun overrideFor(key: String): Classification? =
        prefs.getString(KEY_OVERRIDE + key, null)?.let { runCatching { Classification.valueOf(it) }.getOrNull() }

    fun setOverride(key: String, classification: Classification?) {
        prefs.edit().let { editor ->
            if (classification == null) editor.remove(KEY_OVERRIDE + key)
            else editor.putString(KEY_OVERRIDE + key, classification.name)
            editor.apply()
        }
    }

    /** Imported items, with a fresh honest availability check for every reference. */
    fun imported(): List<VideoItem> = entries().map { entry ->
        entry.toVideoItem(available = isReadable(appContext, entry.uri))
    }

    fun add(entry: ImportedEntry) {
        save(entries().filterNot { it.key == entry.key } + entry)
    }

    fun remove(key: String) = save(entries().filterNot { it.key == key })

    /** Points an existing entry at a new file, keeping its key (and override/resume). */
    fun rebind(context: Context, key: String, newUri: Uri) {
        val old = entries().firstOrNull { it.key == key } ?: return
        val probed = probe(context, newUri)
        save(
            entries().map { entry ->
                if (entry.key == key) {
                    probed.copy(
                        key = key,
                        folderName = entry.folderName,
                        source = entry.source,
                    )
                } else entry
            }
        )
    }

    /** Probes an SAF/file URI without reading the whole file (metadata only). */
    fun probe(context: Context, uri: Uri): ImportedEntry {
        val resolver = context.contentResolver
        var fileName = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "video.mp4" }
        var size = 0L
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex >= 0) fileName = cursor.getString(nameIndex) ?: fileName
                        if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
                    }
                }
        } catch (_: Exception) {
            // The name from the URI is still usable.
        }

        var duration = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        } catch (_: Exception) {
            // Unknown metadata is shown as SD / 0:00 rather than guessed.
        } finally {
            @Suppress("FullyInitializedCheckRequired")
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val title = fileName.substringBeforeLast('.').ifBlank { fileName }
        val folderName = folderFromUri(uri)
        val source = if (uri.scheme == "file") VideoSource.COPIED else VideoSource.IMPORTED
        val key = "${source.name.lowercase()}:$uri"
        return ImportedEntry(
            key = key,
            uri = uri,
            title = title,
            fileName = fileName,
            folderName = folderName,
            durationMs = duration.coerceAtLeast(0L),
            width = width.coerceAtLeast(0),
            height = height.coerceAtLeast(0),
            sizeBytes = size.coerceAtLeast(0L),
            source = source,
        )
    }

    /**
     * EXPLICIT user action only. Copies bytes into app-owned external storage and
     * returns a file URI. Never called by the default import path.
     */
    @Throws(IOException::class)
    fun copyIntoApp(context: Context, entry: ImportedEntry): Uri {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        val safeName = entry.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "video.mp4" }
        var target = File(directory, safeName)
        if (target.exists()) {
            target = File(directory, "${safeName.substringBeforeLast('.', safeName)}_${System.currentTimeMillis()}.${safeName.substringAfterLast('.', "mp4")}")
        }
        val input = context.contentResolver.openInputStream(entry.uri)
            ?: throw IOException("Source file could not be opened")
        input.use { source ->
            FileOutputStream(target).use { output ->
                source.copyTo(output, 64 * 1024)
            }
        }
        return Uri.fromFile(target)
    }

    fun takeDurablePermission(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        true
    } catch (_: SecurityException) {
        false
    }

    /** True only when the file can actually be opened now. */
    fun isReadable(context: Context, uri: Uri): Boolean {
        if (uri.scheme == "file") {
            val path = uri.path ?: return false
            return File(path).exists()
        }
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun folderFromUri(uri: Uri): String {
        val segment = Uri.decode(uri.lastPathSegment.orEmpty())
        val afterVolume = segment.substringAfter(':', segment)
        val parent = afterVolume.substringBeforeLast('/', "")
        return parent.trim('/').substringAfterLast('/').ifBlank { "Imported" }
    }

    private fun entries(): List<ImportedEntry> {
        val raw = prefs.getString(KEY_IMPORTED, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.getJSONObject(index)
                try {
                    ImportedEntry(
                        key = obj.getString("key"),
                        uri = Uri.parse(obj.getString("uri")),
                        title = obj.optString("title", "Video"),
                        fileName = obj.optString("fileName", "video.mp4"),
                        folderName = obj.optString("folderName", "Imported"),
                        durationMs = obj.optLong("durationMs", 0L),
                        width = obj.optInt("width", 0),
                        height = obj.optInt("height", 0),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        source = runCatching { VideoSource.valueOf(obj.optString("source", "IMPORTED")) }
                            .getOrDefault(VideoSource.IMPORTED),
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun save(entries: List<ImportedEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("key", entry.key)
                    .put("uri", entry.uri.toString())
                    .put("title", entry.title)
                    .put("fileName", entry.fileName)
                    .put("folderName", entry.folderName)
                    .put("durationMs", entry.durationMs)
                    .put("width", entry.width)
                    .put("height", entry.height)
                    .put("sizeBytes", entry.sizeBytes)
                    .put("source", entry.source.name),
            )
        }
        prefs.edit().putString(KEY_IMPORTED, array.toString()).apply()
    }

    private companion object {
        const val KEY_IMPORTED = "imported_videos"
        const val KEY_OVERRIDE = "override_"
    }
}
