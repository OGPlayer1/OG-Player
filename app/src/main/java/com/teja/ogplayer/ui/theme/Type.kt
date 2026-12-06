
package com.teja.ogplayer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.teja.ogplayer.R
import com.teja.ogplayer.data.settings.AppSettings

private val DefaultOGFont = FontFamily(
    Font(
        R.font.teko_bold,
        weight = FontWeight.Bold
    )
)

private val DefaultSongFont = FontFamily(
    Font(R.font.outfit_medium)
)

private val DefaultHeadingFont = FontFamily(
    Font(R.font.chakra_petch_semibold)
)

val OGFont: FontFamily
    get() = AppSettings.playerFamily ?: DefaultOGFont

val PlayerFont: FontFamily
    get() = AppSettings.playerFamily ?: DefaultOGFont

val SongFont: FontFamily
    get() = AppSettings.songFamily ?: DefaultSongFont

val HeadingFont: FontFamily
    get() = AppSettings.headingFamily ?: DefaultHeadingFont

// ─────────────────────────────────────
// TYPOGRAPHY
// ─────────────────────────────────────

val Typography = Typography(

    // Section headings
    headlineLarge = TextStyle(
        fontFamily = HeadingFont,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),

    headlineMedium = TextStyle(
        fontFamily = HeadingFont,
        fontSize = 23.sp,
        lineHeight = 29.sp
    ),

    titleLarge = TextStyle(
        fontFamily = HeadingFont,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),

    titleMedium = TextStyle(
        fontFamily = HeadingFont,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),

    // Song names
    bodyLarge = TextStyle(
        fontFamily = SongFont,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),

    // Normal metadata
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),

    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),

    // PLAYER branding
    labelLarge = TextStyle(
        fontFamily = PlayerFont,
        fontSize = 28.sp,
        lineHeight = 32.sp
    ),

    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)
