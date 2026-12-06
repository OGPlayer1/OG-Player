package com.teja.ogplayer.data.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

object DspMeters {
    @Volatile var grDb = 0f
    @Volatile var peakDb = -90f
    @Volatile var clipAtMs = 0L
    @Volatile var sampleRate = 48000
}

object DspMath {
    val centers = doubleArrayOf(31.25, 62.5, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
    const val EQ_Q = 1.2

    // Tone design (max dB at 100%)

    const val BASS_MUD_DB = 2.0
    const val TREB_PRES_DB = 2.5
    const val TREB_SIB_DB = 0.0


    const val HEADROOM_FRACTION = 1.0

    fun identity(o: DoubleArray) { o[0] = 1.0; o[1] = 0.0; o[2] = 0.0; o[3] = 0.0; o[4] = 0.0 }

    fun peakInto(o: DoubleArray, fs: Double, f0: Double, gDb: Double, q: Double) {
        val a = 10.0.pow(gDb / 40.0)
        val w = 2 * PI * f0 / fs
        val al = sin(w) / (2 * q)
        val c = cos(w)
        norm(o, 1 + al * a, -2 * c, 1 - al * a, 1 + al / a, -2 * c, 1 - al / a)
    }

    fun lowShelfInto(o: DoubleArray, fs: Double, f0: Double, gDb: Double, s: Double = 1.0) {
        val a = 10.0.pow(gDb / 40.0)
        val w = 2 * PI * f0 / fs
        val c = cos(w)
        val al = sin(w) / 2 * sqrt((a + 1 / a) * (1 / s - 1) + 2)
        val t = 2 * sqrt(a) * al
        norm(
            o,
            a * ((a + 1) - (a - 1) * c + t), 2 * a * ((a - 1) - (a + 1) * c), a * ((a + 1) - (a - 1) * c - t),
            (a + 1) + (a - 1) * c + t, -2 * ((a - 1) + (a + 1) * c), (a + 1) + (a - 1) * c - t
        )
    }

    fun highShelfInto(o: DoubleArray, fs: Double, f0: Double, gDb: Double, s: Double = 1.0) {
        val a = 10.0.pow(gDb / 40.0)
        val w = 2 * PI * f0 / fs
        val c = cos(w)
        val al = sin(w) / 2 * sqrt((a + 1 / a) * (1 / s - 1) + 2)
        val t = 2 * sqrt(a) * al
        norm(
            o,
            a * ((a + 1) + (a - 1) * c + t), -2 * a * ((a - 1) + (a + 1) * c), a * ((a + 1) + (a - 1) * c - t),
            (a + 1) - (a - 1) * c + t, 2 * ((a - 1) - (a + 1) * c), (a + 1) - (a - 1) * c - t
        )
    }

    // UI (non-realtime) wrappers
    fun peaking(fs: Double, f0: Double, gDb: Double, q: Double) =
        DoubleArray(5).also { peakInto(it, fs, f0, gDb, q) }


    private fun norm(o: DoubleArray, b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) {
        o[0] = b0 / a0; o[1] = b1 / a0; o[2] = b2 / a0; o[3] = a1 / a0; o[4] = a2 / a0
    }

    fun magDb(c: DoubleArray, fs: Double, f: Double): Double {
        val w = 2 * PI * f / fs
        val nr = c[0] + c[1] * cos(w) + c[2] * cos(2 * w)
        val ni = -(c[1] * sin(w) + c[2] * sin(2 * w))
        val dr = 1 + c[3] * cos(w) + c[4] * cos(2 * w)
        val di = -(c[3] * sin(w) + c[4] * sin(2 * w))
        return 10 * log10((nr * nr + ni * ni) / (dr * dr + di * di))
    }
}

/** Target coefficients glide smoothly to prevent zipper noise and audio clicks. */
internal class Biquad {
    private val cur = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0)
    val tgt = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0)
    private val z1 = DoubleArray(2)
    private val z2 = DoubleArray(2)

    fun snap() { for (i in 0..4) cur[i] = tgt[i] }
    fun reset() { z1.fill(0.0); z2.fill(0.0) }

    /** true = already settled. (Denominator interpolation between 2 stable sets stays stable.) */
    fun glide(alpha: Double): Boolean {
        var d = 0.0
        for (i in 0..4) {
            val e = tgt[i] - cur[i]
            cur[i] += e * alpha
            if (abs(e) > d) d = abs(e)
        }
        if (d < 1e-9) { snap(); return true }
        return false
    }

    fun process(x: Double, ch: Int): Double {
        val y = cur[0] * x + z1[ch]
        z1[ch] = cur[1] * x - cur[3] * y + z2[ch]
        z2[ch] = cur[2] * x - cur[4] * y
        return y
    }
}

internal class Reverb(private val sr: Int) {
    private class Comb(n: Int) { val buf = FloatArray(n); var pos = 0; var store = 0f }
    private class AllP(n: Int) { val buf = FloatArray(n); var pos = 0 }

    private val sc = sr / 44100.0
    private val combBase = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
    private val apBase = intArrayOf(556, 441, 341, 225)
    private val combL = Array(8) { Comb(max(8, (combBase[it] * sc).toInt())) }
    private val combR = Array(8) { Comb(max(8, ((combBase[it] + 23) * sc).toInt())) }
    private val apL = Array(4) { AllP(max(8, (apBase[it] * sc).toInt())) }
    private val apR = Array(4) { AllP(max(8, ((apBase[it] + 23) * sc).toInt())) }
    private val pd = FloatArray((0.1 * sr).toInt() + 2)
    private var pdPos = 0
    private var lpL = 0f
    private var lpR = 0f
    private var hpState = 0f
    private val hpCoef = (1.0 - exp(-2.0 * PI * 180.0 / sr)).toFloat()

    private var feedback = 0.84f
    private var damp = 0.2f
    private var lpCoef = 0f
    private var pdSamples = 0
    private var pdMix = 0f
    var wet = 0.4f
    var dry = 1f

    fun clear() {
        for (c in combL) { c.buf.fill(0f); c.store = 0f }
        for (c in combR) { c.buf.fill(0f); c.store = 0f }
        for (a in apL) a.buf.fill(0f)
        for (a in apR) a.buf.fill(0f)
        pd.fill(0f)
        lpL = 0f; lpR = 0f; hpState = 0f
    }

    fun configure(p: DspParams) {
        feedback = (0.7f + 0.28f * p.rvSize) * (1f - 0.45f * p.rvFade)
        damp = p.rvDamp * 0.4f
        lpCoef = if (p.rvFilter <= 0.01f) 0f
        else exp(-2.0 * PI * (20000.0 * (1500.0 / 20000.0).pow(p.rvFilter.toDouble())) / sr).toFloat()
        pdSamples = (p.rvPreDelay * 0.1 * sr).toInt().coerceIn(0, pd.size - 1)
        pdMix = p.rvPreMix
        wet = p.rvMix * 1.5f // Previously 2.4
        dry = 1f - 0.25f * p.rvMix
    }

    fun process(l: Float, r: Float, out: FloatArray) {
        pd[pdPos] = (l + r) * 0.5f
        var rd = pdPos - pdSamples
        if (rd < 0) rd += pd.size
        val delayed = pd[rd]
        if (++pdPos == pd.size) pdPos = 0

        // 180 Hz high-pass on reverb input: bass
        hpState += hpCoef * (delayed - hpState)
        val inp = (delayed - hpState) * 0.03f

        var sl = 0f
        var sr2 = 0f
        for (c in combL) {
            val o = c.buf[c.pos]
            c.store = o * (1f - damp) + c.store * damp
            c.buf[c.pos] = inp + c.store * feedback
            if (++c.pos == c.buf.size) c.pos = 0
            sl += o
        }
        for (c in combR) {
            val o = c.buf[c.pos]
            c.store = o * (1f - damp) + c.store * damp
            c.buf[c.pos] = inp + c.store * feedback
            if (++c.pos == c.buf.size) c.pos = 0
            sr2 += o
        }
        for (a in apL) {
            val bo = a.buf[a.pos]; val o = -sl + bo
            a.buf[a.pos] = sl + bo * 0.5f
            if (++a.pos == a.buf.size) a.pos = 0
            sl = o
        }
        for (a in apR) {
            val bo = a.buf[a.pos]; val o = -sr2 + bo
            a.buf[a.pos] = sr2 + bo * 0.5f
            if (++a.pos == a.buf.size) a.pos = 0
            sr2 = o
        }
        lpL = lpL * lpCoef + sl * (1f - lpCoef)
        lpR = lpR * lpCoef + sr2 * (1f - lpCoef)
        out[0] = lpL + delayed * pdMix * 0.7f
        out[1] = lpR + delayed * pdMix * 0.7f
    }
}

object DspSpectrum {
    const val N = 1024
    const val BANDS = 32
    @Volatile var bands = FloatArray(BANDS)
    @Volatile var updatedMs = 0L

    private val buf = FloatArray(N)
    private var pos = 0
    private var sr = 48000
    private val re = DoubleArray(N)
    private val im = DoubleArray(N)
    private val win = DoubleArray(N) { 0.5 - 0.5 * cos(2 * PI * it / (N - 1)) }
    private val smooth = FloatArray(BANDS)
    private val outs = arrayOf(FloatArray(BANDS), FloatArray(BANDS))   // no per-FFT allocation
    private var outIdx = 0

    fun configure(rate: Int) { sr = rate; pos = 0 }

    fun feed(x: Float) {
        buf[pos++] = x
        if (pos == N) { pos = 0; compute() }
    }

    private fun compute() {
        for (i in 0 until N) { re[i] = buf[i] * win[i]; im[i] = 0.0 }
        var j = 0
        for (i in 1 until N) {
            var bit = N shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= N) {
            val ang = -2 * PI / len
            val wr = cos(ang); val wi = sin(ang)
            var i = 0
            while (i < N) {
                var cr = 1.0; var ci = 0.0
                for (k in 0 until len / 2) {
                    val a = i + k; val b = a + len / 2
                    val vr = re[b] * cr - im[b] * ci
                    val vi = re[b] * ci + im[b] * cr
                    re[b] = re[a] - vr; im[b] = im[a] - vi
                    re[a] += vr; im[a] += vi
                    val ncr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr; cr = ncr
                }
                i += len
            }
            len = len shl 1
        }
        val binW = sr.toDouble() / N
        outIdx = outIdx xor 1
        val out = outs[outIdx]
        for (b in 0 until BANDS) {
            val f0 = 30.0 * (16000.0 / 30.0).pow(b / BANDS.toDouble())
            val f1 = 30.0 * (16000.0 / 30.0).pow((b + 1) / BANDS.toDouble())
            val lo = (f0 / binW).toInt().coerceIn(1, N / 2 - 1)
            val hi = (f1 / binW).toInt().coerceIn(lo, N / 2 - 1)
            var m = 0.0
            for (k in lo..hi) m = max(m, sqrt(re[k] * re[k] + im[k] * im[k]))
            val db = 20 * log10(m / (N / 4.0) + 1e-9)
            val v = ((db + 70) / 70).toFloat().coerceIn(0f, 1f)
            smooth[b] = if (v > smooth[b]) v else smooth[b] * 0.82f + v * 0.18f
            out[b] = smooth[b]
        }
        bands = out
        updatedMs = System.currentTimeMillis()
    }
}

internal class DspChain {
    private var sr = 48000
    private var channels = 2
    private var applied: DspParams? = null
    private var bypassed = false

    private val eqF = Array(10) { Biquad() }
    private val toneF = Array(6) { Biquad() }
    private var wEq = 0f; private var wTone = 0f
    private var tEq = 0f; private var tTone = 0f
    private var wStep = 0.0003f
    private var coefAlpha = 0.08
    private var blk = 0
    private var settled = true

    private var preTarget = 1f
    private var preGain = 1f

    private var stereoGT = 1f; private var stereoG = 1f
    private var sideLp = 0f; private var sideA = 0.02f
    private var monoOn = false; private var monoW = 0f
    private var glT = 1f; private var grT = 1f; private var gl = 1f; private var gr = 1f

    private var reverb: Reverb? = null
    private var reverbOn = false
    private var rvIn = 0f; private var rvG = 0f
    private var rvOutStep = 0.00005f
    private var rvDirty = false
    private val rvOut = FloatArray(2)

    // Limiter: fixed lookahead W (latency = W-1), attack = averaging length avgN <= W.
    private var limOn = true
    private var thr = 0.89f
    private var ceil = 0.97f
    private var rel = 0.0005f
    private var limG = 1f
    private var win = 16
    private var avgN = 16
    private var dlPos = 0
    private var dlL = FloatArray(16)
    private var dlR = FloatArray(16)
    private var hist = FloatArray(16)
    private var histPos = 0
    private var avgSum = 16.0
    private var dqV = FloatArray(18)
    private var dqI = LongArray(18)
    private var dqHead = 0
    private var dqLen = 0
    private var tIdx = 0L

    private val loudF = Array(2) { Biquad() }
    private var wLoud = 0f; private var tLoud = 0f
    private var appliedVol = -1f
    private var boostT = 1f; private var boostG = 1f
    private var sideLp2 = 0f; private var sideA2 = 0.2f
    private var harmG = 0f
    private var bLp1 = 0f; private var bLp2 = 0f; private var hLp = 0f
    private var bA = 0.05f; private var hA = 0.06f

    private var bsL1 = 0f; private var bsL2 = 0f; private var bsR1 = 0f; private var bsR2 = 0f
    private var bsA = 0.03f
    private var tbL = 0f; private var tbR = 0f; private var tbA = 0.4f
    private var bassK = 0f; private var trebK = 0f
    private fun softCap(x: Float, c: Float) = c * tanh(x / c)

    private var bLimOn = false; private var bg = 1f; private var bRel = 0.0003f
    private var lp1L = 0f; private var lp2L = 0f; private var lp1R = 0f; private var lp2R = 0f
    private var lpA = 0.02f
    private var wideBuf = FloatArray(8); private var widePos = 0; private var wideN = 8
    private var midLp = 0f; private var midA = 0.05f; private val wideK = 0.35f

    /** true = chain neutral, bypass delay-only path safe. */
    val idle: Boolean
        get() = rvG == 0f && !rvDirty && settled && limG > 0.999f &&
                abs(preGain - 1f) < 0.001f && stereoG < 1.0005f && monoW < 0.0005f &&
                abs(gl - 1f) < 0.001f && abs(gr - 1f) < 0.001f
                && abs(boostG - 1f) < 0.001f && wLoud < 0.001f

    private fun resetLimiterWindow() {
        hist.fill(1f); histPos = 0; avgSum = avgN.toDouble()
        dqHead = 0; dqLen = 0
        limG = 1f
    }

    fun configure(rate: Int, ch: Int) {
        sr = rate
        channels = ch
        DspMeters.sampleRate = rate
        reverb = Reverb(rate)
        wStep = 1f / (0.08f * rate)
        rvOutStep = 1f / (0.6f * rate)
        coefAlpha = 1.0 - exp(-64.0 / (0.015 * rate))
        sideA = (1.0 - exp(-2.0 * PI * 140.0 / rate)).toFloat()
        win = max(16, (0.020 * rate).toInt())
        avgN = win
        dlL = FloatArray(win); dlR = FloatArray(win); hist = FloatArray(win)
        dqV = FloatArray(win + 2); dqI = LongArray(win + 2)
        tIdx = 0L
        sideA2 = (1.0 - exp(-2.0 * PI * 2500.0 / rate)).toFloat()
        bA = (1.0 - exp(-2.0 * PI * 110.0 / rate)).toFloat()
        hA = (1.0 - exp(-2.0 * PI * 150.0 / rate)).toFloat()

        lpA = (1.0 - exp(-2.0 * PI * 160.0 / rate)).toFloat()
        bsA = (1.0 - exp(-2.0 * PI * 130.0 / rate)).toFloat()
        tbA = (1.0 - exp(-2.0 * PI * 4500.0 / rate)).toFloat()
        bRel = (1.0 - exp(-1.0 / (0.08 * rate))).toFloat()
        wideN = max(8, (0.011 * rate).toInt()); wideBuf = FloatArray(wideN)
        midA = (1.0 - exp(-2.0 * PI * 400.0 / rate)).toFloat()
        flush()
    }

    /** Seek / track change: tails, filter memory, limiter history clear. */
    fun flush() {
        eqF.forEach { it.reset() }
        toneF.forEach { it.reset() }
        reverb?.clear(); rvIn = 0f; rvG = 0f; rvDirty = false
        sideLp = 0f
        loudF.forEach { it.reset() }; sideLp2 = 0f; bLp1 = 0f; bLp2 = 0f; hLp = 0f; wLoud = 0f
        lp1L = 0f; lp2L = 0f; lp1R = 0f; lp2R = 0f; bg = 1f
        bsL1 = 0f; bsL2 = 0f; bsR1 = 0f; bsR2 = 0f; tbL = 0f; tbR = 0f
        wideBuf.fill(0f); widePos = 0; midLp = 0f
        dlL.fill(0f); dlR.fill(0f); dlPos = 0
        resetLimiterWindow()
        applied = null
        bypassed = false
    }

    private fun apply(p: DspParams) {
        applied = p
        settled = false
        val fs = sr.toDouble()
        val nyq = fs * 0.45

        for (i in 0 until 10) {
            if (DspMath.centers[i] < nyq)
                DspMath.peakInto(eqF[i].tgt, fs, DspMath.centers[i], p.bands[i].toDouble(), DspMath.EQ_Q)
            else DspMath.identity(eqF[i].tgt)
        }

        val b = p.bass.toDouble()
        val t = p.treble.toDouble()
        DspMath.identity(toneF[0].tgt)
        DspMath.identity(toneF[1].tgt)
        DspMath.peakInto(toneF[2].tgt, fs, 300.0, -b * DspMath.BASS_MUD_DB, 1.0)
        DspMath.peakInto(toneF[3].tgt, fs, 3000.0, t * DspMath.TREB_PRES_DB, 0.8)
        DspMath.peakInto(toneF[4].tgt, fs, 7500.0, -t * DspMath.TREB_SIB_DB, 2.0)
        DspMath.identity(toneF[5].tgt)

        // Auto headroom: EQ+Tone combined real response peak (preamp excluded).
        var headDb = 0.0
        if (p.autoHeadroom && (p.eqOn || p.toneOn)) {
            var peak = 0.0
            for (k in 0 until 96) {
                val f = 25.0 * 800.0.pow(k / 95.0)
                if (f > nyq) break
                var db = 0.0
                if (p.eqOn) for (x in eqF) db += DspMath.magDb(x.tgt, fs, f)
                if (p.toneOn) for (x in toneF) db += DspMath.magDb(x.tgt, fs, f)
                if (db > peak) peak = db
            }
            headDb = -min(peak, 12.0) * DspMath.HEADROOM_FRACTION
        }

        tEq = if (p.eqOn) 1f else 0f
        tTone = if (p.toneOn) 1f else 0f
        if (wEq == 0f && tEq > 0f) eqF.forEach { it.snap(); it.reset() }
        if (wTone == 0f && tTone > 0f) toneF.forEach { it.snap(); it.reset() }

        val userPre = if (p.eqOn) p.preampDb.toDouble() else 0.0
        preTarget = 10.0.pow((userPre + headDb) / 20.0).toFloat()

        bassK = (10.0.pow(b * 10.0 / 20.0) - 1.0).toFloat()
        trebK = (10.0.pow(t * 9.0 / 20.0) - 1.0).toFloat()
        preTarget *= if (p.toneOn) 10f.pow(-1.5f * max(p.bass, p.treble) / 20f) else 1f

        stereoGT = 1f + 1.8f * p.stereo
        monoOn = p.mono
        glT = if (p.balance > 0f) 1f - p.balance else 1f
        grT = if (p.balance < 0f) 1f + p.balance else 1f

        reverbOn = p.reverbOn && p.rvMix > 0f
        reverb?.configure(p)

        limOn = true
        val userLim = p.limiterOn || p.boostDb > 0f
        thr = if (userLim) 10f.pow(p.limThresholdDb / 20f) else 0.97f
        ceil = if (userLim) 10f.pow(p.limCeilingDb / 20f) else 0.985f
        val n = (p.limAttackMs * 0.001f * sr).toInt().coerceIn(8, win)
        if (n != avgN) {
            avgN = n
            var s = 0.0
            for (k in 1..n) s += hist[(histPos - k + win) % win]
            avgSum = s
        }
        rel = 1f - exp(-1.0 / (p.limReleaseMs * 0.001 * sr)).toFloat()

        boostT = 10f.pow(p.boostDb / 20f)
        harmG = if (p.toneOn) p.bass * 1.3f else 0f
        bLimOn = p.boostDb > 0f || (p.toneOn && p.bass > 0f) ||
                (p.eqOn && (p.preampDb > 0f || p.bands[0] > 0f || p.bands[1] > 0f || p.bands[2] > 0f || p.bands[3] > 0f))
        appliedVol = DspEngine.sysVolQ
        val lk = if (p.loudness) (0.35 + 0.65 * (1.0 - appliedVol)) * p.loudAmt else 0.0
        DspMath.lowShelfInto(loudF[0].tgt, fs, 90.0, lk * 12.0, 0.8)
        if (9000.0 < nyq) DspMath.highShelfInto(loudF[1].tgt, fs, 9000.0, lk * 6.0, 0.8)
        else DspMath.identity(loudF[1].tgt)
        tLoud = if (p.loudness) 1f else 0f
        if (wLoud == 0f && tLoud > 0f) loudF.forEach { it.snap(); it.reset() }
    }

    private fun glideAll(): Boolean {
        var all = true
        for (f in loudF) if (!f.glide(coefAlpha)) all = false
        for (f in eqF) if (!f.glide(coefAlpha)) all = false
        for (f in toneF) if (!f.glide(coefAlpha)) all = false
        return all
    }

    private fun approach(cur: Float, t: Float, step: Float) =
        if (cur < t) min(t, cur + step) else max(t, cur - step)

    private fun minPush(v: Float): Float {
        val cap = dqV.size
        while (dqLen > 0 && dqV[(dqHead + dqLen - 1) % cap] >= v) dqLen--
        val tail = (dqHead + dqLen) % cap
        dqV[tail] = v; dqI[tail] = tIdx; dqLen++
        while (dqI[dqHead] <= tIdx - win) { dqHead = (dqHead + 1) % cap; dqLen-- }
        tIdx++
        return dqV[dqHead]
    }

    private fun softSafe(x: Float): Float {
        val a = abs(x)
        if (a <= 0.9f) return x
        val y = 0.9f + 0.1f * tanh((a - 0.9f) / 0.1f)
        return if (x < 0f) -y else y
    }

    /** Neutral path: bypass audio processing while maintaining the same latency. */
    fun delayOnly(buf: FloatArray, frames: Int) {
        if (!bypassed) {
            bypassed = true
            applied = null
            eqF.forEach { it.reset() }; toneF.forEach { it.reset() }
            sideLp = 0f
            sideLp2 = 0f
        }
        val ch = channels
        var pk = 0f
        for (i in 0 until frames) {
            val o = i * ch
            val l = buf[o]
            val r = if (ch == 2) buf[o + 1] else l
            dlL[dlPos] = l; dlR[dlPos] = r
            var rd = dlPos + 1
            if (rd >= win) rd = 0
            buf[o] = dlL[rd]
            if (ch == 2) buf[o + 1] = dlR[rd]
            dlPos = rd
            val a = max(abs(l), abs(r))
            if (a > pk) pk = a
        }
        resetLimiterWindow()
        DspMeters.grDb = 0f
        DspMeters.peakDb = 20f * log10(max(pk, 1e-5f))
    }

    fun process(buf: FloatArray, frames: Int) {
        bypassed = false
        val p = DspEngine.audioSnapshot
        if (p !== applied || DspEngine.sysVolQ != appliedVol) apply(p)

        val ch = channels
        val rv = reverb!!
        var minG = 1f
        var peakOut = 0f
        var pre = 0f
        var clamped = false
        var bad = false

        for (i in 0 until frames) {
            val o = i * ch
            var l = buf[o]
            var r = if (ch == 2) buf[o + 1] else l

            if (++blk >= 64) { blk = 0; if (!settled) settled = glideAll() }
            wEq = approach(wEq, tEq, wStep)
            wTone = approach(wTone, tTone, wStep)
            preGain += (preTarget - preGain) * 0.002f
            l *= preGain; r *= preGain

            if (wEq > 0f) {
                var a = l.toDouble(); var b = r.toDouble()
                for (f in eqF) { a = f.process(a, 0); b = f.process(b, 1) }
                l = (l * (1f - wEq) + a * wEq).toFloat()
                r = (r * (1f - wEq) + b * wEq).toFloat()
            }
            if (wTone > 0f) {
                var a = l.toDouble(); var b = r.toDouble()
                for (f in toneF) { a = f.process(a, 0); b = f.process(b, 1) }
                l = (l * (1f - wTone) + a * wTone).toFloat()
                r = (r * (1f - wTone) + b * wTone).toFloat()
            }

            if (wTone > 0f && harmG > 0f) {
                // Harmonic bass: Generate and mix 2nd/3rd harmonics from sub-bass frequencies to improve bass perception on small speakers and IEMs.
                val mm = (l + r) * 0.5f
                bLp1 += bA * (mm - bLp1); bLp2 += bA * (bLp1 - bLp2)
                val sat = tanh(4f * bLp2) * 0.25f
                hLp += hA * (sat - hLp)
                val h = (sat - hLp) * harmG * wTone
                l += h; r += h
            }
            if (wTone > 0f && (bassK > 0f || trebK > 0f)) {
                bsL1 += bsA * (l - bsL1); bsL2 += bsA * (bsL1 - bsL2)
                bsR1 += bsA * (r - bsR1); bsR2 += bsA * (bsR1 - bsR2)
                tbL += tbA * (l - tbL); tbR += tbA * (r - tbR)
                val addL = softCap(bsL2 * bassK, 0.6f) + softCap((l - tbL) * trebK, 0.5f)
                val addR = softCap(bsR2 * bassK, 0.6f) + softCap((r - tbR) * trebK, 0.5f)
                l += addL * wTone
                r += addR * wTone
            }

            wLoud = approach(wLoud, tLoud, wStep)
            if (wLoud > 0f) {
                var a = l.toDouble(); var b = r.toDouble()
                for (f in loudF) { a = f.process(a, 0); b = f.process(b, 1) }
                l = (l * (1f - wLoud) + a * wLoud).toFloat()
                r = (r * (1f - wLoud) + b * wLoud).toFloat()
            }

            // Reverb: Mute the input over 80 ms and fade the tail over approximately 600 ms to avoid abrupt cutoffs.
            val rvT = if (reverbOn) 1f else 0f
            rvIn = approach(rvIn, rvT, wStep)
            rvG = approach(rvG, rvT, if (reverbOn) wStep else rvOutStep)
            if (rvG > 0f) {
                rv.process(l * rvIn, r * rvIn, rvOut)
                val w = rv.wet * rvG
                val d = 1f - (1f - rv.dry) * rvG
                l = l * d + rvOut[0] * w
                r = r * d + rvOut[1] * w
                rvDirty = true
            } else if (rvDirty) {
                rv.clear(); rvDirty = false
            }

            if (ch == 2) {
                // Stereo: Keep the mid-channel untouched and boost only the side channel above approximately 140 Hz.
                stereoG += (stereoGT - stereoG) * 0.002f
                if (stereoG > 1.0005f) {
                    val m = (l + r) * 0.5f
                    val s = (l - r) * 0.5f
                    sideLp += sideA * (s - sideLp)
                    sideLp2 += sideA2 * (s - sideLp2)
                    val hi = s - sideLp2
                    // For mono-like tracks, delay mid-channel high frequencies by 11 ms and add them to the side channel (they cancel out in mono).
                    midLp += midA * (m - midLp)
                    val dm = wideBuf[widePos]
                    wideBuf[widePos] = m - midLp
                    if (++widePos >= wideN) widePos = 0
                    val sp = sideLp + (s - sideLp) * stereoG + hi * (stereoG - 1f) * 0.5f +
                            dm * wideK * (stereoG - 1f)
                    val c = 1f / (1f + 0.08f * (stereoG - 1f))
                    l = (m + sp) * c; r = (m - sp) * c
                }
                monoW += ((if (monoOn) 1f else 0f) - monoW) * 0.002f
                if (monoW > 0.0005f) {
                    val m = (l + r) * 0.5f
                    l += (m - l) * monoW; r += (m - r) * monoW
                }
                gl += (glT - gl) * 0.002f
                gr += (grT - gr) * 0.002f
                l *= gl; r *= gr
            }

            boostG += (boostT - boostG) * 0.002f
            l *= boostG; r *= boostG

            lp1L += lpA * (l - lp1L); lp2L += lpA * (lp1L - lp2L)
            lp1R += lpA * (r - lp1R); lp2R += lpA * (lp1R - lp2R)
            val bpk = max(abs(lp2L), abs(lp2R))
            val btg = if (bLimOn && bpk > 0.9f) 0.9f / bpk else 1f
            bg = if (btg < bg) btg else bg + (btg - bg) * bRel
            l = lp2L * bg + (l - lp2L)
            r = lp2R * bg + (r - lp2R)

            val inPk = max(abs(l), abs(r))
            if (inPk > pre) pre = inPk

            // Delay line ALWAYS runs (latency constant, limiter on/off)
            dlL[dlPos] = l; dlR[dlPos] = r
            var rd = dlPos + 1
            if (rd >= win) rd = 0
            val dl = dlL[rd]; val dr = dlR[rd]
            dlPos = rd

            val lim = min(thr, ceil)
            val need = if (limOn && inPk > lim) lim / inPk else 1f
            val m = minPush(need)
            val old = hist[(histPos - avgN + win) % win]
            hist[histPos] = m
            avgSum += m - old
            if (++histPos >= win) histPos = 0
            val target = min(1f, (avgSum / avgN).toFloat())
            limG = if (target < limG) target else limG + (target - limG) * rel
            if (limG < minG) minG = limG

            if (limOn) {
                l = dl * limG; r = dr * limG
                if (l > ceil) { l = ceil; clamped = true } else if (l < -ceil) { l = -ceil; clamped = true }
                if (r > ceil) { r = ceil; clamped = true } else if (r < -ceil) { r = -ceil; clamped = true }
            } else {
                l = softSafe(dl); r = softSafe(dr)
            }

            val pk = max(abs(l), abs(r))
            if (pk != pk) bad = true
            else if (pk > peakOut) peakOut = pk

            buf[o] = l
            if (ch == 2) buf[o + 1] = r
        }

        if (bad || peakOut > 1000f) flush()   // NaN/Inf filter poison recovery

        DspMeters.grDb = if (minG < 1f && limOn) -20f * log10(minG) else 0f
        DspMeters.peakDb = 20f * log10(max(peakOut, 1e-5f))
        if (pre > 1f || clamped) DspMeters.clipAtMs = System.currentTimeMillis()
    }
}