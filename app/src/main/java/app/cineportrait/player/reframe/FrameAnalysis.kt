package app.cineportrait.player.reframe

import kotlin.math.abs

/** One detected face, normalised to the full source frame (0..1). */
data class FaceBox(
    val cx: Float,
    val cy: Float,
    /** Face width as a fraction of the source frame width. */
    val size: Float,
    /** Mouth movement of this face between the last two samples, 0..1. */
    val mouthMotion: Float = 0f,
)

/** Result of analysing one downscaled sample frame. */
data class FrameObservation(
    val faces: List<FaceBox> = emptyList(),
    val sceneCut: Boolean = false,
    /** Motion centroid of changed pixels (subject fallback), normalised 0..1. */
    val motionX: Float = 0.5f,
    val motionY: Float = 0.5f,
    /** Share of sampled cells that changed strongly (0..1). */
    val motionStrength: Float = 0f,
)

/**
 * Scene-cut and subject-motion detector on a tiny luminance thumbnail.
 * Pure Kotlin so it is unit-testable without Android.
 */
class FrameMotionDetector(
    private val cols: Int = 16,
    private val rows: Int = 9,
    private val cutThreshold: Float = 0.24f,
    private val motionCellThreshold: Float = 0.09f,
) {
    private var previous: FloatArray? = null

    fun reset() {
        previous = null
    }

    /** [luma] has cols*rows values in 0..1, row-major. */
    fun update(luma: FloatArray): FrameObservation {
        require(luma.size == cols * rows) { "luma thumbnail must be ${cols * rows} cells" }
        val prev = previous
        previous = luma.copyOf()
        if (prev == null) return FrameObservation()

        var totalDiff = 0f
        var changed = 0
        var weightedX = 0f
        var weightedY = 0f
        var weightSum = 0f
        for (i in luma.indices) {
            val d = abs(luma[i] - prev[i])
            totalDiff += d
            if (d > motionCellThreshold) {
                changed++
                val w = d
                val x = i % cols
                val y = i / cols
                weightedX += (x + 0.5f) / cols * w
                weightedY += (y + 0.5f) / rows * w
                weightSum += w
            }
        }
        val meanDiff = totalDiff / luma.size
        val cut = meanDiff >= cutThreshold
        val strength = changed.toFloat() / luma.size
        return FrameObservation(
            sceneCut = cut,
            motionX = if (weightSum > 0f) weightedX / weightSum else 0.5f,
            motionY = if (weightSum > 0f) weightedY / weightSum else 0.5f,
            motionStrength = if (cut) 0f else strength,
        )
    }
}

/** Picks the largest / most central face and keeps it steady (no flapping between faces). */
class FaceSelector(private val keepFactor: Float = 0.72f) {

    fun pick(faces: List<FaceBox>, previous: FaceBox?): FaceBox? {
        if (faces.isEmpty()) return null
        fun score(f: FaceBox): Float =
            f.size.coerceAtLeast(0f) * (1f - 0.55f * (abs(f.cx - 0.5f) * 2f).coerceIn(0f, 1f))
        val best = faces.maxByOrNull { score(it) } ?: return null
        if (previous != null) {
            val near = faces.filter { abs(it.cx - previous.cx) < 0.12f && abs(it.cy - previous.cy) < 0.18f }
                .maxByOrNull { score(it) }
            if (near != null && score(near) >= score(best) * keepFactor) return near
        }
        return best
    }
}
