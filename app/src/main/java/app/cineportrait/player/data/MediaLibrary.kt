package app.cineportrait.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import app.cineportrait.player.library.MediaProbeInfo
import app.cineportrait.player.player.PreflightResult

/** How a video is sorted into the tabs. [VideoItem.classificationOverride] always wins. */
enum class Classification { MOVIE, REEL, OTHER }

/** Where the library entry came from. Imported/copied entries are stored by the app. */
enum class VideoSource { SCANNED, IMPORTED, COPIED }

data class VideoItem(
    val id: Long,
    val uri: Uri,
    val title: String,
    val folderId: Long,
    val folderName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    /** Stable identity used for overrides. Defaults to the URI for compatibility. */
    val key: String = uri.toString(),
    val source: VideoSource = VideoSource.SCANNED,
    /** False when a referenced file has been moved or deleted. Never playable then. */
    val available: Boolean = true,
    val classificationOverride: Classification? = null,
    val probe: MediaProbeInfo? = null,
    val preflight: PreflightResult? = null,
) {
    val classification: Classification
        get() = classificationOverride ?: MediaLibrary.classify(
            width = width,
            height = height,
            durationMs = durationMs,
            folderName = folderName,
            title = title,
            source = source,
        )

    val resolutionLabel: String
        get() = when {
            maxOf(width, height) >= 3840 -> "4K"
            maxOf(width, height) >= 1920 -> "1080p"
            maxOf(width, height) >= 1280 -> "720p"
            minOf(width, height) > 0 -> "${minOf(width, height)}p"
            else -> "SD"
        }

    val isReferenced: Boolean get() = source != VideoSource.SCANNED

    companion object {
        const val LONG_CLIP_MS = 120_000L
    }
}

data class FolderItem(
    val id: Long,
    val name: String,
    val videos: List<VideoItem>,
) {
    val totalSizeBytes: Long get() = videos.sumOf { it.sizeBytes }
    val thumbnailVideo: VideoItem? get() = videos.firstOrNull { it.available }
}

object MediaLibrary {

    /** Longer download-hint clips can still be Reels; ordinary camera clips cannot. */
    const val DOWNLOAD_REEL_MAX_MS = 600_000L

    /**
     * Skill rules: landscape + long -> Movies; portrait + short -> Reels; anything else
     * -> Folders/All. Known download folders hint Reels; camera folders do not.
     * Kept free of Android types so it can be unit-tested.
     */
    fun classify(
        width: Int,
        height: Int,
        durationMs: Long,
        folderName: String,
        title: String,
        source: VideoSource,
    ): Classification {
        val folder = folderName.lowercase()
        val name = title.lowercase()
        val cameraLike = folder.contains("camera") || folder.contains("dcim") ||
            Regex("^(img|vid)_\\d+").containsMatchIn(name)
        val downloadHint = listOf("instagram", "tiktok", "facebook")
            .any { folder.contains(it) || name.contains(it) }
        val portrait = height > width && width > 0
        val landscape = width > height && height > 0

        return when {
            cameraLike && source == VideoSource.SCANNED && !downloadHint -> Classification.OTHER
            portrait && durationMs in 1..DOWNLOAD_REEL_MAX_MS &&
                (downloadHint || source != VideoSource.SCANNED) -> Classification.REEL
            portrait && durationMs in 1..VideoItem.LONG_CLIP_MS -> Classification.REEL
            landscape && durationMs >= VideoItem.LONG_CLIP_MS -> Classification.MOVIE
            else -> Classification.OTHER
        }
    }

    /** User override always wins; kept separate so the rule is testable. */
    fun resolve(override: Classification?, classify: () -> Classification): Classification =
        override ?: classify()

    /** Negative folder ids cannot collide with MediaStore bucket ids. */
    fun folderIdFor(name: String): Long =
        -1L - kotlin.math.abs(name.lowercase().hashCode().toLong())

    /**
     * Scans device video media and groups it by folder. Only folders that contain
     * at least one video can appear, because folders are built from found videos.
     */
    fun scan(context: Context): List<VideoItem> {
        val collection: Uri =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
        val usesRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val pathColumn = if (usesRelativePath) MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            pathColumn,
        )
        val out = mutableListOf<VideoItem>()
        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val pathCol = cursor.getColumnIndexOrThrow(pathColumn)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val bucketId = cursor.getLong(bucketIdCol)
                    val rawName = cursor.getString(nameCol) ?: "Video"
                    val title = rawName.substringBeforeLast('.')
                    val rawPath = cursor.getString(pathCol).orEmpty()
                    val folderName = if (usesRelativePath) {
                        rawPath.trim('/').ifBlank {
                            cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Videos"
                        }
                    } else {
                        val parent = rawPath.substringBeforeLast('/', "")
                        val relative = parent
                            .removePrefix("/storage/emulated/0/")
                            .removePrefix("/storage/")
                            .removePrefix("/sdcard/")
                            .removePrefix("mnt/shared/")
                            .trim('/')
                        relative.ifBlank {
                            cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Videos"
                        }
                    }
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val keyPath = rawPath.ifBlank { rawName }
                    out += VideoItem(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id),
                        title = title.ifBlank { rawName },
                        folderId = bucketId,
                        folderName = folderName,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        width = cursor.getInt(widthCol),
                        height = cursor.getInt(heightCol),
                        sizeBytes = size,
                        key = "scan:$keyPath:$rawName:$size",
                        source = VideoSource.SCANNED,
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return out
    }

    /** Folders that contain videos, sorted by name. */
    fun folders(videos: List<VideoItem>): List<FolderItem> =
        videos.groupBy { it.folderId }
            .map { (id, items) -> FolderItem(id, items.first().folderName, items) }
            .sortedBy { it.name.lowercase() }
}
