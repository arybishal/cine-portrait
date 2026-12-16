package app.cineportrait.player.reframe

import kotlin.math.abs
import kotlin.math.exp

/** Voice activity taken from the decoded audio track (no microphone, no permission). */
data class VoiceActivity(
    val active: Boolean,
    /** 0..1 loudness above the speech gate, smoothed. */
    val level: Float,
)

/**
 * Turns raw PCM RMS samples into a speech on/off signal with a short hold so gaps
 * between syllables do not flicker. The noise floor adapts to quiet passages only.
 */
class VoiceActivityTracker(
    private val minThreshold: Float = 0.012f,
    private val holdMs: Long = 320L,
) {
    var noiseFloor: Float = 0.003f
        private set
    private var lastVoiceMs: Long = Long.MIN_VALUE / 4
    private var smoothedLevel: Float = 0f

    fun reset() {
        noiseFloor = 0.003f
        lastVoiceMs = Long.MIN_VALUE / 4
        smoothedLevel = 0f
    }

    fun update(rms: Float, nowMs: Long): VoiceActivity {
        val v = rms.coerceAtLeast(0f)
        val threshold = maxOf(minThreshold, noiseFloor * 3f)
        if (v >= threshold) {
            lastVoiceMs = nowMs
        } else {
            // Only quiet frames move the noise floor, so loud speech never gates itself out.
            noiseFloor = (noiseFloor * 0.98f + v * 0.02f).coerceIn(0.001f, 0.02f)
        }
        val active = nowMs - lastVoiceMs <= holdMs
        val target = if (active) ((v - threshold) / 0.10f).coerceIn(0f, 1f) else 0f
        smoothedLevel += (target - smoothedLevel) * 0.5f
        return VoiceActivity(active = active, level = smoothedLevel)
    }
}

/**
 * Speaker scorer: mouth movement of each face weighted by voice activity from the
 * audio track. The highest score wins, with hysteresis: a challenger must clearly
 * beat the current speaker and keep doing so for [switchConfirmMs] before the crop
 * turns to it. Short blips and fast cuts in the mix therefore never flicker.
 *
 * Mouth motion is sampled at about 4 fps, so each face keeps a short decay envelope
 * of its mouth movement. This bridges the samples where a moving mouth happens to
 * look like the previous sample and keeps the comparison stable.
 */
class SpeakerSelector(
    private val trackRadiusX: Float = 0.14f,
    private val trackRadiusY: Float = 0.22f,
    private val switchMargin: Float = 0.04f,
    private val switchConfirmMs: Long = 500L,
    private val minMouthScore: Float = 0.03f,
    private val mouthDecayMs: Float = 300f,
) {
    private data class Tracked(
        val cx: Float,
        val cy: Float,
        val mouth: Float,
        val lastMs: Long,
    )

    private val tracks = ArrayList<Tracked>()
    private var current: FaceBox? = null
    private var currentScore: Float = 0f
    private var challenger: FaceBox? = null
    private var challengerSinceMs: Long = 0L

    var switches: Int = 0
        private set

    fun reset() {
        tracks.clear()
        current = null
        currentScore = 0f
        challenger = null
        challengerSinceMs = 0L
        switches = 0
    }

    fun select(
        faces: List<FaceBox>,
        voiceActive: Boolean,
        voiceLevel: Float,
        nowMs: Long,
    ): FaceBox? {
        if (faces.isEmpty()) {
            challenger = null
            return null
        }
        val hadTracks = tracks.isNotEmpty()
        val levels = updateTracks(faces, nowMs)
        val level = voiceLevel.coerceIn(0f, 1f)
        val voiceWeight = 0.55f + 0.45f * level
        fun score(f: FaceBox, mouth: Float): Float =
            if (!voiceActive) 0f else mouth.coerceIn(0f, 1f) * voiceWeight

        var bestFace = faces[0]
        var bestScore = score(bestFace, levels[0])
        for (i in 1 until faces.size) {
            val s = score(faces[i], levels[i])
            if (s > bestScore) {
                bestScore = s
                bestFace = faces[i]
            }
        }
        val speakingEvidence = voiceActive && bestScore >= minMouthScore

        val trackedIdx = current?.let { prev ->
            faces.indices.filter { near(faces[it], prev) }.maxByOrNull { priorScore(faces[it]) }
        }
        if (trackedIdx == null) {
            challenger = null
            if (current == null) {
                // The very first sample has no previous frame, so no mouth movement yet. Wait one
                // sample instead of starting on a face that may not be the speaker.
                if (!speakingEvidence && !hadTracks) return null
                // First pick: follow speech evidence, otherwise the largest/most central face.
                val pickIdx = if (speakingEvidence) {
                    faces.indexOf(bestFace)
                } else {
                    faces.indices.maxByOrNull { priorScore(faces[it]) } ?: 0
                }
                current = faces[pickIdx]
                currentScore = score(faces[pickIdx], levels[pickIdx])
                return current
            }
            // Current speaker left the frame: wait for the confirm window on a new speaker.
            if (speakingEvidence) {
                if (challenger == null || !near(bestFace, challenger!!)) {
                    challenger = bestFace
                    challengerSinceMs = nowMs
                } else {
                    challenger = bestFace
                    if (nowMs - challengerSinceMs >= switchConfirmMs) {
                        current = bestFace
                        currentScore = bestScore
                        switches++
                        challenger = null
                        return current
                    }
                }
            }
            return null
        }

        val trackedFace = faces[trackedIdx]
        current = trackedFace
        currentScore = score(trackedFace, levels[trackedIdx])
        val clearlyBetter = bestScore >= currentScore + switchMargin
        if (speakingEvidence && !near(bestFace, trackedFace) && clearlyBetter) {
            val pending = challenger
            if (pending == null || !near(bestFace, pending)) {
                challenger = bestFace
                challengerSinceMs = nowMs
            } else {
                challenger = bestFace
                if (nowMs - challengerSinceMs >= switchConfirmMs) {
                    current = bestFace
                    currentScore = bestScore
                    switches++
                    challenger = null
                }
            }
        } else {
            challenger = null
        }
        return current
    }

    /** Decays each face's mouth envelope and returns one mouth level per input face. */
    private fun updateTracks(faces: List<FaceBox>, nowMs: Long): FloatArray {
        val old = tracks.map {
            val dt = (nowMs - it.lastMs).coerceAtLeast(0L)
            it.copy(mouth = it.mouth * exp(-dt / mouthDecayMs))
        }
        val used = BooleanArray(old.size)
        val levels = FloatArray(faces.size)
        val next = ArrayList<Tracked>(faces.size)
        for (i in faces.indices) {
            val f = faces[i]
            var bestIdx = -1
            var bestDist = Float.MAX_VALUE
            for (j in old.indices) {
                if (used[j]) continue
                val t = old[j]
                if (!near(f, t.cx, t.cy)) continue
                val d = abs(f.cx - t.cx) + abs(f.cy - t.cy)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = j
                }
            }
            val prevMouth = if (bestIdx >= 0) {
                used[bestIdx] = true
                old[bestIdx].mouth
            } else {
                0f
            }
            val mouth = maxOf(f.mouthMotion, prevMouth)
            levels[i] = mouth
            next += Tracked(f.cx, f.cy, mouth, nowMs)
        }
        tracks.clear()
        tracks.addAll(next)
        return levels
    }

    private fun near(a: FaceBox, cx: Float, cy: Float): Boolean =
        abs(a.cx - cx) <= trackRadiusX && abs(a.cy - cy) <= trackRadiusY

    private fun near(a: FaceBox, b: FaceBox): Boolean = near(a, b.cx, b.cy)

    private fun priorScore(f: FaceBox): Float =
        f.size.coerceAtLeast(0f) * (1f - 0.55f * (abs(f.cx - 0.5f) * 2f).coerceIn(0f, 1f))
}
