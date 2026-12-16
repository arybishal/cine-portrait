package app.cineportrait.player.player

/** A–B repeat state: loop between A and B without leaving the movie. Pure logic. */
data class AbRepeat(
    val aMs: Long? = null,
    val bMs: Long? = null,
) {
    fun setA(positionMs: Long): AbRepeat = AbRepeat(aMs = positionMs.coerceAtLeast(0L), bMs = null)

    /** B must be at least 300 ms after A; returns null when B is not valid yet. */
    fun setB(positionMs: Long): AbRepeat? {
        val a = aMs ?: return null
        if (positionMs <= a + MIN_SPAN_MS) return null
        return copy(bMs = positionMs)
    }

    fun clear(): AbRepeat = AbRepeat()

    val isActive: Boolean get() = aMs != null && bMs != null

    /** Returns A when playback reaches B, otherwise null. */
    fun loopTarget(positionMs: Long): Long? {
        val a = aMs ?: return null
        val b = bMs ?: return null
        return if (positionMs >= b) a else null
    }

    companion object {
        const val MIN_SPAN_MS = 300L
    }
}

/** Sleep timer state: minutes from now, or stop at the end of the movie. Pure logic. */
data class SleepTimerState(
    val endAtMs: Long? = null,
    val endOfMovie: Boolean = false,
) {
    val isActive: Boolean get() = endAtMs != null || endOfMovie

    fun setMinutes(minutes: Int, nowMs: Long): SleepTimerState =
        SleepTimerState(endAtMs = nowMs + minutes * 60_000L, endOfMovie = false)

    fun setEndOfMovie(): SleepTimerState = SleepTimerState(endAtMs = null, endOfMovie = true)

    fun clear(): SleepTimerState = SleepTimerState()

    fun remainingMs(nowMs: Long): Long? = endAtMs?.let { (it - nowMs).coerceAtLeast(0L) }

    fun isExpired(nowMs: Long): Boolean = endAtMs?.let { nowMs >= it } ?: false
}

/** One subtitle line block in milliseconds. */
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/**
 * Small SRT / WebVTT parser used for external and searched subtitles, so subtitle
 * delay can shift them either way locally (positive = later, negative = earlier).
 * Pure Kotlin, unit-testable.
 */
object SubtitleParser {

    private val TIMING = Regex("""(\d{1,2}:)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(\d{1,2}:)?(\d{1,2}):(\d{2})[.,](\d{1,3})""")
    private val TAG = Regex("<[^>]+>")

    fun parse(raw: String): List<SubtitleCue> {
        val text = raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val blocks = text.split(Regex("\n\\s*\n"))
        val out = ArrayList<SubtitleCue>()
        for (block in blocks) {
            val lines = block.lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            if (lines[0].trim().startsWith("WEBVTT", ignoreCase = true)) continue
            var timingIdx = -1
            var timingMatch: MatchResult? = null
            for (i in lines.indices.take(3)) {
                val m = TIMING.find(lines[i])
                if (m != null) {
                    timingIdx = i
                    timingMatch = m
                    break
                }
            }
            if (timingIdx < 0 || timingMatch == null) continue
            val start = parseTime(timingMatch.groupValues[1], timingMatch.groupValues[2], timingMatch.groupValues[3], timingMatch.groupValues[4])
            val end = parseTime(timingMatch.groupValues[5], timingMatch.groupValues[6], timingMatch.groupValues[7], timingMatch.groupValues[8])
            val body = lines.drop(timingIdx + 1)
                .joinToString("\n") { line -> TAG.replace(line, "").trim() }
                .trim()
            if (body.isEmpty() || end <= start) continue
            out += SubtitleCue(start, end, body)
        }
        return out.sortedBy { it.startMs }
    }

    private fun parseTime(h: String?, m: String, s: String, frac: String): Long {
        val hours = h?.trimEnd(':')?.toLongOrNull() ?: 0L
        val minutes = m.toLongOrNull() ?: 0L
        val seconds = s.toLongOrNull() ?: 0L
        val millis = frac.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return ((hours * 60 + minutes) * 60 + seconds) * 1000 + millis
    }

    /** Text visible at [positionMs] with [delayMs] applied (> 0 = later, < 0 = earlier). */
    fun cueTextAt(cues: List<SubtitleCue>, positionMs: Long, delayMs: Long): String {
        if (cues.isEmpty()) return ""
        val t = positionMs - delayMs
        if (t < 0L) return ""
        val sb = StringBuilder()
        for (cue in cues) {
            if (cue.startMs > t) break
            if (t >= cue.startMs && t < cue.endMs) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(cue.text)
            }
        }
        return sb.toString()
    }
}
