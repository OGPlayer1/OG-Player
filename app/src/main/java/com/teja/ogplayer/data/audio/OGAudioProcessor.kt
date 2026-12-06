package com.teja.ogplayer.data.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.floor

// Input (16/24/32-bit or float) -> Float32 DSP -> 16-bit output (TPDF dither only when DSP touched the signal).
@OptIn(UnstableApi::class)
class OGAudioProcessor : BaseAudioProcessor() {

    private val chain = DspChain()
    private var enc = C.ENCODING_INVALID
    private var ch = 2
    private var bytesPer = 2
    private var scratch = FloatArray(0)
    private var rng = 0x2545F491

    override fun onConfigure(f: AudioFormat): AudioFormat {
        if (com.teja.ogplayer.data.settings.AppSettings.bitPerfectAudio) return AudioFormat.NOT_SET
        if (f.channelCount !in 1..2) return AudioFormat.NOT_SET
        bytesPer = when (f.encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return AudioFormat.NOT_SET
        }
        enc = f.encoding
        ch = f.channelCount
        chain.configure(f.sampleRate, ch)
        DspSpectrum.configure(f.sampleRate)
        return AudioFormat(f.sampleRate, ch, C.ENCODING_PCM_16BIT)
    }

    // Seek / track change: reverb tail, filter memory, limiter history clear
    override fun onFlush() {
        chain.flush()
    }

    private fun rnd(): Float {
        rng = rng xor (rng shl 13); rng = rng xor (rng ushr 17); rng = rng xor (rng shl 5)
        return (rng ushr 8) / 16777216f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val frames = inputBuffer.remaining() / (bytesPer * ch)
        if (frames == 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }
        val total = frames * ch
        val out = replaceOutputBuffer(total * 2)
        val params = DspEngine.audioSnapshot

        if (scratch.size < total) scratch = FloatArray(total)
        val s = scratch
        when (enc) {
            C.ENCODING_PCM_16BIT -> for (i in 0 until total) s[i] = inputBuffer.short / 32768f
            C.ENCODING_PCM_24BIT -> for (i in 0 until total) {
                val v = (inputBuffer.get().toInt() and 0xFF) or
                        ((inputBuffer.get().toInt() and 0xFF) shl 8) or
                        (inputBuffer.get().toInt() shl 16)
                s[i] = v / 8388608f
            }
            C.ENCODING_PCM_32BIT -> for (i in 0 until total) s[i] = inputBuffer.int / 2147483648f
            else -> for (i in 0 until total) s[i] = inputBuffer.float
        }

        val bypass = params.neutral && chain.idle
        if (bypass) chain.delayOnly(s, frames) else chain.process(s, frames)
        for (i in 0 until frames) DspSpectrum.feed(s[i * ch])

        // 16-bit flat = bit-exact (float roundtrip exact, no dither)
        val dither = !(bypass && enc == C.ENCODING_PCM_16BIT)
        for (i in 0 until total) {
            val v = s[i] * 32768f + (if (dither) rnd() - rnd() else 0f)
            val q = floor(v + 0.5f).coerceIn(-32768f, 32767f)
            out.putShort(q.toInt().toShort())
        }
        out.flip()
    }
}