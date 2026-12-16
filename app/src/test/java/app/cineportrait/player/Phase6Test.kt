package app.cineportrait.player

import app.cineportrait.player.data.MovieMemory
import app.cineportrait.player.data.MovieMemoryCodec
import app.cineportrait.player.player.AbRepeat
import app.cineportrait.player.player.SleepTimerState
import app.cineportrait.player.player.SubtitleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase6Test {

    // --- A–B repeat -------------------------------------------------------------

    @Test fun abRepeatNeedsAThenLaterB() {
        var ab = AbRepeat()
        assertNull(ab.setB(5_000))
        ab = ab.setA(2_000)
        assertNull(ab.setB(2_200))
        ab = ab.setB(6_000)!!
        assertTrue(ab.isActive)
        assertNull(ab.loopTarget(5_999))
        assertEquals(2_000L, ab.loopTarget(6_000))
        assertEquals(2_000L, ab.loopTarget(9_000))
    }

    @Test fun abRepeatSetAResetsBAndClearClearsBoth() {
        var ab = AbRepeat().setA(1_000).setB(4_000)!!
        ab = ab.setA(3_000)
        assertEquals(3_000L, ab.aMs)
        assertNull(ab.bMs)
        ab = ab.setB(5_000)!!
        ab = ab.clear()
        assertNull(ab.aMs)
        assertNull(ab.bMs)
        assertFalse(ab.isActive)
        assertNull(ab.loopTarget(10_000))
    }

    // --- Sleep timer ------------------------------------------------------------

    @Test fun sleepTimerMinutesCountDownAndExpire() {
        val t = SleepTimerState().setMinutes(10, nowMs = 1_000)
        assertTrue(t.isActive)
        assertEquals(600_000L, t.remainingMs(1_000))
        assertEquals(60_000L, t.remainingMs(541_000))
        assertFalse(t.isExpired(600_999))
        assertTrue(t.isExpired(601_000))
        assertEquals(0L, t.remainingMs(700_000))
        assertFalse(t.endOfMovie)
    }

    @Test fun sleepTimerEndOfMovieAndClear() {
        val e = SleepTimerState().setEndOfMovie()
        assertTrue(e.isActive)
        assertTrue(e.endOfMovie)
        assertNull(e.remainingMs(5_000))
        assertFalse(e.isExpired(Long.MAX_VALUE))
        val c = e.clear()
        assertFalse(c.isActive)
        assertFalse(c.endOfMovie)
    }

    // --- Subtitle parser --------------------------------------------------------

    private val srt = """
        1
        00:00:02,000 --> 00:00:05,000
        Hello there

        2
        00:01:00,500 --> 00:01:02,250
        Second <i>line</i>
        with two rows
    """.trimIndent()

    @Test fun parsesSrtWithTagsAndMultiline() {
        val cues = SubtitleParser.parse(srt)
        assertEquals(2, cues.size)
        assertEquals(2_000L, cues[0].startMs)
        assertEquals(5_000L, cues[0].endMs)
        assertEquals("Hello there", cues[0].text)
        assertEquals(60_500L, cues[1].startMs)
        assertEquals(62_250L, cues[1].endMs)
        assertEquals("Second line\nwith two rows", cues[1].text)
    }

    @Test fun parsesVttWithCueIdAndNoHours() {
        val vtt = "WEBVTT\n\nintro\n00:01.000 --> 00:03.500\nVtt line\n\n00:00:10.000 --> 00:00:12.000\nLater\n"
        val cues = SubtitleParser.parse(vtt)
        assertEquals(2, cues.size)
        assertEquals(1_000L, cues[0].startMs)
        assertEquals(3_500L, cues[0].endMs)
        assertEquals("Vtt line", cues[0].text)
        assertEquals(10_000L, cues[1].startMs)
    }

    @Test fun ignoresBrokenBlocksAndHtmlPages() {
        assertTrue(SubtitleParser.parse("<!DOCTYPE html><html><body>Not a subtitle</body></html>").isEmpty())
        assertTrue(SubtitleParser.parse("1\n00:00:05,000 --> 00:00:02,000\nBackwards\n").isEmpty())
        assertTrue(SubtitleParser.parse("").isEmpty())
    }

    @Test fun cueTextAtAppliesDelayBothWays() {
        val cues = SubtitleParser.parse(srt)
        // No delay: visible inside the cue window only.
        assertEquals("", SubtitleParser.cueTextAt(cues, 1_999, 0))
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 2_000, 0))
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 4_999, 0))
        assertEquals("", SubtitleParser.cueTextAt(cues, 5_000, 0))
        // Positive delay (+2 s): shows later and clears later.
        assertEquals("", SubtitleParser.cueTextAt(cues, 3_999, 2_000))
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 4_000, 2_000))
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 6_999, 2_000))
        assertEquals("", SubtitleParser.cueTextAt(cues, 7_000, 2_000))
        // Negative delay (-1.5 s): shows earlier and clears earlier.
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 500, -1_500))
        assertEquals("Hello there", SubtitleParser.cueTextAt(cues, 3_499, -1_500))
        assertEquals("", SubtitleParser.cueTextAt(cues, 3_500, -1_500))
    }

    @Test fun overlappingCuesJoinWithNewline() {
        val raw = "1\n00:00:01,000 --> 00:00:04,000\nTop\n\n2\n00:00:02,000 --> 00:00:03,000\nSign\n"
        val cues = SubtitleParser.parse(raw)
        assertEquals("Top\nSign", SubtitleParser.cueTextAt(cues, 2_500, 0))
    }

    // --- Per-movie memory codec -------------------------------------------------

    @Test fun movieMemoryRoundTrip() {
        val m = MovieMemory(
            audioGroupId = "audio:1",
            audioTrackIndex = 2,
            textGroupId = "text:0",
            textTrackIndex = 1,
            subtitlesOff = false,
            externalSubtitlePath = "/data/user/0/app/files/subtitles/abc_12.srt",
            externalSubtitleName = "English · movie.srt",
            subtitleDelayMs = 1_500L,
            speed = 1.5f,
            reframeMode = "FACE",
            zoom = 1.75f,
        )
        val decoded = MovieMemoryCodec.decode(MovieMemoryCodec.encode(m))
        assertEquals(m, decoded)
    }

    @Test fun movieMemoryDefaultsAndClamps() {
        val d = MovieMemoryCodec.decode("")
        assertEquals(MovieMemory(), d)
        val weird = MovieMemoryCodec.decode("speed=9\nzoom=0.5\nsubtitlesOff=maybe\nsubtitleDelayMs=abc\naudioTrackIndex=x")
        assertEquals(3f, weird.speed)
        assertEquals(1f, weird.zoom)
        assertFalse(weird.subtitlesOff)
        assertEquals(0L, weird.subtitleDelayMs)
        assertEquals(-1, weird.audioTrackIndex)
    }
}
