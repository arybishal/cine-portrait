package app.cineportrait.player.data

import android.content.Context
import android.net.Uri

data class ResumeEntry(
    val uriString: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

/** Resume positions and continue-watching list, stored locally only. */
class ResumeStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("cine_portrait_resume", Context.MODE_PRIVATE)

    fun position(uri: Uri): Long = prefs.getLong(KEY_POS + uri, 0L)

    fun save(uri: Uri, positionMs: Long, durationMs: Long) {
        if (positionMs <= 0L) return
        prefs.edit()
            .putLong(KEY_POS + uri, positionMs)
            .putLong(KEY_DUR + uri, durationMs)
            .putLong(KEY_TS + uri, System.currentTimeMillis())
            .apply()
    }

    fun clear(uri: Uri) {
        prefs.edit()
            .remove(KEY_POS + uri)
            .remove(KEY_DUR + uri)
            .remove(KEY_TS + uri)
            .apply()
    }

    /**
     * Items with a saved position that is not near the end.
     * [videos] supplies the current library items; entries whose file is gone are skipped.
     */
    fun continueWatching(videos: List<VideoItem>): List<Pair<VideoItem, ResumeEntry>> {
        val byUri = prefs.all
        return videos.mapNotNull { video ->
            val key = KEY_POS + video.uri
            val pos = byUri[key] as? Long ?: return@mapNotNull null
            val dur = byUri[KEY_DUR + video.uri] as? Long ?: video.durationMs
            val ts = byUri[KEY_TS + video.uri] as? Long ?: 0L
            if (pos < 3_000L) return@mapNotNull null
            if (dur > 0 && pos > dur - 5_000L) return@mapNotNull null
            video to ResumeEntry(video.uri.toString(), pos, dur, ts)
        }.sortedByDescending { it.second.updatedAt }
    }

    private companion object {
        const val KEY_POS = "pos_"
        const val KEY_DUR = "dur_"
        const val KEY_TS = "ts_"
    }
}
