package app.cineportrait.player.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure-rule tests: no Android runtime needed. */
class ClassificationTest {

    private fun guess(
        width: Int,
        height: Int,
        durationMs: Long,
        folder: String = "Download",
        title: String = "clip",
        source: VideoSource = VideoSource.SCANNED,
    ): Classification = MediaLibrary.classify(width, height, durationMs, folder, title, source)

    @Test
    fun landscapeLongIsMovie() {
        assertEquals(Classification.MOVIE, guess(1920, 1080, 130_000L))
    }

    @Test
    fun landscapeShortIsOther() {
        assertEquals(Classification.OTHER, guess(1280, 720, 25_000L))
    }

    @Test
    fun portraitShortIsReel() {
        assertEquals(Classification.REEL, guess(720, 1280, 15_000L))
    }

    @Test
    fun cameraPortraitStaysOutOfReels() {
        assertEquals(Classification.OTHER, guess(1080, 1920, 20_000L, "DCIM/Camera", "IMG_2026_001"))
    }

    @Test
    fun knownDownloadFolderHintsReel() {
        assertEquals(Classification.REEL, guess(1080, 1920, 90_000L, "Download/Instagram", "reel_1"))
        assertEquals(Classification.REEL, guess(720, 1280, 300_000L, "TikTok", "clip_2"))
    }

    @Test
    fun importedPortraitWithinDownloadLimitIsReel() {
        assertEquals(
            Classification.REEL,
            guess(720, 1280, 300_000L, "Download", "portrait", VideoSource.IMPORTED),
        )
    }

    @Test
    fun squareAndZeroDurationAreOther() {
        assertEquals(Classification.OTHER, guess(1080, 1080, 60_000L))
        assertEquals(Classification.OTHER, guess(720, 1280, 0L))
    }

    @Test
    fun overrideBeatsHeuristic() {
        val guessed = Classification.MOVIE
        assertEquals(
            Classification.REEL,
            MediaLibrary.resolve(Classification.REEL) { guessed },
        )
        assertEquals(
            Classification.MOVIE,
            MediaLibrary.resolve(null) { guessed },
        )
    }
}
