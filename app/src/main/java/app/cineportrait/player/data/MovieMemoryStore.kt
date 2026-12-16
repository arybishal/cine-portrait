package app.cineportrait.player.data

import android.content.Context

/** Remembered choices for one movie (stored locally only). */
data class MovieMemory(
    val audioGroupId: String? = null,
    val audioTrackIndex: Int = -1,
    val textGroupId: String? = null,
    val textTrackIndex: Int = -1,
    val subtitlesOff: Boolean = false,
    val externalSubtitlePath: String? = null,
    val externalSubtitleName: String? = null,
    val subtitleDelayMs: Long = 0L,
    val speed: Float = 1f,
    val reframeMode: String = "",
    val zoom: Float = 1f,
)

/** Line-based text codec so the memory format is pure and unit-testable. */
object MovieMemoryCodec {
    fun encode(m: MovieMemory): String = buildString {
        appendLine("audioGroupId=${m.audioGroupId.orEmpty().replace('\n', ' ')}")
        appendLine("audioTrackIndex=${m.audioTrackIndex}")
        appendLine("textGroupId=${m.textGroupId.orEmpty().replace('\n', ' ')}")
        appendLine("textTrackIndex=${m.textTrackIndex}")
        appendLine("subtitlesOff=${m.subtitlesOff}")
        appendLine("externalSubtitlePath=${m.externalSubtitlePath.orEmpty().replace('\n', ' ')}")
        appendLine("externalSubtitleName=${m.externalSubtitleName.orEmpty().replace('\n', ' ')}")
        appendLine("subtitleDelayMs=${m.subtitleDelayMs}")
        appendLine("speed=${m.speed}")
        appendLine("reframeMode=${m.reframeMode}")
        append("zoom=${m.zoom}")
    }

    fun decode(text: String): MovieMemory {
        val map = HashMap<String, String>()
        text.lines().forEach { line ->
            val i = line.indexOf('=')
            if (i > 0) map[line.substring(0, i)] = line.substring(i + 1)
        }
        fun str(key: String): String? = map[key]?.takeIf { it.isNotBlank() }
        return MovieMemory(
            audioGroupId = str("audioGroupId"),
            audioTrackIndex = map["audioTrackIndex"]?.toIntOrNull() ?: -1,
            textGroupId = str("textGroupId"),
            textTrackIndex = map["textTrackIndex"]?.toIntOrNull() ?: -1,
            subtitlesOff = map["subtitlesOff"]?.toBooleanStrictOrNull() ?: false,
            externalSubtitlePath = str("externalSubtitlePath"),
            externalSubtitleName = str("externalSubtitleName"),
            subtitleDelayMs = map["subtitleDelayMs"]?.toLongOrNull() ?: 0L,
            speed = (map["speed"]?.toFloatOrNull() ?: 1f).coerceIn(0.25f, 3f),
            reframeMode = map["reframeMode"].orEmpty(),
            zoom = (map["zoom"]?.toFloatOrNull() ?: 1f).coerceIn(1f, 3f),
        )
    }
}

/** Per-movie memory store: audio/subtitle choices, delay, speed, reframe mode and zoom. */
class MovieMemoryStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("cine_portrait_movie_memory", Context.MODE_PRIVATE)

    fun get(movieKey: String): MovieMemory {
        val raw = prefs.getString(movieKey, null) ?: return MovieMemory()
        return runCatching { MovieMemoryCodec.decode(raw) }.getOrDefault(MovieMemory())
    }

    fun put(movieKey: String, memory: MovieMemory) {
        prefs.edit().putString(movieKey, MovieMemoryCodec.encode(memory)).apply()
    }

    fun clear(movieKey: String) {
        prefs.edit().remove(movieKey).apply()
    }
}
