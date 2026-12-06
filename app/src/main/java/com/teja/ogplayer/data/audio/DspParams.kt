package com.teja.ogplayer.data.audio

data class DspParams(
    val eqOn: Boolean = true,
    val toneOn: Boolean = false,
    val preampDb: Float = 0f,
    val bands: List<Float> = List(10) { 0f },
    val eqRangeDb: Float = 24f,
    val bass: Float = 0f,
    val treble: Float = 0f,
    val balance: Float = 0f,
    val stereo: Float = 0f,
    val mono: Boolean = false,
    val tempo: Float = 1f,
    val reverbOn: Boolean = false,
    val rvDamp: Float = 0.5f,
    val rvFilter: Float = 0f,
    val rvFade: Float = 0f,
    val rvPreDelay: Float = 0f,
    val rvPreMix: Float = 0f,
    val rvSize: Float = 0.5f,
    val rvMix: Float = 0.25f,
    val limiterOn: Boolean = true,
    val limThresholdDb: Float = -1f,
    val limAttackMs: Float = 2f,
    val limReleaseMs: Float = 120f,
    val limCeilingDb: Float = -0.3f,
    val presetName: String = "Flat",
    val locked: Boolean = false,
    val autoSave: Boolean = true,
    val autoHeadroom: Boolean = false,
    val boostDb: Float = 0f,
    val loudness: Boolean = false,
    val loudAmt: Float = 0.6f
) {

    val neutral: Boolean
        get() = (!eqOn || bands.all { it == 0f }) &&
                (!toneOn || (bass == 0f && treble == 0f)) &&
                (!eqOn || preampDb == 0f) &&
                !reverbOn && balance == 0f && stereo == 0f && !mono &&
                boostDb == 0f && !loudness
}

data class EqPreset(val name: String, val preamp: Float, val bands: List<Float>)

fun DspParams.sanitized(): DspParams {
    fun f(v: Float, lo: Float, hi: Float, d: Float) =
        if (v.isNaN() || v.isInfinite()) d else v.coerceIn(lo, hi)

    return copy(
        boostDb = f(boostDb, 0f, 15f, 0f), loudAmt = f(loudAmt, 0f, 1f, 0.6f),
        eqRangeDb = f(eqRangeDb, 6f, 24f, 24f),
        preampDb = f(preampDb, -24f, 24f, 0f),
        bands = List(10) { f(bands.getOrElse(it) { 0f }, -24f, 24f, 0f) },
        bass = f(bass, 0f, 1f, 0f), treble = f(treble, 0f, 1f, 0f),
        balance = f(balance, -1f, 1f, 0f), stereo = f(stereo, 0f, 1f, 0f),
        tempo = f(tempo, 0.5f, 2f, 1f),
        rvDamp = f(rvDamp, 0f, 1f, 0.5f), rvFilter = f(rvFilter, 0f, 1f, 0f),
        rvFade = f(rvFade, 0f, 1f, 0f), rvPreDelay = f(rvPreDelay, 0f, 1f, 0f),
        rvPreMix = f(rvPreMix, 0f, 1f, 0f), rvSize = f(rvSize, 0f, 1f, 0.5f),
        rvMix = f(rvMix, 0f, 1f, 0.25f),
        limThresholdDb = f(limThresholdDb, -12f, 0f, -1f),
        limAttackMs = f(limAttackMs, 1f, 20f, 2f),
        limReleaseMs = f(limReleaseMs, 20f, 500f, 120f),
        limCeilingDb = f(limCeilingDb, -6f, -0.1f, -0.3f),
        presetName = presetName.take(32).ifBlank { "Flat" }
    )
}