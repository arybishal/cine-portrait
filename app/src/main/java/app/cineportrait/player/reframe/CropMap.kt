package app.cineportrait.player.reframe

import android.content.Context
import java.io.File
import java.security.MessageDigest

/** One point on a movie's crop path. */
data class CropMapEntry(
    val tMs: Long,
    val x: Float,
    val y: Float,
    val zoom: Float,
    val sceneCut: Boolean,
)

/** Text format for a per-movie crop map. Pure Kotlin so it is unit-testable. */
object CropMapCodec {
    const val HEADER = "CINE_CROPMAP v1"

    /**
     * Seek-back and watchdog recoveries can append samples for the same time range twice.
     * Sort by timestamp and keep the newest sample for each timestamp so replay
     * interpolation always sees a monotonic path.
     */
    fun normalize(entries: List<CropMapEntry>): List<CropMapEntry> {
        if (entries.size < 2) return entries
        val byTime = LinkedHashMap<Long, CropMapEntry>(entries.size)
        entries.forEach { byTime[it.tMs] = it }
        return byTime.values.sortedBy { it.tMs }
    }

    fun encode(entries: List<CropMapEntry>, signature: String, intervalMs: Long): String {
        val path = normalize(entries)
        return buildString {
            append(HEADER).append('\n')
            append("sig=").append(signature).append('\n')
            append("interval=").append(intervalMs).append('\n')
            path.forEach { e ->
                append(e.tMs).append(',')
                append(e.x).append(',')
                append(e.y).append(',')
                append(e.zoom).append(',')
                append(if (e.sceneCut) 'c' else 'l').append('\n')
            }
        }
    }

    /** Returns null when the map is for another file version (stale after the file changed). */
    fun decode(text: String, signature: String): List<CropMapEntry>? {
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.size < 3 || lines[0] != HEADER) return null
        if (lines[1] != "sig=$signature") return null
        if (!lines[2].startsWith("interval=")) return null
        val out = ArrayList<CropMapEntry>(lines.size - 3)
        for (i in 3 until lines.size) {
            val p = lines[i].split(',')
            if (p.size != 5) return null
            val t = p[0].toLongOrNull() ?: return null
            val x = p[1].toFloatOrNull() ?: return null
            val y = p[2].toFloatOrNull() ?: return null
            val z = p[3].toFloatOrNull() ?: return null
            val cut = when (p[4]) {
                "c" -> true
                "l" -> false
                else -> return null
            }
            out += CropMapEntry(t, x, y, z, cut)
        }
        return normalize(out)
    }

    fun intervalMs(entries: List<CropMapEntry>): Long {
        if (entries.size < 2) return 250L
        val diffs = entries.zipWithNext { a, b -> b.tMs - a.tMs }.filter { it in 50..2000L }
        return diffs.sorted().let { if (it.isEmpty()) 250L else it[it.size / 2] }
    }

    /** Linear interpolation of the stored crop pose at [tMs]. Replay uses no detection. */
    fun poseAt(entries: List<CropMapEntry>, tMs: Long): CropPose? {
        if (entries.isEmpty()) return null
        val path = if (entries.size > 1 && (1 until entries.size).any { entries[it].tMs < entries[it - 1].tMs }) {
            normalize(entries)
        } else {
            entries
        }
        if (tMs <= path.first().tMs) {
            return CropPose(path.first().x, path.first().y, path.first().zoom)
        }
        val last = path.last()
        if (tMs >= last.tMs) return CropPose(last.x, last.y, last.zoom)
        var lo = 0
        var hi = path.size - 1
        while (hi - lo > 1) {
            val mid = (lo + hi) / 2
            if (path[mid].tMs <= tMs) lo = mid else hi = mid
        }
        val a = path[lo]
        val b = path[hi]
        // A scene cut marks the start of a new shot: never interpolate across it,
        // hold the previous shot's framing until the cut sample, then snap.
        if (b.sceneCut && tMs < b.tMs) {
            return CropPose(a.x, a.y, a.zoom)
        }
        val span = (b.tMs - a.tMs).coerceAtLeast(1L)
        val f = ((tMs - a.tMs).toFloat() / span).coerceIn(0f, 1f)
        return CropPose(
            x = a.x + (b.x - a.x) * f,
            y = a.y + (b.y - a.y) * f,
            zoom = a.zoom + (b.zoom - a.zoom) * f,
        )
    }
}

/** Local crop-map cache, one small text file per movie. */
class CropMapStore(context: Context) {

    private val dir = File(context.applicationContext.filesDir, "crop_maps")

    fun signatureFor(sizeBytes: Long, durationMs: Long): String = "${sizeBytes}:${durationMs}"

    fun load(key: String, signature: String): List<CropMapEntry>? {
        val file = fileFor(key)
        if (!file.exists()) return null
        val entries = runCatching {
            CropMapCodec.decode(file.readText(), signature)
        }.getOrNull() ?: return null
        if (entries.isEmpty()) return null
        return entries
    }

    fun save(key: String, signature: String, entries: List<CropMapEntry>) {
        if (entries.isEmpty()) return
        val path = CropMapCodec.normalize(entries)
        runCatching {
            dir.mkdirs()
            val text = CropMapCodec.encode(path, signature, CropMapCodec.intervalMs(path))
            val tmp = File(dir, fileFor(key).name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(fileFor(key))) {
                fileFor(key).writeText(text)
                tmp.delete()
            }
        }
    }

    fun totalBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    fun count(): Int = dir.listFiles()?.count { it.name.endsWith(".map") } ?: 0

    private fun fileFor(key: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        val name = digest.take(8).joinToString("") { "%02x".format(it) }
        return File(dir, "$name.map")
    }
}

/** Points to keep per movie: at 4 fps a 2-hour movie is about 28,800 short lines (~600 KB). */
object CropMapValidation {
    const val START_TOLERANCE_MS = 1500L
    const val END_TOLERANCE_MS = 3000L

    fun isComplete(entries: List<CropMapEntry>, durationMs: Long): Boolean {
        if (entries.size < 2 || durationMs <= 0) return false
        if (entries.first().tMs > START_TOLERANCE_MS) return false
        return entries.last().tMs >= durationMs - END_TOLERANCE_MS
    }
}

/** Small helper for tests and formatting. */
fun formatCropMapSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024f)
    else -> "$bytes B"
}
