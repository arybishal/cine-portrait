package app.cineportrait.player.reframe

/** Smart Reframe modes. Speaker is the default; Face follows one face only. */
enum class ReframeMode(val label: String) {
    SPEAKER("Speaker follow"),
    FACE("Face follow"),
    CENTRE("Centre crop"),
    MANUAL("Manual"),
    OFF("Off · fit landscape"),
}

/** Crop-framing pose: crop centre in source-normalised coordinates (0..1) plus extra zoom. */
data class CropPose(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val zoom: Float = 1f,
)
