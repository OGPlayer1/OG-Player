package com.teja.ogplayer.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.teja.ogplayer.data.settings.AppSettings

object OGColors {
    var systemDark by mutableStateOf(true)
    val dark: Boolean
        get() = when (AppSettings.themeMode) { 0 -> true; 1 -> false; else -> systemDark }

    val background get() = if (dark) Color(0xFF1E2025) else Color(0xFFE6E9EF)
    val shadowDark get() = if (dark) Color(0xFF13151A) else Color(0xFFC3C9D4)
    val shadowLight get() = if (dark) Color(0xFF292D36) else Color(0xFFFFFFFF)
    val primaryText get() = if (dark) Color(0xFFF2F2F3) else Color(0xFF1E2025)
    val secondaryText get() = if (dark) Color(0xFFA6A9B0) else Color(0xFF5F6571)
    val deep get() = if (dark) Color(0xFF191B20) else Color(0xFFD9DEE6)
    val border get() = if (dark) Color(0xFF343840) else Color(0xFFC6CCD7)
    val inset get() = if (dark) Color(0xFF1C1E23) else Color(0xFFDDE1E9)
}