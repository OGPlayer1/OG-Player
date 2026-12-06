package com.teja.ogplayer.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File

object AppSettings {
    private var prefs: SharedPreferences? = null

    var themeMode by mutableIntStateOf(0)          // 0 Dark, 1 Light, 2 System
    var fontSong by mutableStateOf("")
    var fontHeading by mutableStateOf("")
    var fontPlayer by mutableStateOf("")
    var songFamily by mutableStateOf<FontFamily?>(null)
    var headingFamily by mutableStateOf<FontFamily?>(null)
    var playerFamily by mutableStateOf<FontFamily?>(null)

    var pauseOnInterruption by mutableStateOf(true)
    var duckMode by mutableIntStateOf(0)           // 0 lower volume, 1 pause, 2 ignore
    var resumeAfterInterruption by mutableStateOf(true)
    var pauseOnUnplug by mutableStateOf(true)
    var mediaControls by mutableStateOf(true)
    var bitPerfect by mutableStateOf(false)
    var lyricsOffsetMs by mutableIntStateOf(0)
    var lyricsVersion by mutableIntStateOf(0)
    var lowPower by mutableStateOf(false)
    var cacheLimitMb by mutableIntStateOf(100)

    var updateMode by mutableIntStateOf(1)  // 0 Off, 1 Wi-Fi only, 2 Wi-Fi + data

    @Volatile var bitPerfectAudio = false          // audio thread mirror

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("og_player_settings", Context.MODE_PRIVATE)
        prefs = p
        themeMode = p.getInt("theme", 0)
        fontSong = p.getString("fSong", "") ?: ""
        fontHeading = p.getString("fHead", "") ?: ""
        fontPlayer = p.getString("fPlayer", "") ?: ""
        pauseOnInterruption = p.getBoolean("pauseInt", true)
        duckMode = p.getInt("duck", 0)
        resumeAfterInterruption = p.getBoolean("resumeInt", true)
        pauseOnUnplug = p.getBoolean("unplug", true)
        mediaControls = p.getBoolean("mediaCtl", true)
        bitPerfect = p.getBoolean("bitPerfect", false)
        lyricsOffsetMs = p.getInt("lrcOff", 0)
        lowPower = p.getBoolean("lowPower", false)
        cacheLimitMb = p.getInt("cacheMb", 100)
        updateMode = p.getInt("updMode", 1)
        bitPerfectAudio = bitPerfect
        applyFonts(context)
    }

    fun save() {
        bitPerfectAudio = bitPerfect
        prefs?.edit()
            ?.putInt("theme", themeMode)
            ?.putString("fSong", fontSong)?.putString("fHead", fontHeading)?.putString("fPlayer", fontPlayer)
            ?.putBoolean("pauseInt", pauseOnInterruption)?.putInt("duck", duckMode)
            ?.putBoolean("resumeInt", resumeAfterInterruption)?.putBoolean("unplug", pauseOnUnplug)
            ?.putBoolean("mediaCtl", mediaControls)?.putBoolean("bitPerfect", bitPerfect)
            ?.putInt("lrcOff", lyricsOffsetMs)?.putBoolean("lowPower", lowPower)
            ?.putInt("cacheMb", cacheLimitMb)
            ?.putInt("updMode", updateMode)
            ?.apply()
    }

    fun applyFonts(context: Context) {
        songFamily = resolve(context, fontSong)
        headingFamily = resolve(context, fontHeading)
        playerFamily = resolve(context, fontPlayer)
    }

    private fun resolve(context: Context, spec: String): FontFamily? = when {
        spec == "sans" -> FontFamily.SansSerif
        spec == "serif" -> FontFamily.Serif
        spec == "mono" -> FontFamily.Monospace
        spec == "cursive" -> FontFamily.Cursive
        spec.startsWith("file:") -> runCatching {
            FontFamily(Font(File(context.filesDir, "fonts/" + spec.removePrefix("file:"))))
        }.getOrNull()
        else -> null
    }

    fun deleteFont(context: Context, fileName: String) {
        File(context.filesDir, "fonts/$fileName").delete()
        val spec = "file:$fileName"
        if (fontSong == spec) fontSong = ""
        if (fontHeading == spec) fontHeading = ""
        if (fontPlayer == spec) fontPlayer = ""
        applyFonts(context)
        save()
    }

    fun fontLabel(context: Context, fileName: String): String {
        val key = "fname_$fileName"
        return prefs?.getString(key, null) ?: fileName.removePrefix("font_").removeSuffix(".ttf")
    }

    fun rememberFontLabel(fileName: String, label: String) {
        prefs?.edit()?.putString("fname_$fileName", label)?.apply()
    }
}