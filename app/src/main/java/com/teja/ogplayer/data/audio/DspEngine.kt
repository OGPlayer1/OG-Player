package com.teja.ogplayer.data.audio

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

object DspEngine {

    val BUILT_IN = listOf(
        EqPreset("Flat", 0f, List(10) { 0f }),
        EqPreset("Bass Boost", -4f, listOf(6f, 5f, 4f, 2f, 1f, 0f, 0f, 0f, 0f, 0f)),
        EqPreset("Treble Boost", -4f, listOf(0f, 0f, 0f, 0f, 0f, 1f, 2f, 4f, 5f, 6f)),
        EqPreset("Vocal", -3f, listOf(-2f, -2f, -1f, 1f, 3f, 4f, 3f, 1f, 0f, -1f)),
        EqPreset("Rock", -4f, listOf(5f, 4f, 2f, -1f, -2f, -1f, 2f, 4f, 5f, 5f)),
        EqPreset("Pop", -3f, listOf(-1f, 2f, 4f, 4f, 2f, 0f, -1f, -1f, 1f, 2f)),
        EqPreset("Electronic", -4f, listOf(5f, 4f, 1f, 0f, -2f, 2f, 1f, 2f, 4f, 5f)),
        EqPreset("Hip-Hop", -4f, listOf(5f, 4f, 1f, 3f, -1f, -1f, 1f, -1f, 2f, 3f)),
        EqPreset("Acoustic", -3f, listOf(4f, 3f, 2f, 1f, 1f, 1f, 2f, 3f, 3f, 2f)),
        EqPreset("Classical", 0f, listOf(0f, 0f, 0f, 0f, 0f, 0f, -2f, -2f, -2f, -4f))
    )

    // UI state (Compose)
    var params by mutableStateOf(DspParams())
        private set
    var userPresets by mutableStateOf<List<EqPreset>>(emptyList())
        private set

    // Audio thread reads ONLY this (immutable, volatile, never a Compose State).
    @Volatile
    var audioSnapshot: DspParams = DspParams()
        private set

    private var prefs: SharedPreferences? = null
    private val handler = Handler(Looper.getMainLooper())
    private val saveRunnable = Runnable {
        prefs?.edit()?.putString("params", toJson(params).toString())?.apply()
    }

    private fun commit(p: DspParams) {
        val s = p.sanitized()
        audioSnapshot = s
        params = s
    }

    private fun cleanName(s: String) =
        s.replace(Regex("[|;\\r\\n]"), " ").trim().take(32)

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("og_player_dsp", Context.MODE_PRIVATE)
        prefs = p
        p.getString("params", null)?.let { runCatching { commit(fromJson(JSONObject(it))) } }
        p.getString("presets", null)?.let { runCatching { userPresets = parsePresets(it) } }
    }

    /** When true, bypasses the lock for explicit actions such as saving or renaming presets. */
    fun update(force: Boolean = false, block: (DspParams) -> DspParams) {
        val old = params
        var n = block(old)
        if (!force && old.locked && n.locked) return   // Block changes while the current preset is locked.

        val eqChanged = n.bands != old.bands || n.preampDb != old.preampDb
        if (eqChanged && n.presetName == old.presetName && BUILT_IN.any { it.name == n.presetName }) {
            n = n.copy(presetName = "Custom")
        }
        commit(n)
        val now = params
        if (eqChanged && now.autoSave && userPresets.any { it.name == now.presetName }) {
            persistPresets(userPresets.map {
                if (it.name == now.presetName) EqPreset(it.name, now.preampDb, now.bands) else it
            })
        }
        handler.removeCallbacks(saveRunnable)
        handler.postDelayed(saveRunnable, 500)
    }

    fun applyPreset(p: EqPreset) = update {
        it.copy(eqOn = true, preampDb = p.preamp, bands = p.bands, presetName = p.name)
    }

    fun savePreset(name: String) {
        val n = cleanName(name)
        if (n.isBlank()) return
        val list = userPresets.filter { it.name != n } + EqPreset(n, params.preampDb, params.bands)
        persistPresets(list)
        update(force = true) { it.copy(presetName = n) }
    }

    fun deletePreset(name: String) = persistPresets(userPresets.filter { it.name != name })

    fun renameCurrent(newName: String): Boolean {
        val n = cleanName(newName)
        val old = params.presetName
        if (n.isBlank() || userPresets.none { it.name == old }) return false
        persistPresets(userPresets.map { if (it.name == old) it.copy(name = n) else it })
        update(force = true) { it.copy(presetName = n) }
        return true
    }

    /** All DSP settings reset. Presets, lock and autosave choice are kept. */
    fun restoreDefaults() {
        commit(DspParams(locked = params.locked, autoSave = params.autoSave))
        handler.removeCallbacks(saveRunnable)
        saveRunnable.run()
    }

    fun exportText(): String =
        "OGEQ|${cleanName(params.presetName)}|${params.preampDb}|${params.bands.joinToString(";")}"

    fun importText(text: String): Boolean = runCatching {
        val parts = text.trim().split("|")
        require(parts.size == 4 && parts[0] == "OGEQ")
        val name = cleanName(parts[1]).ifBlank { "Imported" }
        val pre = parts[2].trim().toFloat()
        val bands = parts[3].split(";").map { it.trim().toFloat() }
        require(bands.size == 10)
        require(pre.isFinite() && bands.all { it.isFinite() })
        val p = EqPreset(name, pre.coerceIn(-24f, 24f), bands.map { it.coerceIn(-24f, 24f) })
        persistPresets(userPresets.filter { it.name != name } + p)   // Save the imported preset values to the user's preset list.
        applyPreset(p)
        true
    }.getOrDefault(false)

    private fun persistPresets(list: List<EqPreset>) {
        userPresets = list
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("n", it.name).put("p", it.preamp.toDouble())
                .put("b", JSONArray(it.bands.map { v -> v.toDouble() })))
        }
        prefs?.edit()?.putString("presets", arr.toString())?.apply()
    }

    private fun parsePresets(s: String): List<EqPreset> {
        val arr = JSONArray(s)
        return (0 until arr.length()).mapNotNull { idx ->
            runCatching {
                val o = arr.getJSONObject(idx)
                val b = o.getJSONArray("b")
                require(b.length() == 10)
                val pre = o.getDouble("p").toFloat()
                val bands = List(10) { i -> b.getDouble(i).toFloat() }
                require(pre.isFinite() && bands.all { it.isFinite() })
                EqPreset(cleanName(o.getString("n")), pre.coerceIn(-24f, 24f), bands.map { it.coerceIn(-24f, 24f) })
            }.getOrNull()
        }
    }

    private fun toJson(p: DspParams) = JSONObject().apply {
        put("eqOn", p.eqOn); put("toneOn", p.toneOn); put("pre", p.preampDb.toDouble())
        put("bands", JSONArray(p.bands.map { it.toDouble() })); put("rng", p.eqRangeDb.toDouble())
        put("bass", p.bass.toDouble()); put("treble", p.treble.toDouble())
        put("bal", p.balance.toDouble()); put("stereo", p.stereo.toDouble())
        put("mono", p.mono); put("tempo", p.tempo.toDouble())
        put("rvOn", p.reverbOn); put("rvDamp", p.rvDamp.toDouble()); put("rvFilter", p.rvFilter.toDouble())
        put("rvFade", p.rvFade.toDouble()); put("rvPd", p.rvPreDelay.toDouble())
        put("rvPm", p.rvPreMix.toDouble()); put("rvSize", p.rvSize.toDouble()); put("rvMix", p.rvMix.toDouble())
        put("limOn", p.limiterOn); put("limThr", p.limThresholdDb.toDouble())
        put("limAtk", p.limAttackMs.toDouble()); put("limRel", p.limReleaseMs.toDouble())
        put("limCeil", p.limCeilingDb.toDouble())
        put("preset", p.presetName); put("locked", p.locked); put("auto", p.autoSave)
        put("ahr2", p.autoHeadroom)
        put("boost", p.boostDb.toDouble()); put("loud", p.loudness); put("loudAmt", p.loudAmt.toDouble())
    }

    private fun fromJson(o: JSONObject): DspParams {
        val d = DspParams()
        fun f(k: String, def: Float) = o.optDouble(k, def.toDouble()).toFloat()
        val b = o.optJSONArray("bands")
        val bands = if (b != null && b.length() == 10) List(10) { b.getDouble(it).toFloat() } else d.bands
        return DspParams(
            eqOn = o.optBoolean("eqOn", d.eqOn), toneOn = o.optBoolean("toneOn", d.toneOn),
            preampDb = f("pre", 0f), bands = bands, eqRangeDb = f("rng", 24f),
            bass = f("bass", 0f), treble = f("treble", 0f), balance = f("bal", 0f),
            stereo = f("stereo", 0f), mono = o.optBoolean("mono", false), tempo = f("tempo", 1f),
            reverbOn = o.optBoolean("rvOn", false), rvDamp = f("rvDamp", d.rvDamp),
            rvFilter = f("rvFilter", d.rvFilter), rvFade = f("rvFade", d.rvFade),
            rvPreDelay = f("rvPd", d.rvPreDelay), rvPreMix = f("rvPm", d.rvPreMix),
            rvSize = f("rvSize", d.rvSize), rvMix = f("rvMix", d.rvMix),
            limiterOn = o.optBoolean("limOn", true), limThresholdDb = f("limThr", -1f),
            limAttackMs = f("limAtk", 2f), limReleaseMs = f("limRel", 120f),
            limCeilingDb = f("limCeil", -0.3f), presetName = o.optString("preset", "Flat"),
            locked = o.optBoolean("locked", false), autoSave = o.optBoolean("auto", true),
            autoHeadroom = o.optBoolean("ahr2", false),
            boostDb = f("boost", 0f), loudness = o.optBoolean("loud", false), loudAmt = f("loudAmt", 0.6f)
        )
    }

    @Volatile var sysVolQ: Float = 1f
        private set

    fun setSystemVolume(v: Float) {
        sysVolQ = (Math.round(v.coerceIn(0f, 1f) * 20f) / 20f)
    }
}