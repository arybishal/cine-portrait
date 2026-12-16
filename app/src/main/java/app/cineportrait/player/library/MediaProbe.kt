package app.cineportrait.player.library

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import org.json.JSONArray
import org.json.JSONObject

data class ProbedAudioTrack(
    val mime: String,
    val codecLabel: String,
    val language: String?,
    val channels: Int,
    val sampleRateHz: Int,
)

data class ProbedSubtitleTrack(
    val mime: String,
    val language: String?,
)

data class MediaProbeInfo(
    val container: String,
    val videoMime: String?,
    val videoCodecLabel: String,
    val videoProfile: Int?,
    val is10BitOrHdr: Boolean,
    val width: Int,
    val height: Int,
    val frameRate: Float,
    val bitrateBps: Long,
    val audioTracks: List<ProbedAudioTrack>,
    val subtitleTracks: List<ProbedSubtitleTrack>,
    val probedAtMs: Long,
    val probeError: String? = null,
) {
    val hasDualAudio: Boolean get() = audioTracks.size >= 2
    val hasEmbeddedSubtitles: Boolean get() = subtitleTracks.isNotEmpty()
}

/** Pure container & codec naming helpers (no Android runtime required). */
object ContainerSniffer {

    fun sniffContainer(header: ByteArray, fileNameOrUri: String): String {
        if (header.size >= 12) {
            // EBML: 1A 45 DF A3 (MKV / WebM)
            if (header[0] == 0x1A.toByte() && header[1] == 0x45.toByte() &&
                header[2] == 0xDF.toByte() && header[3] == 0xA3.toByte()
            ) {
                val ascii = String(header, Charsets.US_ASCII).lowercase()
                return if (ascii.contains("webm")) "WebM" else "MKV"
            }
            // RIFF .... AVI
            if (header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte() &&
                header[8] == 'A'.code.toByte() && header[9] == 'V'.code.toByte() &&
                header[10] == 'I'.code.toByte()
            ) {
                return "AVI"
            }
            // ISO BMFF: ....ftyp
            if (header[4] == 'f'.code.toByte() && header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() && header[7] == 'p'.code.toByte()
            ) {
                val brand = String(header, 8, 4, Charsets.US_ASCII).lowercase()
                return if (brand.startsWith("qt")) "MOV" else "MP4"
            }
        }
        val ext = fileNameOrUri.substringBefore('?').substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mkv" -> "MKV"
            "mp4", "m4v" -> "MP4"
            "mov" -> "MOV"
            "avi" -> "AVI"
            "webm" -> "WebM"
            "ts", "m2ts" -> "MPEG-TS"
            else -> if (ext.isNotBlank()) ext.uppercase() else "Video"
        }
    }

    fun videoCodecLabel(mime: String?, codecs: String?, is10BitOrHdr: Boolean): String {
        val m = mime?.lowercase().orEmpty()
        val c = codecs?.lowercase().orEmpty()
        return when {
            m == "video/avc" || c.startsWith("avc1") || c.startsWith("h264") -> "H.264"
            m == "video/hevc" || c.startsWith("hev1") || c.startsWith("hvc1") ->
                if (is10BitOrHdr) "HEVC 10-bit" else "HEVC 8-bit"
            m == "video/av01" || c.startsWith("av01") ->
                if (is10BitOrHdr) "AV1 10-bit" else "AV1"
            m == "video/x-vnd.on2.vp9" || m == "video/vp9" -> "VP9"
            m == "video/x-vnd.on2.vp8" || m == "video/vp8" -> "VP8"
            m == "video/mp4v-es" || m.contains("divx") || m.contains("xvid") -> "MPEG-4 (DivX)"
            m == "video/mpeg2" || m == "video/mpeg" -> "MPEG-2"
            m == "video/3gpp" -> "H.263"
            m.isNotBlank() -> m.removePrefix("video/").uppercase()
            else -> "Unknown video"
        }
    }

    fun audioCodecLabel(mime: String?): String {
        return when (val m = mime?.lowercase().orEmpty()) {
            "audio/mp4a-latm", "audio/aac" -> "AAC"
            "audio/mpeg", "audio/mpeg-L1", "audio/mpeg-L2" -> "MP3"
            "audio/ac3" -> "AC3"
            "audio/eac3", "audio/eac3-joc" -> "E-AC3"
            "audio/vnd.dts", "audio/vnd.dts.hd", "audio/dts" -> "DTS"
            "audio/true-hd" -> "TrueHD"
            "audio/opus" -> "Opus"
            "audio/vorbis" -> "Vorbis"
            "audio/flac" -> "FLAC"
            "audio/alac" -> "ALAC"
            "audio/raw" -> "PCM"
            else -> if (m.isNotBlank()) m.removePrefix("audio/").uppercase() else "Unknown audio"
        }
    }

    fun is10BitByCodecsString(codecs: String?): Boolean {
        val c = codecs?.lowercase().orEmpty()
        // HEVC Main 10 is profile 2 (e.g. hev1.2.4.L120 / hvc1.2.4.L93)
        if (Regex("^(hev1|hvc1)\\.2\\.").containsMatchIn(c)) return true
        // AV1 Main 10 / 10-bit (e.g. av01.0.08M.10)
        if (Regex("^av01\\.\\d+\\.\\d+[mh]\\.10").containsMatchIn(c)) return true
        return false
    }
}

/**
 * Header-only media prober. Uses Media3's pure-Java extractors (so MKV/MP4/AVI/MOV/WebM
 * track headers are read uniformly across Android versions) plus Android MediaExtractor
 * for codec profile / HDR transfer metadata when available. Never reads whole files.
 */
@OptIn(UnstableApi::class)
object MediaProbe {

    private const val MAX_PROBE_BYTES = 2 * 1024 * 1024L
    private const val MAX_PROBE_ITERATIONS = 400

    fun probe(
        context: Context,
        uri: Uri,
        fileNameHint: String = "",
        fallbackWidth: Int = 0,
        fallbackHeight: Int = 0,
    ): MediaProbeInfo {
        val displayName = fileNameHint.ifBlank { queryDisplayName(context, uri) ?: uri.toString() }
        val header = readHeaderBytes(context, uri)
        val container = ContainerSniffer.sniffContainer(header, displayName)

        val media3Formats = mutableListOf<Format>()
        var extractorError: String? = null
        try {
            probeWithMedia3Extractors(context, uri, media3Formats)
        } catch (e: Exception) {
            extractorError = e.message ?: e.javaClass.simpleName
        }

        // Supplement profile / HDR / bitrate from platform MediaExtractor where supported.
        val platformTracks = probeWithPlatformExtractor(context, uri)

        var videoFmt: Format? = media3Formats.firstOrNull { MimeTypes.isVideo(it.sampleMimeType) }
        val platformVideo = platformTracks.firstOrNull { it.mime.startsWith("video/") }

        val videoMime = videoFmt?.sampleMimeType ?: platformVideo?.mime
        val codecsStr = videoFmt?.codecs
        val colorTransfer = videoFmt?.colorInfo?.colorTransfer ?: platformVideo?.colorTransfer ?: Format.NO_VALUE
        val lumaBits = videoFmt?.colorInfo?.lumaBitdepth ?: Format.NO_VALUE
        val profile = platformVideo?.profile?.takeIf { it != Format.NO_VALUE }

        val is10BitOrHdr = lumaBits >= 10 ||
            colorTransfer == C.COLOR_TRANSFER_ST2084 ||
            colorTransfer == C.COLOR_TRANSFER_HLG ||
            ContainerSniffer.is10BitByCodecsString(codecsStr) ||
            is10BitByPlatformProfile(videoMime, profile)

        val width = listOfNotNull(
            videoFmt?.width?.takeIf { it > 0 },
            platformVideo?.width?.takeIf { it > 0 },
            fallbackWidth.takeIf { it > 0 },
        ).firstOrNull() ?: 0

        val height = listOfNotNull(
            videoFmt?.height?.takeIf { it > 0 },
            platformVideo?.height?.takeIf { it > 0 },
            fallbackHeight.takeIf { it > 0 },
        ).firstOrNull() ?: 0

        val frameRate = listOfNotNull(
            videoFmt?.frameRate?.takeIf { it > 0f },
            platformVideo?.frameRate?.takeIf { it > 0f },
        ).firstOrNull() ?: 0f

        val bitrate = listOfNotNull(
            videoFmt?.bitrate?.takeIf { it > 0 }?.toLong(),
            platformVideo?.bitrate?.takeIf { it > 0L },
        ).firstOrNull() ?: 0L

        val audioTracks = buildList {
            val fromMedia3 = media3Formats.filter { MimeTypes.isAudio(it.sampleMimeType) }
            if (fromMedia3.isNotEmpty()) {
                fromMedia3.forEach { f ->
                    val mime = f.sampleMimeType ?: return@forEach
                    add(
                        ProbedAudioTrack(
                            mime = mime,
                            codecLabel = ContainerSniffer.audioCodecLabel(mime),
                            language = f.language?.takeIf { it.isNotBlank() && it != "und" },
                            channels = f.channelCount.takeIf { it > 0 } ?: 0,
                            sampleRateHz = f.sampleRate.takeIf { it > 0 } ?: 0,
                        )
                    )
                }
            } else {
                platformTracks.filter { it.mime.startsWith("audio/") }.forEach { t ->
                    add(
                        ProbedAudioTrack(
                            mime = t.mime,
                            codecLabel = ContainerSniffer.audioCodecLabel(t.mime),
                            language = t.language?.takeIf { it.isNotBlank() && it != "und" },
                            channels = t.channels,
                            sampleRateHz = t.sampleRate,
                        )
                    )
                }
            }
        }

        val subtitleTracks = buildList {
            val fromMedia3 = media3Formats.filter {
                val m = it.sampleMimeType
                MimeTypes.isText(m) || m in setOf("application/pgs", "application/vobsub", "application/dvbsubs")
            }
            if (fromMedia3.isNotEmpty()) {
                fromMedia3.forEach { f ->
                    val mime = f.sampleMimeType ?: return@forEach
                    add(ProbedSubtitleTrack(mime = mime, language = f.language?.takeIf { it.isNotBlank() && it != "und" }))
                }
            } else {
                platformTracks.filter { it.mime.startsWith("text/") || it.mime.contains("sub") }.forEach { t ->
                    add(ProbedSubtitleTrack(mime = t.mime, language = t.language?.takeIf { it.isNotBlank() && it != "und" }))
                }
            }
        }

        val finalError = if (videoMime == null && audioTracks.isEmpty()) extractorError else null

        return MediaProbeInfo(
            container = container,
            videoMime = videoMime,
            videoCodecLabel = ContainerSniffer.videoCodecLabel(videoMime, codecsStr, is10BitOrHdr),
            videoProfile = profile,
            is10BitOrHdr = is10BitOrHdr,
            width = width,
            height = height,
            frameRate = frameRate,
            bitrateBps = bitrate,
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            probedAtMs = System.currentTimeMillis(),
            probeError = finalError,
        )
    }

    private fun probeWithMedia3Extractors(context: Context, uri: Uri, outFormats: MutableList<Format>) {
        val dataSource = DefaultDataSource.Factory(context).createDataSource()
        var totalBytesRead = 0L

        fun openAt(pos: Long): DefaultExtractorInput {
            runCatching { dataSource.close() }
            val spec = DataSpec.Builder().setUri(uri).setPosition(pos).build()
            val len = dataSource.open(spec)
            val totalLen = if (len != C.LENGTH_UNSET.toLong()) pos + len else C.LENGTH_UNSET.toLong()
            val reader = DataReader { buffer, offset, lengthToRead ->
                if (totalBytesRead >= MAX_PROBE_BYTES) return@DataReader C.RESULT_END_OF_INPUT
                val allowed = minOf(lengthToRead.toLong(), MAX_PROBE_BYTES - totalBytesRead).toInt()
                val n = dataSource.read(buffer, offset, allowed)
                if (n > 0) totalBytesRead += n
                n
            }
            return DefaultExtractorInput(reader, pos, totalLen)
        }

        try {
            var input = openAt(0L)
            val extractors = DefaultExtractorsFactory().createExtractors()
            var selected: Extractor? = null
            for (extractor in extractors) {
                try {
                    if (extractor.sniff(input)) {
                        selected = extractor
                        break
                    }
                } catch (_: Exception) {
                    // Try next extractor.
                } finally {
                    input.resetPeekPosition()
                }
            }
            if (selected == null) return

            input = openAt(0L)
            var ended = false
            val trackOutputs = mutableListOf<ProbeTrackOutput>()
            selected.init(object : ExtractorOutput {
                override fun track(id: Int, type: Int): TrackOutput =
                    ProbeTrackOutput().also { trackOutputs += it }

                override fun endTracks() {
                    ended = true
                }

                override fun seekMap(seekMap: SeekMap) {}
            })

            val positionHolder = PositionHolder()
            var iterations = 0
            while (iterations < MAX_PROBE_ITERATIONS && totalBytesRead < MAX_PROBE_BYTES) {
                iterations++
                if (ended && trackOutputs.isNotEmpty() && trackOutputs.all { it.format != null }) break
                val result = selected.read(input, positionHolder)
                if (result == Extractor.RESULT_END_OF_INPUT) break
                if (result == Extractor.RESULT_SEEK) {
                    input = openAt(positionHolder.position)
                }
            }
            trackOutputs.mapNotNullTo(outFormats) { it.format }
        } finally {
            try {
                dataSource.close()
            } catch (_: Exception) {
            }
        }
    }

    private class ProbeTrackOutput : TrackOutput {
        var format: Format? = null
        override fun format(format: Format) {
            this.format = format
        }

        override fun sampleData(
            input: DataReader,
            length: Int,
            allowEndOfInput: Boolean,
            sampleDataPart: Int,
        ): Int {
            val skip = ByteArray(minOf(length, 4096))
            var remaining = length
            while (remaining > 0) {
                val n = input.read(skip, 0, minOf(remaining, skip.size))
                if (n <= 0) return if (allowEndOfInput) C.RESULT_END_OF_INPUT else n
                remaining -= n
            }
            return length
        }

        override fun sampleData(
            data: androidx.media3.common.util.ParsableByteArray,
            length: Int,
            sampleDataPart: Int,
        ) {
            data.skipBytes(length)
        }

        override fun sampleMetadata(
            timeUs: Long,
            flags: Int,
            size: Int,
            offset: Int,
            cryptoData: TrackOutput.CryptoData?,
        ) {}
    }

    private data class PlatformTrack(
        val mime: String,
        val width: Int,
        val height: Int,
        val frameRate: Float,
        val bitrate: Long,
        val profile: Int,
        val colorTransfer: Int,
        val language: String?,
        val channels: Int,
        val sampleRate: Int,
    )

    private fun probeWithPlatformExtractor(context: Context, uri: Uri): List<PlatformTrack> {
        val extractor = MediaExtractor()
        val list = mutableListOf<PlatformTrack>()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                list += PlatformTrack(
                    mime = mime,
                    width = intOrDefault(fmt, MediaFormat.KEY_WIDTH, 0),
                    height = intOrDefault(fmt, MediaFormat.KEY_HEIGHT, 0),
                    frameRate = floatOrDefault(fmt, MediaFormat.KEY_FRAME_RATE, 0f),
                    bitrate = intOrDefault(fmt, MediaFormat.KEY_BIT_RATE, 0).toLong(),
                    profile = intOrDefault(fmt, MediaFormat.KEY_PROFILE, Format.NO_VALUE),
                    colorTransfer = intOrDefault(fmt, MediaFormat.KEY_COLOR_TRANSFER, Format.NO_VALUE),
                    language = runCatching { fmt.getString(MediaFormat.KEY_LANGUAGE) }.getOrNull(),
                    channels = intOrDefault(fmt, MediaFormat.KEY_CHANNEL_COUNT, 0),
                    sampleRate = intOrDefault(fmt, MediaFormat.KEY_SAMPLE_RATE, 0),
                )
            }
        } catch (_: Exception) {
            // Platform extractor fails on unsupported containers like AVI on some phones; ignored.
        } finally {
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
        return list
    }

    private fun intOrDefault(fmt: MediaFormat, key: String, fallback: Int): Int =
        if (fmt.containsKey(key)) {
            runCatching { fmt.getInteger(key) }.getOrDefault(fallback)
        } else fallback

    private fun floatOrDefault(fmt: MediaFormat, key: String, fallback: Float): Float =
        if (fmt.containsKey(key)) {
            runCatching { fmt.getFloat(key) }.getOrElse {
                runCatching { fmt.getInteger(key).toFloat() }.getOrDefault(fallback)
            }
        } else fallback

    private fun is10BitByPlatformProfile(mime: String?, profile: Int?): Boolean {
        if (profile == null) return false
        return when (mime?.lowercase()) {
            "video/hevc" -> profile == android.media.MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                profile == android.media.MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                profile == 0x2000 // HEVCProfileMain10HDR10Plus
            "video/av01" -> profile == 2 // AV1ProfileMain10
            else -> false
        }
    }

    private fun readHeaderBytes(context: Context, uri: Uri): ByteArray {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(64)
                val read = stream.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: ByteArray(0)
        } catch (_: Exception) {
            ByteArray(0)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}

/** Persistent cache for probed media metadata so library badges appear instantly on reopen. */
class ProbeCache(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("cine_portrait_probe_cache", Context.MODE_PRIVATE)

    fun get(key: String, sizeBytes: Long): MediaProbeInfo? {
        val raw = prefs.getString(cacheKey(key, sizeBytes), null) ?: return null
        return decode(raw)
    }

    fun put(key: String, sizeBytes: Long, info: MediaProbeInfo) {
        prefs.edit().putString(cacheKey(key, sizeBytes), encode(info)).apply()
    }

    private fun cacheKey(key: String, sizeBytes: Long): String = "v1:$key:$sizeBytes"

    private fun encode(info: MediaProbeInfo): String {
        val audioArr = JSONArray().apply {
            info.audioTracks.forEach { a ->
                put(
                    JSONObject()
                        .put("mime", a.mime)
                        .put("label", a.codecLabel)
                        .put("lang", a.language ?: "")
                        .put("ch", a.channels)
                        .put("sr", a.sampleRateHz),
                )
            }
        }
        val subArr = JSONArray().apply {
            info.subtitleTracks.forEach { s ->
                put(JSONObject().put("mime", s.mime).put("lang", s.language ?: ""))
            }
        }
        return JSONObject()
            .put("container", info.container)
            .put("videoMime", info.videoMime ?: "")
            .put("videoCodecLabel", info.videoCodecLabel)
            .put("videoProfile", info.videoProfile ?: -1)
            .put("is10BitOrHdr", info.is10BitOrHdr)
            .put("width", info.width)
            .put("height", info.height)
            .put("frameRate", info.frameRate.toDouble())
            .put("bitrateBps", info.bitrateBps)
            .put("audio", audioArr)
            .put("subs", subArr)
            .put("probedAtMs", info.probedAtMs)
            .put("error", info.probeError ?: "")
            .toString()
    }

    private fun decode(raw: String): MediaProbeInfo? = try {
        val obj = JSONObject(raw)
        val audioArr = obj.optJSONArray("audio") ?: JSONArray()
        val audio = (0 until audioArr.length()).map { i ->
            val a = audioArr.getJSONObject(i)
            ProbedAudioTrack(
                mime = a.getString("mime"),
                codecLabel = a.optString("label", a.getString("mime")),
                language = a.optString("lang").takeIf { it.isNotBlank() },
                channels = a.optInt("ch", 0),
                sampleRateHz = a.optInt("sr", 0),
            )
        }
        val subArr = obj.optJSONArray("subs") ?: JSONArray()
        val subs = (0 until subArr.length()).map { i ->
            val s = subArr.getJSONObject(i)
            ProbedSubtitleTrack(
                mime = s.getString("mime"),
                language = s.optString("lang").takeIf { it.isNotBlank() },
            )
        }
        val profileRaw = obj.optInt("videoProfile", -1)
        MediaProbeInfo(
            container = obj.optString("container", "Video"),
            videoMime = obj.optString("videoMime").takeIf { it.isNotBlank() },
            videoCodecLabel = obj.optString("videoCodecLabel", "Unknown video"),
            videoProfile = profileRaw.takeIf { it >= 0 },
            is10BitOrHdr = obj.optBoolean("is10BitOrHdr", false),
            width = obj.optInt("width", 0),
            height = obj.optInt("height", 0),
            frameRate = obj.optDouble("frameRate", 0.0).toFloat(),
            bitrateBps = obj.optLong("bitrateBps", 0L),
            audioTracks = audio,
            subtitleTracks = subs,
            probedAtMs = obj.optLong("probedAtMs", 0L),
            probeError = obj.optString("error").takeIf { it.isNotBlank() },
        )
    } catch (_: Exception) {
        null
    }
}
