package app.cineportrait.player.player

enum class WatchdogStep(val stepNumber: Int, val label: String) {
    IDLE(0, "Healthy"),
    STEP_1_FLUSH_KEYFRAME(1, "Flush decoder & seek keyframe"),
    STEP_2_RECREATE_SURFACE(2, "Recreate video surface"),
    STEP_3_SOFTWARE_FALLBACK(3, "Switch to software decoder"),
    FAILED(0, "Recovery failed"),
}

sealed interface WatchdogAction {
    data class FlushAndSeekKeyframe(val positionMs: Long) : WatchdogAction
    data class RecreateSurface(val positionMs: Long) : WatchdogAction
    data class SwitchToSoftwareDecoder(val positionMs: Long) : WatchdogAction
    data object GiveUp : WatchdogAction
}

/**
 * Pure state machine for the pause -> sound-only watchdog (DESIGN.md §10.4).
 *
 * When audio/playback position advances while no new video frame has rendered for
 * [stallThresholdMs] (~1.5 s), escalates recovery in three steps without losing position:
 * 1) flush decoder + seek nearest keyframe
 * 2) recreate video surface and reattach
 * 3) switch to fallback software decoder for this file
 */
class PlaybackWatchdog(
    private val stallThresholdMs: Long = 1_500L,
    private val verifyTimeoutMs: Long = 1_800L,
    initialNowMs: Long = 0L,
) {
    var step: WatchdogStep = WatchdogStep.IDLE
        private set

    var awaitingResumeFrame: Boolean = false
        private set

    private var lastFrameAtMs: Long = initialNowMs
    private var playStartedAtMs: Long = initialNowMs
    private var lastPositionMs: Long = -1L
    private var lastPositionAdvancedAtMs: Long = initialNowMs
    private var stepStartedAtMs: Long = 0L
    private var savedPositionMs: Long = 0L

    val isRecovering: Boolean
        get() = step == WatchdogStep.STEP_1_FLUSH_KEYFRAME ||
            step == WatchdogStep.STEP_2_RECREATE_SURFACE ||
            step == WatchdogStep.STEP_3_SOFTWARE_FALLBACK

    fun onPlayingChanged(playing: Boolean, positionMs: Long, nowMs: Long) {
        if (playing) {
            playStartedAtMs = nowMs
            lastPositionMs = positionMs
            lastPositionAdvancedAtMs = nowMs
            awaitingResumeFrame = true
        }
    }

    fun onResumeFromLifecycle(nowMs: Long) {
        playStartedAtMs = nowMs
        awaitingResumeFrame = true
    }

    /**
     * Call whenever a real video frame renders (SurfaceTexture update or ExoPlayer
     * onRenderedFirstFrame). Returns the step number (>0) if this frame completed a
     * recovery, or null if playback was already healthy.
     */
    fun onFrameRendered(nowMs: Long): Int? {
        lastFrameAtMs = nowMs
        awaitingResumeFrame = false
        val recoveredStep = if (isRecovering) step.stepNumber else null
        if (step != WatchdogStep.IDLE && step != WatchdogStep.FAILED) {
            step = WatchdogStep.IDLE
        }
        return recoveredStep
    }

    fun reset(nowMs: Long) {
        step = WatchdogStep.IDLE
        awaitingResumeFrame = false
        lastFrameAtMs = nowMs
        playStartedAtMs = nowMs
        lastPositionMs = -1L
        lastPositionAdvancedAtMs = nowMs
    }

    fun tick(
        isPlaying: Boolean,
        hasVideoTrack: Boolean,
        positionMs: Long,
        nowMs: Long,
    ): WatchdogAction? {
        if (!isPlaying || !hasVideoTrack) {
            lastPositionMs = positionMs
            return null
        }

        if (positionMs > lastPositionMs) {
            lastPositionMs = positionMs
            lastPositionAdvancedAtMs = nowMs
        } else if (lastPositionMs < 0L) {
            lastPositionMs = positionMs
            lastPositionAdvancedAtMs = nowMs
        }

        val audioAdvancing = (nowMs - lastPositionAdvancedAtMs) <= 1_000L

        return when (step) {
            WatchdogStep.IDLE -> {
                val referenceFrameMs = maxOf(lastFrameAtMs, playStartedAtMs)
                val stalledForMs = nowMs - referenceFrameMs
                if (audioAdvancing && stalledForMs >= stallThresholdMs) {
                    savedPositionMs = positionMs.coerceAtLeast(0L)
                    step = WatchdogStep.STEP_1_FLUSH_KEYFRAME
                    stepStartedAtMs = nowMs
                    WatchdogAction.FlushAndSeekKeyframe(savedPositionMs)
                } else {
                    null
                }
            }

            WatchdogStep.STEP_1_FLUSH_KEYFRAME -> {
                if (nowMs - stepStartedAtMs >= verifyTimeoutMs) {
                    step = WatchdogStep.STEP_2_RECREATE_SURFACE
                    stepStartedAtMs = nowMs
                    WatchdogAction.RecreateSurface(positionMs.coerceAtLeast(savedPositionMs))
                } else null
            }

            WatchdogStep.STEP_2_RECREATE_SURFACE -> {
                if (nowMs - stepStartedAtMs >= verifyTimeoutMs) {
                    step = WatchdogStep.STEP_3_SOFTWARE_FALLBACK
                    stepStartedAtMs = nowMs
                    WatchdogAction.SwitchToSoftwareDecoder(positionMs.coerceAtLeast(savedPositionMs))
                } else null
            }

            WatchdogStep.STEP_3_SOFTWARE_FALLBACK -> {
                if (nowMs - stepStartedAtMs >= verifyTimeoutMs + 1_200L) {
                    step = WatchdogStep.FAILED
                    WatchdogAction.GiveUp
                } else null
            }

            WatchdogStep.FAILED -> null
        }
    }
}
