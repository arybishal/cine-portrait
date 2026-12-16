package app.cineportrait.player.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContainerSnifferTest {

    @Test
    fun sniffsEbmlMkvAndWebmFromHeaderBytes() {
        val mkvHeader = byteArrayOf(
            0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(),
            0x01, 0x00, 0x00, 0x00,
            'm'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'r'.code.toByte(),
        )
        assertEquals("MKV", ContainerSniffer.sniffContainer(mkvHeader, "movie.bin"))

        val webmHeader = byteArrayOf(
            0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(),
            0x01, 0x00, 0x00, 0x00,
            'w'.code.toByte(), 'e'.code.toByte(), 'b'.code.toByte(), 'm'.code.toByte(),
        )
        assertEquals("WebM", ContainerSniffer.sniffContainer(webmHeader, "clip.bin"))
    }

    @Test
    fun sniffsMp4MovAviFromMagicAndExtension() {
        val mp4Header = ByteArray(16)
        "ftypisom".toByteArray(Charsets.US_ASCII).copyInto(mp4Header, 4)
        assertEquals("MP4", ContainerSniffer.sniffContainer(mp4Header, "video"))

        val movHeader = ByteArray(16)
        "ftypqt  ".toByteArray(Charsets.US_ASCII).copyInto(movHeader, 4)
        assertEquals("MOV", ContainerSniffer.sniffContainer(movHeader, "video"))

        val aviHeader = "RIFF\u0000\u0000\u0000\u0000AVI ".toByteArray(Charsets.US_ASCII)
        assertEquals("AVI", ContainerSniffer.sniffContainer(aviHeader, "video"))

        assertEquals("MKV", ContainerSniffer.sniffContainer(ByteArray(0), "sample.mkv"))
    }

    @Test
    fun formatsCodecLabelsAnd10BitStrings() {
        assertEquals("HEVC 10-bit", ContainerSniffer.videoCodecLabel("video/hevc", "hvc1.2.4.L120", true))
        assertEquals("HEVC 8-bit", ContainerSniffer.videoCodecLabel("video/hevc", "hvc1.1.6.L93", false))
        assertEquals("DTS", ContainerSniffer.audioCodecLabel("audio/vnd.dts"))
        assertEquals("E-AC3", ContainerSniffer.audioCodecLabel("audio/eac3"))
        assertTrue(ContainerSniffer.is10BitByCodecsString("hev1.2.4.L120.B0"))
        assertFalse(ContainerSniffer.is10BitByCodecsString("hev1.1.6.L93.B0"))
    }
}
