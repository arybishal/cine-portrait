package app.cineportrait.player.reframe

/**
 * Small observable diagnostics for the reframe pipeline, shown in the Reframe
 * sheet so the user (and testers) can see what is actually running.
 */
data class ReframeStats(
    val source: String = "idle",
    val samples: Int = 0,
    val avgDetectMs: Int = 0,
    val facesSeen: Int = 0,
    val sceneCuts: Int = 0,
    val lastFaceCount: Int = 0,
    val speakerSwitches: Int = 0,
    val voiceSamples: Int = 0,
)

/**
 * Turns one frame observation into a crop target: face -> held face ->
 * moving subject -> centre. Pure logic, unit-testable. Face mode uses
 * [FaceSelector]; Speaker mode uses [SpeakerSelector] with voice activity.
 */
class ReframeTargetPicker(
    private val faceHoldMs: Long = 700L,
    private val motionThreshold: Float = 0.03f,
    private val wideShotSize: Float = 0.10f,
    private val closeUpSize: Float = 0.30f,
    private val maxExtraZoom: Float = 0.45f,
) {
    private val selector = FaceSelector()
    private val speakerSelector = SpeakerSelector()

    var lastFace: FaceBox? = null
        private set
    private var lastFaceAtMs: Long = 0L

    data class Target(
        val x: Float,
        val y: Float,
        val zoom: Float,
        val fromFace: Boolean,
    )

    fun reset() {
        lastFace = null
        lastFaceAtMs = 0L
        speakerSelector.reset()
    }

    /** Face mode: largest/most central face. */
    fun pick(observation: FrameObservation, nowMs: Long, followStrength: Float): Target {
        val face = selector.pick(observation.faces, lastFace)
        return finish(face, observation, nowMs, followStrength)
    }

    /** Speaker mode: face whose mouth moves while voice activity is present, with hysteresis. */
    fun pickSpeaker(
        observation: FrameObservation,
        nowMs: Long,
        followStrength: Float,
        voiceActive: Boolean,
        voiceLevel: Float,
    ): Target {
        val face = speakerSelector.select(observation.faces, voiceActive, voiceLevel, nowMs)
        return finish(face, observation, nowMs, followStrength)
    }

    fun speakerSwitches(): Int = speakerSelector.switches

    private fun finish(
        face: FaceBox?,
        observation: FrameObservation,
        nowMs: Long,
        followStrength: Float,
    ): Target {
        if (face != null) {
            lastFace = face
            lastFaceAtMs = nowMs
            return targetForFace(face, followStrength)
        }
        val held = lastFace
        if (held != null && nowMs - lastFaceAtMs <= faceHoldMs) {
            return targetForFace(held, followStrength)
        }
        lastFace = null
        if (observation.motionStrength >= motionThreshold) {
            return Target(observation.motionX, observation.motionY, 1f, fromFace = false)
        }
        return Target(0.5f, 0.5f, 1f, fromFace = false)
    }

    private fun targetForFace(face: FaceBox, followStrength: Float): Target {
        val strength = followStrength.coerceIn(0f, 1f)
        val tightness = ((face.size - wideShotSize) / (closeUpSize - wideShotSize)).coerceIn(0f, 1f)
        val zoom = 1f + maxExtraZoom * strength * tightness
        return Target(face.cx, face.cy, zoom, fromFace = true)
    }
}
