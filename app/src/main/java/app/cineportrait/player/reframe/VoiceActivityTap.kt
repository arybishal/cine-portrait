package app.cineportrait.player.reframe

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.sqrt

/**
 * Pass-through audio processor that measures the RMS level of the decoded PCM on the
 * playback thread. Speaker mode combines this voice-activity signal with per-face mouth
 * movement. No microphone, no permission, no extra decode pass, no new dependency.
 */
@OptIn(UnstableApi::class)
class VoiceActivityTap : BaseAudioProcessor() {

    @Volatile
    var rms: Float = 0f
        private set

    private var encoding: Int = C.ENCODING_INVALID

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        encoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun onFlush() {
        rms = 0f
    }

    override fun onReset() {
        rms = 0f
        encoding = C.ENCODING_INVALID
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val length = inputBuffer.remaining()
        if (length <= 0) return
        val start = inputBuffer.position()
        val measured = measureRms(inputBuffer, start, length)
        inputBuffer.position(start)
        val out = replaceOutputBuffer(length)
        out.put(inputBuffer)
        out.flip()
        inputBuffer.position(start + length)
        rms = measured
    }

    private fun measureRms(buf: ByteBuffer, start: Int, length: Int): Float = when (encoding) {
        C.ENCODING_PCM_16BIT -> {
            val samples = length / 2
            if (samples <= 0) return 0f
            var sum = 0.0
            var i = 0
            while (i < samples) {
                val s = buf.getShort(start + i * 2).toDouble() / 32768.0
                sum += s * s
                i++
            }
            sqrt(sum / samples).toFloat()
        }
        C.ENCODING_PCM_FLOAT -> {
            val samples = length / 4
            if (samples <= 0) return 0f
            var sum = 0.0
            var i = 0
            while (i < samples) {
                val s = buf.getFloat(start + i * 4).toDouble()
                sum += s * s
                i++
            }
            sqrt(sum / samples).toFloat()
        }
        C.ENCODING_PCM_8BIT -> {
            var sum = 0.0
            var i = 0
            while (i < length) {
                val s = ((buf.get(start + i).toInt() and 0xFF) - 128) / 128.0
                sum += s * s
                i++
            }
            sqrt(sum / length).toFloat()
        }
        else -> 0f
    }
}
