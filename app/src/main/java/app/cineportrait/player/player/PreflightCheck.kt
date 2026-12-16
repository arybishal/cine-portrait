package app.cineportrait.player.player

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import app.cineportrait.player.library.ContainerSniffer
import app.cineportrait.player.library.MediaProbeInfo
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary

/** Plain-language library badge shown before the user taps play (DESIGN.md §10.3). */
enum class LibraryBadge(val label: String) {
    PLAYS_SMOOTHLY("Plays smoothly"),
    MORE_BATTERY("May use more battery"),
    SOUND_ONLY("Sound only on this phone"),
    CANNOT_PLAY("Unsupported codec"),
}

enum class VideoDecodePath {
    HW_MEDIACODEC,
    SW_MEDIACODEC,
    SW_FFMPEG,
    UNSUPPORTED,
}

enum class AudioDecodePath {
    PLATFORM,
    FFMPEG_AUDIO,
    NONE,
    UNSUPPORTED,
}

data class VideoDecoderCapability(
    val name: String,
    val isHardware: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxFrameRate: Double,
    val supports10Bit: Boolean,
)

data class CodecSupportSnapshot(
    val videoDecoders: Map<String, List<VideoDecoderCapability>>,
    val audioDecoders: Set<String>,
    val ffmpegAvailable: Boolean,
    val ffmpegSupportedMimes: Set<String>,
) {
    fun supportsAudioPlatform(mime: String): Boolean =
        audioDecoders.contains(mime.lowercase())

    fun supportsFfmpeg(mime: String): Boolean =
        ffmpegAvailable && ffmpegSupportedMimes.contains(mime.lowercase())
}

data class PreflightResult(
    val badge: LibraryBadge,
    val videoPath: VideoDecodePath,
    val audioPath: AudioDecodePath,
    val reason: String,
    val reframeReduced: Boolean,
    val allowFrameDrop: Boolean,
    val audioCodecSummary: String,
) {
    val canStartPlayback: Boolean
        get() = badge != LibraryBadge.CANNOT_PLAY
}

/** Queries Android MediaCodecList + FFmpeg library capabilities once and caches them. */
object DeviceCodecCapabilities {

    @Volatile
    private var cached: CodecSupportSnapshot? = null

    private val probeMimesForFfmpeg = listOf(
        "audio/ac3",
        "audio/eac3",
        "audio/eac3-joc",
        "audio/vnd.dts",
        "audio/vnd.dts.hd",
        "audio/true-hd",
        "audio/mpeg",
        "audio/mp4a-latm",
        "audio/opus",
        "audio/vorbis",
        "audio/flac",
        "audio/alac",
        "video/avc",
        "video/hevc",
        "video/av01",
        "video/x-vnd.on2.vp9",
        "video/x-vnd.on2.vp8",
        "video/mpeg2",
    )

    fun snapshot(): CodecSupportSnapshot {
        cached?.let { return it }
        val built = buildSnapshot()
        cached = built
        return built
    }

    private fun buildSnapshot(): CodecSupportSnapshot {
        val videoMap = mutableMapOf<String, MutableList<VideoDecoderCapability>>()
        val audioSet = mutableSetOf<String>()

        val codecs = try {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        } catch (_: Exception) {
            emptyArray()
        }

        for (info in codecs) {
            if (info.isEncoder) continue
            val isHardware = isHardwareCodec(info)
            for (rawType in info.supportedTypes) {
                val mime = rawType.lowercase()
                if (mime.startsWith("audio/")) {
                    audioSet += mime
                } else if (mime.startsWith("video/")) {
                    val caps = runCatching { info.getCapabilitiesForType(rawType) }.getOrNull()
                    val vCaps = caps?.videoCapabilities
                    val maxW = vCaps?.supportedWidths?.upper ?: 1920
                    val maxH = vCaps?.supportedHeights?.upper ?: 1080
                    val maxFps = vCaps?.supportedFrameRates?.upper?.toDouble() ?: 60.0
                    val supports10Bit = has10BitProfile(mime, caps?.profileLevels)
                    videoMap.getOrPut(mime) { mutableListOf() }.add(
                        VideoDecoderCapability(
                            name = info.name,
                            isHardware = isHardware,
                            maxWidth = maxW,
                            maxHeight = maxH,
                            maxFrameRate = maxFps,
                            supports10Bit = supports10Bit,
                        )
                    )
                }
            }
        }

        val ffmpegAvailable = try {
            FfmpegLibrary.isAvailable()
        } catch (_: Throwable) {
            false
        }
        val ffmpegMimes = if (ffmpegAvailable) {
            probeMimesForFfmpeg.filter { mime ->
                runCatching { FfmpegLibrary.supportsFormat(mime) }.getOrDefault(false)
            }.toSet()
        } else {
            emptySet()
        }

        return CodecSupportSnapshot(
            videoDecoders = videoMap,
            audioDecoders = audioSet,
            ffmpegAvailable = ffmpegAvailable,
            ffmpegSupportedMimes = ffmpegMimes,
        )
    }

    private fun isHardwareCodec(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return !info.isSoftwareOnly
        }
        val name = info.name.lowercase()
        return !name.startsWith("omx.google.") &&
            !name.startsWith("c2.android.") &&
            !name.contains(".sw.")
    }

    private fun has10BitProfile(mime: String, profiles: Array<MediaCodecInfo.CodecProfileLevel>?): Boolean {
        if (profiles.isNullOrEmpty()) return false
        return when (mime) {
            "video/hevc" -> profiles.any {
                it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                    it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                    it.profile == 0x2000
            }
            "video/av01" -> profiles.any {
                it.profile == 2 || it.profile == 0x1000 || it.profile == 0x2000
            }
            else -> false
        }
    }
}

/**
 * Evaluates a probed file against device codec capabilities.
 * Kept pure so every branch in DESIGN.md §10.3 is unit-testable.
 */
object PreflightChecker {

    fun evaluate(
        probe: MediaProbeInfo,
        caps: CodecSupportSnapshot,
        forceSoftwareVideo: Boolean = false,
    ): PreflightResult {
        val videoMime = probe.videoMime?.lowercase()

        // 1. Evaluate audio paths across all tracks.
        val audioSummary = if (probe.audioTracks.isEmpty()) {
            "No audio"
        } else {
            probe.audioTracks.joinToString(", ") { it.codecLabel }
        }
        val audioPath = when {
            probe.audioTracks.isEmpty() -> AudioDecodePath.NONE
            probe.audioTracks.any { caps.supportsAudioPlatform(it.mime) } -> AudioDecodePath.PLATFORM
            probe.audioTracks.any { caps.supportsFfmpeg(it.mime) } -> AudioDecodePath.FFMPEG_AUDIO
            else -> AudioDecodePath.UNSUPPORTED
        }

        // 2. Evaluate video path (HW first, guarded SW fallback, or honest unsupported).
        val videoPath: VideoDecodePath
        val videoReason: String

        if (videoMime == null) {
            videoPath = VideoDecodePath.UNSUPPORTED
            videoReason = if (probe.probeError != null) {
                "Cannot read ${probe.container} video stream (${probe.probeError})"
            } else {
                "No video stream found in this ${probe.container} file"
            }
        } else {
            val decoders = caps.videoDecoders[videoMime].orEmpty()
            val hwCapable = decoders.any { it.isHardware && matchesFormat(it, probe) }
            val swMediaCodecCapable = decoders.any { !it.isHardware && matchesFormat(it, probe) }
            val ffmpegVideoCapable = caps.supportsFfmpeg(videoMime)

            when {
                forceSoftwareVideo && (ffmpegVideoCapable || swMediaCodecCapable) -> {
                    videoPath = if (ffmpegVideoCapable) VideoDecodePath.SW_FFMPEG else VideoDecodePath.SW_MEDIACODEC
                    videoReason = "Software decoder remembered for ${probe.videoCodecLabel} after previous recovery"
                }
                hwCapable -> {
                    videoPath = VideoDecodePath.HW_MEDIACODEC
                    videoReason = "${probe.videoCodecLabel} hardware video"
                }
                ffmpegVideoCapable || swMediaCodecCapable -> {
                    videoPath = if (ffmpegVideoCapable) VideoDecodePath.SW_FFMPEG else VideoDecodePath.SW_MEDIACODEC
                    val sizeNote = if (probe.width >= 3840 || probe.height >= 2160) {
                        "${probe.width}×${probe.height} 4K "
                    } else ""
                    videoReason = "$sizeNote${probe.videoCodecLabel} has no compatible hardware decoder — using guarded software decode"
                }
                else -> {
                    videoPath = VideoDecodePath.UNSUPPORTED
                    videoReason = "Video codec ${probe.videoCodecLabel} (${probe.container}) is not supported on this phone"
                }
            }
        }

        // 3. Combine video + audio into plain-language badge and explanation.
        val audioNote = when (audioPath) {
            AudioDecodePath.PLATFORM -> "$audioSummary audio"
            AudioDecodePath.FFMPEG_AUDIO -> "$audioSummary via FFmpeg audio fallback"
            AudioDecodePath.NONE -> "no audio track"
            AudioDecodePath.UNSUPPORTED -> "$audioSummary audio unsupported"
        }

        val badge: LibraryBadge
        val reason: String
        val reframeReduced: Boolean
        val allowFrameDrop: Boolean

        when {
            videoPath == VideoDecodePath.UNSUPPORTED &&
                (audioPath == AudioDecodePath.PLATFORM || audioPath == AudioDecodePath.FFMPEG_AUDIO) -> {
                badge = LibraryBadge.SOUND_ONLY
                reason = "$videoReason. $audioNote plays."
                reframeReduced = false
                allowFrameDrop = false
            }
            videoPath == VideoDecodePath.UNSUPPORTED -> {
                badge = LibraryBadge.CANNOT_PLAY
                reason = if (audioPath == AudioDecodePath.UNSUPPORTED) {
                    "$videoReason; $audioNote."
                } else {
                    "$videoReason."
                }
                reframeReduced = false
                allowFrameDrop = false
            }
            videoPath == VideoDecodePath.SW_FFMPEG || videoPath == VideoDecodePath.SW_MEDIACODEC -> {
                badge = LibraryBadge.MORE_BATTERY
                reason = "$videoReason · $audioNote."
                reframeReduced = true
                allowFrameDrop = true
            }
            audioPath == AudioDecodePath.UNSUPPORTED -> {
                // HW video works, audio codec unsupported even by FFmpeg -> video plays silent, warn clearly.
                badge = LibraryBadge.MORE_BATTERY
                reason = "$videoReason plays, but $audioNote."
                reframeReduced = false
                allowFrameDrop = false
            }
            else -> {
                badge = LibraryBadge.PLAYS_SMOOTHLY
                reason = "$videoReason · $audioNote."
                reframeReduced = false
                allowFrameDrop = false
            }
        }

        return PreflightResult(
            badge = badge,
            videoPath = videoPath,
            audioPath = audioPath,
            reason = reason,
            reframeReduced = reframeReduced,
            allowFrameDrop = allowFrameDrop,
            audioCodecSummary = audioSummary,
        )
    }

    private fun matchesFormat(cap: VideoDecoderCapability, probe: MediaProbeInfo): Boolean {
        if (probe.is10BitOrHdr && !cap.supports10Bit) return false
        if (probe.width > 0 && probe.height > 0) {
            val fileLong = maxOf(probe.width, probe.height)
            val fileShort = minOf(probe.width, probe.height)
            val capLong = maxOf(cap.maxWidth, cap.maxHeight)
            val capShort = minOf(cap.maxWidth, cap.maxHeight)
            if (fileLong > capLong || fileShort > capShort) return false
        }
        return true
    }

    /** Formats a human-readable codec name from a MIME string for error messages. */
    fun friendlyVideoCodec(mime: String?): String =
        ContainerSniffer.videoCodecLabel(mime, null, false)
}
