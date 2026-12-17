package app.cineportrait.player.reframe

import kotlin.math.sqrt

/** Mutable holder for the latest reframe crop pose, read by VideoSurface per frame without Compose recomposition. */
class CropPoseHolder(var pose: CropPose = CropPose())

/** Fraction of the source frame visible at a given zoom, and clamping to keep the crop inside the frame. */
object CropGeometry {

    fun visibleFractions(
        viewW: Int,
        viewH: Int,
        videoW: Int,
        videoH: Int,
        zoom: Float,
    ): Pair<Float, Float> {
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return 0.5f to 1f
        val sx = viewW.toFloat() / videoW
        val sy = viewH.toFloat() / videoH
        val base = maxOf(sx, sy) * zoom.coerceAtLeast(1f)
        val visW = (viewW / base) / videoW
        val visH = (viewH / base) / videoH
        return visW.coerceIn(0.05f, 1f) to visH.coerceIn(0.05f, 1f)
    }

    fun clampX(x: Float, visW: Float): Float {
        val margin = (visW.coerceIn(0f, 1f) / 2f)
        return x.coerceIn(margin, 1f - margin)
    }

    fun clampY(y: Float, visH: Float): Float {
        val margin = (visH.coerceIn(0f, 1f) / 2f)
        return y.coerceIn(margin, 1f - margin)
    }
}

/**
 * Camera-operator crop movement. The crop centre eases toward the target with
 * capped speed, so it never jumps mid-shot. Scene cuts call [snapTo] instead.
 */
class CropController(
    private val tauSec: Float = 0.28f,
    private val maxSpeedPerSec: Float = 0.55f,
) {
    var pose: CropPose = CropPose()
        private set

    fun snapTo(x: Float, y: Float, zoom: Float, visW: Float, visH: Float): CropPose {
        pose = CropPose(
            x = CropGeometry.clampX(x, visW),
            y = CropGeometry.clampY(y, visH),
            zoom = zoom.coerceIn(1f, 2f),
        )
        return pose
    }

    fun step(
        dtSec: Float,
        targetX: Float,
        targetY: Float,
        targetZoom: Float,
        visW: Float,
        visH: Float,
    ): CropPose {
        val dt = dtSec.coerceIn(0.02f, 0.5f)
        val alpha = 1f - kotlin.math.exp(-dt / tauSec)
        var dx = (targetX - pose.x) * alpha
        var dy = (targetY - pose.y) * alpha
        val maxStep = maxSpeedPerSec * dt
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > maxStep && dist > 0f) {
            val k = maxStep / dist
            dx *= k
            dy *= k
        }
        val dz = (targetZoom - pose.zoom) * alpha
        pose = CropPose(
            x = CropGeometry.clampX(pose.x + dx, visW),
            y = CropGeometry.clampY(pose.y + dy, visH),
            zoom = (pose.zoom + dz).coerceIn(1f, 2f),
        )
        return pose
    }
}
