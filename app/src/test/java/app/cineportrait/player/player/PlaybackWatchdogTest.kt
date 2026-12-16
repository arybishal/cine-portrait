package app.cineportrait.player.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackWatchdogTest {

    @Test
    fun healthyPlaybackNeverTriggersWatchdog() {
        val wd = PlaybackWatchdog(stallThresholdMs = 1_500L, verifyTimeoutMs = 1_800L, initialNowMs = 0L)
        wd.onPlayingChanged(playing = true, positionMs = 0L, nowMs = 0L)

        // Frame renders every ~500 ms while audio advances.
        assertNull(wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 500L, nowMs = 500L))
        assertNull(wd.onFrameRendered(nowMs = 500L))
        assertNull(wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 1_500L, nowMs = 1_500L))
        assertNull(wd.onFrameRendered(nowMs = 1_500L))
        assertNull(wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 2_500L, nowMs = 2_500L))
        assertEquals(WatchdogStep.IDLE, wd.step)
    }

    @Test
    fun pausedOrAudioOnlyNeverTriggersWatchdog() {
        val wd = PlaybackWatchdog(stallThresholdMs = 1_500L, verifyTimeoutMs = 1_800L, initialNowMs = 0L)
        assertNull(wd.tick(isPlaying = false, hasVideoTrack = true, positionMs = 10_000L, nowMs = 5_000L))
        assertNull(wd.tick(isPlaying = true, hasVideoTrack = false, positionMs = 15_000L, nowMs = 10_000L))
        assertEquals(WatchdogStep.IDLE, wd.step)
    }

    @Test
    fun stallAfterResumeEscalatesInThreeStepsAndRecovers() {
        val wd = PlaybackWatchdog(stallThresholdMs = 1_500L, verifyTimeoutMs = 1_800L, initialNowMs = 0L)
        wd.onResumeFromLifecycle(nowMs = 1_000L)
        wd.onPlayingChanged(playing = true, positionMs = 30_000L, nowMs = 1_000L)

        // Position advances for 1.5s with zero video frames -> Step 1
        assertNull(wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 30_800L, nowMs = 1_800L))
        val step1 = wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 31_600L, nowMs = 2_600L)
        assertTrue(step1 is WatchdogAction.FlushAndSeekKeyframe)
        assertEquals(31_600L, (step1 as WatchdogAction.FlushAndSeekKeyframe).positionMs)
        assertEquals(WatchdogStep.STEP_1_FLUSH_KEYFRAME, wd.step)

        // Still no frame after verifyTimeoutMs -> Step 2 (recreate surface)
        val step2 = wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 33_500L, nowMs = 4_500L)
        assertTrue(step2 is WatchdogAction.RecreateSurface)
        assertEquals(WatchdogStep.STEP_2_RECREATE_SURFACE, wd.step)

        // Still no frame -> Step 3 (software decoder fallback)
        val step3 = wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 35_400L, nowMs = 6_400L)
        assertTrue(step3 is WatchdogAction.SwitchToSoftwareDecoder)
        assertEquals(WatchdogStep.STEP_3_SOFTWARE_FALLBACK, wd.step)

        // Frame finally renders on Step 3 -> reports step 3 worked and returns to IDLE
        assertEquals(3, wd.onFrameRendered(nowMs = 7_000L))
        assertEquals(WatchdogStep.IDLE, wd.step)
    }

    @Test
    fun allStepsFailingEmitsGiveUp() {
        val wd = PlaybackWatchdog(stallThresholdMs = 1_500L, verifyTimeoutMs = 1_800L, initialNowMs = 0L)
        wd.onPlayingChanged(playing = true, positionMs = 5_000L, nowMs = 0L)

        wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 6_600L, nowMs = 1_600L)
        wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 8_500L, nowMs = 3_500L)
        wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 10_400L, nowMs = 5_400L)
        val giveUp = wd.tick(isPlaying = true, hasVideoTrack = true, positionMs = 13_500L, nowMs = 8_500L)
        assertEquals(WatchdogAction.GiveUp, giveUp)
        assertEquals(WatchdogStep.FAILED, wd.step)
    }
}
