package app.cineportrait.player.player

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import app.cineportrait.player.reframe.VoiceActivityTap
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.video.VideoRendererEventListener
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegAudioRenderer
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegLibrary
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegVideoRenderer

/**
 * Primary Media3 renderers factory with FFmpeg audio fallback (DTS/AC3/E-AC3/TrueHD)
 * and guarded software video fallback.
 *
 * - Default ([forceSoftwareVideo] = false): hardware video first, FFmpeg audio fallback
 *   when platform MediaCodec lacks the audio codec.
 * - Guarded software video ([forceSoftwareVideo] = true): FFmpeg video renderer first
 *   with capped thread count and frame dropping enabled.
 */
@OptIn(UnstableApi::class)
class CineRenderersFactory(
    context: Context,
    private val forceSoftwareVideo: Boolean = false,
    private val voiceTap: VoiceActivityTap? = null,
) : DefaultRenderersFactory(context) {

    init {
        setEnableDecoderFallback(true)
        setExtensionRendererMode(
            if (forceSoftwareVideo) EXTENSION_RENDERER_MODE_PREFER else EXTENSION_RENDERER_MODE_ON,
        )
    }

    /** Adds the speaker-mode voice-activity tap to the default audio processor chain. */
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
    ): AudioSink {
        val builder = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioOutputPlaybackParameters(enableAudioTrackPlaybackParams)
        voiceTap?.let { tap ->
            builder.setAudioProcessors(arrayOf<AudioProcessor>(tap))
        }
        return builder.build()
    }

    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>,
    ) {
        super.buildAudioRenderers(
            context,
            EXTENSION_RENDERER_MODE_ON,
            mediaCodecSelector,
            enableDecoderFallback,
            audioSink,
            eventHandler,
            eventListener,
            out,
        )
        if (!FfmpegLibrary.isAvailable()) return
        try {
            val renderer = FfmpegAudioRenderer(eventHandler, eventListener, audioSink)
            // Always place FFmpeg audio AFTER platform MediaCodec audio so AAC/MP3 stay
            // platform-decoded and DTS/AC3/E-AC3 fall back cleanly to FFmpeg.
            out.add(renderer)
        } catch (_: Throwable) {
            // Keep platform audio renderers if native FFmpeg fails to load.
        }
    }

    override fun buildVideoRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        eventHandler: Handler,
        eventListener: VideoRendererEventListener,
        allowedVideoJoiningTimeMs: Long,
        out: ArrayList<Renderer>,
    ) {
        val hwFirstSelector = if (forceSoftwareVideo) {
            MediaCodecSelector.DEFAULT
        } else {
            mediaCodecSelector
        }
        super.buildVideoRenderers(
            context,
            extensionRendererMode,
            hwFirstSelector,
            enableDecoderFallback,
            eventHandler,
            eventListener,
            allowedVideoJoiningTimeMs,
            out,
        )
        if (!FfmpegLibrary.isAvailable()) return
        try {
            val cappedThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
            val ffmpegVideo = FfmpegVideoRenderer(
                allowedVideoJoiningTimeMs,
                eventHandler,
                eventListener,
                MAX_DROPPED_FRAMES_TO_NOTIFY,
                cappedThreads,
                4,
                4,
            )
            if (forceSoftwareVideo) {
                out.add(0, ffmpegVideo)
            } else {
                out.add(ffmpegVideo)
            }
        } catch (_: Throwable) {
            // Keep MediaCodec video renderers if FFmpeg video fails to instantiate.
        }
    }

    private companion object {
        const val MAX_DROPPED_FRAMES_TO_NOTIFY = 50
    }
}
