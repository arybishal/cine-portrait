package app.cineportrait.player.player

import app.cineportrait.player.library.MediaProbeInfo
import app.cineportrait.player.library.ProbedAudioTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreflightTest {

    private fun lowEndPhoneCaps(ffmpegAvailable: Boolean = true): CodecSupportSnapshot =
        CodecSupportSnapshot(
            videoDecoders = mapOf(
                "video/avc" to listOf(
                    VideoDecoderCapability(
                        name = "OMX.qcom.video.decoder.avc",
                        isHardware = true,
                        maxWidth = 1920,
                        maxHeight = 1080,
                        maxFrameRate = 30.0,
                        supports10Bit = false,
                    )
                ),
                "video/hevc" to listOf(
                    VideoDecoderCapability(
                        name = "OMX.qcom.video.decoder.hevc",
                        isHardware = true,
                        maxWidth = 1920,
                        maxHeight = 1080,
                        maxFrameRate = 30.0,
                        supports10Bit = false,
                    )
                ),
            ),
            audioDecoders = setOf("audio/mp4a-latm", "audio/mpeg"),
            ffmpegAvailable = ffmpegAvailable,
            ffmpegSupportedMimes = if (ffmpegAvailable) {
                setOf("audio/ac3", "audio/eac3", "audio/vnd.dts", "video/avc", "video/hevc", "video/av01")
            } else {
                emptySet()
            },
        )

    private fun probe(
        container: String = "MKV",
        videoMime: String? = "video/avc",
        videoLabel: String = "H.264",
        is10Bit: Boolean = false,
        width: Int = 1920,
        height: Int = 1080,
        audioMimes: List<String> = listOf("audio/mp4a-latm"),
    ): MediaProbeInfo = MediaProbeInfo(
        container = container,
        videoMime = videoMime,
        videoCodecLabel = videoLabel,
        videoProfile = null,
        is10BitOrHdr = is10Bit,
        width = width,
        height = height,
        frameRate = 24f,
        bitrateBps = 4_000_000L,
        audioTracks = audioMimes.map { ProbedAudioTrack(it, it, "eng", 2, 48000) },
        subtitleTracks = emptyList(),
        probedAtMs = 0L,
    )

    @Test
    fun hwH264WithAacPlaysSmoothly() {
        val result = PreflightChecker.evaluate(probe(), lowEndPhoneCaps())
        assertEquals(LibraryBadge.PLAYS_SMOOTHLY, result.badge)
        assertEquals(VideoDecodePath.HW_MEDIACODEC, result.videoPath)
        assertEquals(AudioDecodePath.PLATFORM, result.audioPath)
        assertFalse(result.reframeReduced)
    }

    @Test
    fun hwH264WithDtsUsesFfmpegAudioAndKeepsVideoHw() {
        val result = PreflightChecker.evaluate(
            probe(audioMimes = listOf("audio/vnd.dts")),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.PLAYS_SMOOTHLY, result.badge)
        assertEquals(VideoDecodePath.HW_MEDIACODEC, result.videoPath)
        assertEquals(AudioDecodePath.FFMPEG_AUDIO, result.audioPath)
        assertTrue(result.reason.contains("FFmpeg"))
    }

    @Test
    fun portrait1080pFits1920x1080HardwareDecoder() {
        val result = PreflightChecker.evaluate(
            probe(width = 1080, height = 1920),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.PLAYS_SMOOTHLY, result.badge)
        assertEquals(VideoDecodePath.HW_MEDIACODEC, result.videoPath)
    }

    @Test
    fun hevc10BitWithout10BitHwUsesGuardedSoftwareFallback() {
        val result = PreflightChecker.evaluate(
            probe(videoMime = "video/hevc", videoLabel = "HEVC 10-bit", is10Bit = true),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.MORE_BATTERY, result.badge)
        assertEquals(VideoDecodePath.SW_FFMPEG, result.videoPath)
        assertTrue(result.reframeReduced)
        assertTrue(result.allowFrameDrop)
    }

    @Test
    fun fourKOn1080pHwDecoderUsesGuardedSoftwareFallback() {
        val result = PreflightChecker.evaluate(
            probe(width = 3840, height = 2160),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.MORE_BATTERY, result.badge)
        assertEquals(VideoDecodePath.SW_FFMPEG, result.videoPath)
        assertTrue(result.reframeReduced)
    }

    @Test
    fun unsupportedDivxWithSupportedAudioReportsSoundOnly() {
        val result = PreflightChecker.evaluate(
            probe(container = "AVI", videoMime = "video/mp4v-es", videoLabel = "MPEG-4 (DivX)"),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.SOUND_ONLY, result.badge)
        assertEquals(VideoDecodePath.UNSUPPORTED, result.videoPath)
        assertEquals(AudioDecodePath.PLATFORM, result.audioPath)
        assertTrue(result.reason.contains("MPEG-4 (DivX)"))
    }

    @Test
    fun unsupportedVideoAndAudioReportsCannotPlayWithCodecName() {
        val result = PreflightChecker.evaluate(
            probe(
                container = "AVI",
                videoMime = "video/x-ms-wmv",
                videoLabel = "WMV",
                audioMimes = listOf("audio/x-ms-wma"),
            ),
            lowEndPhoneCaps(),
        )
        assertEquals(LibraryBadge.CANNOT_PLAY, result.badge)
        assertFalse(result.canStartPlayback)
        assertTrue(result.reason.contains("WMV"))
    }

    @Test
    fun rememberedSoftwareFallbackSwitchesPathAndBadge() {
        val result = PreflightChecker.evaluate(
            probe(),
            lowEndPhoneCaps(),
            forceSoftwareVideo = true,
        )
        assertEquals(LibraryBadge.MORE_BATTERY, result.badge)
        assertEquals(VideoDecodePath.SW_FFMPEG, result.videoPath)
        assertTrue(result.reframeReduced)
    }
}
