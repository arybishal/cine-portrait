package app.cineportrait.player.reframe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CropControllerTest {

    @Test
    fun visibleFractionsMatchPortraitCoverOf16by9() {
        val (w, h) = CropGeometry.visibleFractions(1080, 1920, 1920, 1080, 1f)
        assertEquals(0.316f, w, 0.01f)
        assertEquals(1f, h, 0.01f)
    }

    @Test
    fun clampKeepsCropInsideSource() {
        assertEquals(0.158f, CropGeometry.clampX(0f, 0.316f), 0.001f)
        assertEquals(0.842f, CropGeometry.clampX(1f, 0.316f), 0.001f)
        assertEquals(0.5f, CropGeometry.clampY(0.1f, 1f), 0.001f)
    }

    @Test
    fun movementIsCappedAndDoesNotOvershoot() {
        val c = CropController(tauSec = 0.28f, maxSpeedPerSec = 0.55f)
        c.snapTo(0.16f, 0.5f, 1f, 0.316f, 1f)
        // Target jumps to the other side; one 250 ms step must be small (capped speed).
        val p1 = c.step(0.25f, 0.84f, 0.5f, 1f, 0.316f, 1f)
        assertEquals(0.55f * 0.25f, p1.x - 0.16f, 0.005f)
        // Many steps converge to the target without overshoot.
        var p = p1
        repeat(60) { p = c.step(0.25f, 0.84f, 0.5f, 1f, 0.316f, 1f) }
        assertEquals(0.84f, p.x, 0.005f)
        assertTrue(p.x <= 0.84f + 0.0001f)
    }

    @Test
    fun sceneCutSnapIsInstant() {
        val c = CropController()
        c.snapTo(0.2f, 0.5f, 1f, 0.316f, 1f)
        val snapped = c.snapTo(0.8f, 0.5f, 1.1f, 0.29f, 1f)
        assertEquals(0.8f, snapped.x, 0.001f)
        assertEquals(1.1f, snapped.zoom, 0.001f)
    }
}

class FrameMotionDetectorTest {

    private fun frame(value: Float, extra: Float = 0f) = FloatArray(16 * 9) { i ->
        if (i in 20..23) value + extra else value
    }

    @Test
    fun firstFrameIsNeverACut() {
        val d = FrameMotionDetector()
        assertFalse(d.update(frame(0.2f)).sceneCut)
    }

    @Test
    fun hardLumaChangeIsASceneCut() {
        val d = FrameMotionDetector()
        d.update(frame(0.1f))
        val r = d.update(frame(0.9f))
        assertTrue(r.sceneCut)
    }

    @Test
    fun localChangeReportsMotionCentroid() {
        val d = FrameMotionDetector()
        d.update(frame(0.5f))
        // Only the top-left cell changes strongly (index 0..3 are row 0 cols 0..3).
        val next = FloatArray(16 * 9) { 0.5f }
        next[0] = 0.9f
        next[1] = 0.9f
        val r = d.update(next)
        assertFalse(r.sceneCut)
        assertTrue(r.motionStrength > 0f)
        assertTrue(r.motionX < 0.2f)
    }
}

class FaceSelectorTest {

    @Test
    fun picksLargestMostCentralFace() {
        val selector = FaceSelector()
        val small = FaceBox(0.5f, 0.4f, 0.15f)
        val bigEdge = FaceBox(0.1f, 0.4f, 0.3f)
        val bigCentre = FaceBox(0.5f, 0.4f, 0.28f)
        assertEquals(bigCentre, selector.pick(listOf(small, bigEdge, bigCentre), null))
    }

    @Test
    fun keepsCurrentFaceWhenChallengerIsNotClearlyBetter() {
        val selector = FaceSelector(keepFactor = 0.72f)
        val current = FaceBox(0.28f, 0.4f, 0.25f)
        val newFace = FaceBox(0.72f, 0.4f, 0.27f)
        assertEquals(current, selector.pick(listOf(current, newFace), current))
    }
}

class CropMapTest {

    private val entries = listOf(
        CropMapEntry(0, 0.2f, 0.5f, 1f, false),
        CropMapEntry(250, 0.3f, 0.5f, 1f, false),
        CropMapEntry(6000, 0.8f, 0.5f, 1.1f, true),
        CropMapEntry(24000, 0.5f, 0.5f, 1f, false),
    )

    @Test
    fun encodeDecodeRoundTrip() {
        val text = CropMapCodec.encode(entries, "12345:24000", 250)
        val decoded = CropMapCodec.decode(text, "12345:24000")
        assertNotNull(decoded)
        assertEquals(entries, decoded)
    }

    @Test
    fun staleSignatureIsRejected() {
        val text = CropMapCodec.encode(entries, "12345:24000", 250)
        assertNull(CropMapCodec.decode(text, "99999:24000"))
    }

    @Test
    fun replayInterpolatesBetweenSamples() {
        val pose = CropMapCodec.poseAt(entries, 3125)
        assertNotNull(pose)
        // 3125 lies before the scene cut at 6000: hold the previous shot's framing.
        assertEquals(0.3f, pose!!.x, 0.001f)
        // At the cut sample itself, snap to the new shot's framing.
        assertEquals(0.8f, CropMapCodec.poseAt(entries, 6000)!!.x, 0.001f)
        assertEquals(0.5f, CropMapCodec.poseAt(entries, 30000)!!.x, 0.001f)
    }

    @Test
    fun normalizeFixesSeekBackDuplicates() {
        val messy = listOf(
            CropMapEntry(0, 0.2f, 0.5f, 1f, false),
            CropMapEntry(5000, 0.8f, 0.5f, 1f, false),
            CropMapEntry(1000, 0.3f, 0.5f, 1f, false),
            CropMapEntry(5000, 0.9f, 0.5f, 1f, false),
        )
        val sorted = CropMapCodec.normalize(messy)
        assertEquals(listOf(0L, 1000L, 5000L), sorted.map { it.tMs })
        assertEquals(0.9f, sorted.last().x, 0.001f)
        val pose = CropMapCodec.poseAt(messy, 3000)
        assertNotNull(pose)
        assertEquals(0.6f, pose!!.x, 0.001f)
    }

    @Test
    fun completenessRejectsPartialMaps() {
        assertTrue(CropMapValidation.isComplete(entries, 24000))
        assertFalse(CropMapValidation.isComplete(entries, 60000))
        assertFalse(CropMapValidation.isComplete(entries.take(2), 24000))
    }
}

class ReframeTargetPickerTest {

    @Test
    fun fallsBackToCentreWithoutFaceOrMotion() {
        val picker = ReframeTargetPicker()
        val t = picker.pick(FrameObservation(), 0, 0.5f)
        assertEquals(0.5f, t.x, 0.001f)
        assertEquals(1f, t.zoom, 0.001f)
        assertFalse(t.fromFace)
    }

    @Test
    fun followsFaceAndWidensZoomForWideShot() {
        val picker = ReframeTargetPicker()
        val close = picker.pick(FrameObservation(faces = listOf(FaceBox(0.3f, 0.4f, 0.3f))), 100, 0.5f)
        val wide = picker.pick(FrameObservation(faces = listOf(FaceBox(0.7f, 0.4f, 0.1f))), 200, 0.5f)
        assertTrue(close.fromFace)
        assertEquals(0.7f, wide.x, 0.001f)
        assertTrue(close.zoom > wide.zoom)
    }

    @Test
    fun holdsLostFaceBrieflyThenFallsBack() {
        val picker = ReframeTargetPicker(faceHoldMs = 700)
        picker.pick(FrameObservation(faces = listOf(FaceBox(0.8f, 0.4f, 0.3f))), 0, 0.5f)
        val held = picker.pick(FrameObservation(), 400, 0.5f)
        assertEquals(0.8f, held.x, 0.001f)
        val lost = picker.pick(FrameObservation(), 900, 0.5f)
        assertEquals(0.5f, lost.x, 0.001f)
    }

    @Test
    fun usesMovingSubjectWhenNoFace() {
        val picker = ReframeTargetPicker()
        val t = picker.pick(FrameObservation(motionX = 0.25f, motionY = 0.6f, motionStrength = 0.2f), 0, 0.5f)
        assertEquals(0.25f, t.x, 0.001f)
        assertEquals(0.6f, t.y, 0.001f)
    }

    @Test
    fun speakerPickerFollowsTalkingFaceAndCountsSwitch() {
        val picker = ReframeTargetPicker()
        val leftSpeak = FaceBox(0.25f, 0.4f, 0.3f, mouthMotion = 0.7f)
        val rightStill = FaceBox(0.75f, 0.4f, 0.3f, mouthMotion = 0f)
        val t0 = picker.pickSpeaker(FrameObservation(faces = listOf(leftSpeak, rightStill)), 0, 0.5f, true, 1f)
        assertEquals(0.25f, t0.x, 0.001f)
        assertTrue(t0.fromFace)
        val leftStill = FaceBox(0.25f, 0.4f, 0.3f, mouthMotion = 0f)
        val rightSpeak = FaceBox(0.75f, 0.4f, 0.3f, mouthMotion = 0.7f)
        picker.pickSpeaker(FrameObservation(faces = listOf(leftStill, rightSpeak)), 300, 0.5f, true, 1f)
        picker.pickSpeaker(FrameObservation(faces = listOf(leftStill, rightSpeak)), 600, 0.5f, true, 1f)
        val t1 = picker.pickSpeaker(FrameObservation(faces = listOf(leftStill, rightSpeak)), 900, 0.5f, true, 1f)
        assertEquals(0.75f, t1.x, 0.001f)
        assertEquals(1, picker.speakerSwitches())
    }
}

class VoiceActivityTrackerTest {

    @Test
    fun speechActivatesAndSilenceHoldsThenEnds() {
        val tracker = VoiceActivityTracker(minThreshold = 0.012f, holdMs = 320L)
        assertTrue(tracker.update(0.10f, 1000).active)
        assertTrue(tracker.update(0f, 1200).active)
        assertFalse(tracker.update(0f, 1400).active)
    }

    @Test
    fun quietNoiseDoesNotActivate() {
        val tracker = VoiceActivityTracker()
        assertFalse(tracker.update(0.004f, 0).active)
        assertFalse(tracker.update(0.006f, 250).active)
    }
}

class SpeakerSelectorTest {

    private val leftSpeak = FaceBox(0.25f, 0.45f, 0.3f, mouthMotion = 0.6f)
    private val rightStill = FaceBox(0.75f, 0.45f, 0.3f, mouthMotion = 0f)
    private val leftStill = FaceBox(0.25f, 0.45f, 0.3f, mouthMotion = 0f)
    private val rightSpeak = FaceBox(0.75f, 0.45f, 0.3f, mouthMotion = 0.6f)

    @Test
    fun followsMouthMoverWhileVoiceActive() {
        val s = SpeakerSelector()
        val picked = s.select(listOf(leftSpeak, rightStill), voiceActive = true, voiceLevel = 1f, nowMs = 0)
        assertEquals(0.25f, picked!!.cx, 0.001f)
    }

    @Test
    fun switchesOnlyAfterChallengerPersists() {
        val s = SpeakerSelector(switchConfirmMs = 500L)
        s.select(listOf(leftSpeak, rightStill), true, 1f, 0)
        assertEquals(0.25f, s.select(listOf(leftStill, rightSpeak), true, 1f, 250)!!.cx, 0.001f)
        assertEquals(0.25f, s.select(listOf(leftStill, rightSpeak), true, 1f, 500)!!.cx, 0.001f)
        assertEquals(0.75f, s.select(listOf(leftStill, rightSpeak), true, 1f, 750)!!.cx, 0.001f)
        assertEquals(1, s.switches)
    }

    @Test
    fun shortBlipDoesNotSwitch() {
        val s = SpeakerSelector(switchConfirmMs = 500L)
        s.select(listOf(leftSpeak, rightStill), true, 1f, 0)
        // 250 ms blip from the right while the left has a speech pause.
        assertEquals(0.25f, s.select(listOf(leftStill, rightSpeak), true, 1f, 250)!!.cx, 0.001f)
        assertEquals(0.25f, s.select(listOf(leftSpeak, rightStill), true, 1f, 500)!!.cx, 0.001f)
        s.select(listOf(leftSpeak, rightStill), true, 1f, 750)
        assertEquals(0, s.switches)
    }

    @Test
    fun noSwitchWithoutVoiceActivity() {
        val s = SpeakerSelector()
        s.select(listOf(leftSpeak, rightStill), true, 1f, 0)
        repeat(5) { i -> s.select(listOf(leftStill, rightSpeak), false, 0f, 250L * (i + 1)) }
        assertEquals(0, s.switches)
        assertEquals(0.25f, s.select(listOf(leftStill, rightSpeak), false, 0f, 2000)!!.cx, 0.001f)
    }

    @Test
    fun smallScoreAdvantageDoesNotSwitch() {
        val s = SpeakerSelector(switchConfirmMs = 100L, switchMargin = 0.12f)
        val left = FaceBox(0.25f, 0.45f, 0.3f, mouthMotion = 0.50f)
        val right = FaceBox(0.75f, 0.45f, 0.3f, mouthMotion = 0.55f)
        s.select(listOf(left, right), true, 1f, 0)
        repeat(4) { i -> s.select(listOf(left, right), true, 1f, 250L * (i + 1)) }
        assertEquals(0, s.switches)
    }
}
