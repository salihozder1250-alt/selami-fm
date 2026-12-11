package com.selamidanisman.selamifm

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * How loud the music is right now (0..1), read from the sound on its way to the
 * speaker. It needs no microphone permission and only looks at every 16th sample,
 * so it costs next to nothing. The sound bars move with it.
 */
@OptIn(UnstableApi::class)
object AudioLevel : TeeAudioProcessor.AudioBufferSink {
    @Volatile
    var level: Float = 0f
        private set

    private var encoding = C.ENCODING_INVALID

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.encoding = encoding
        level = 0f
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (encoding != C.ENCODING_PCM_16BIT) return
        val b = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val start = b.position()
        val samples = b.remaining() / 2
        if (samples == 0) return
        var sum = 0.0
        var n = 0
        var i = 0
        while (i < samples) {
            val v = b.getShort(start + i * 2) / 32768.0
            sum += v * v
            n++
            i += 16
        }
        val rms = sqrt(sum / n).toFloat()
        // a little loudness curve so quiet passages still move the bars
        val target = (rms * 3.2f).coerceIn(0f, 1f)
        level = if (target > level) target else level * 0.85f + target * 0.15f
    }

    fun reset() {
        level = 0f
    }
}
