package com.teja.ogplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize

import com.teja.ogplayer.ui.theme.SongFont
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.getValue
import com.teja.ogplayer.data.music.MusicPlayerManager
import androidx.compose.ui.draw.drawWithContent

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

import androidx.compose.ui.text.style.TextOverflow
import com.teja.ogplayer.ui.theme.HeadingFont


import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

private val OGRed = Color(0xFFFF0000)
private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight

@Composable
fun OGBottomPlayer(
    modifier: Modifier = Modifier,
    selectedItem: OGBottomNavItem = OGBottomNavItem.Home,
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {},
    onPlayingClick: () -> Unit = { PlayerNav.open() },
    showMiniPlayer: Boolean = true,
    onEqualizerClick: () -> Unit = { PlayerNav.openEqualizer() },
    onSettingsClick: () -> Unit = { PlayerNav.openSettings() },
    onNextClick: (() -> Unit)? = null,
) {

    Column(
        modifier = modifier
            .fillMaxWidth()

            .background(OGBackground)
            .pointerInput(Unit) { detectTapGestures { } }

            .padding(
                top = 10.dp,
                bottom = 8.dp
            )
    ) {

        if (showMiniPlayer) {
            OGMiniPlayer(
                musicPlayerManager = musicPlayerManager,
                onNextClick = onNextClick
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        OGBottomNavigationBar(
            selectedItem = selectedItem,
            onHomeClick = onHomeClick,
            onPlayingClick = onPlayingClick,
            onEqualizerClick = onEqualizerClick,
            onSettingsClick = onSettingsClick
        )
    }
}

private data class MiniPlayerMetadata(
    val artwork: android.graphics.Bitmap? = null,
    val artist: String? = null,
    val bitDepth: Int? = null,
    val sampleRate: Int? = null
)

// =============================================================
// MINI PLAYER
// Same visual design as Home
// =============================================================

@Composable
internal fun OGMiniPlayer(
    musicPlayerManager: MusicPlayerManager,
    onNextClick: (() -> Unit)? = null
) {
    val currentSong by musicPlayerManager.currentSong
    val isPlaying by musicPlayerManager.isPlaying
    val currentPosition by musicPlayerManager.currentPosition
    val duration by musicPlayerManager.duration

    val canNext = remember(currentSong?.id, isPlaying) {
        musicPlayerManager.canPlayNext()
    }

    val progress =
        if (duration > 0L) {
            (currentPosition.toFloat() / duration.toFloat())
                .coerceIn(0f, 1f)
        } else {
            0f
        }

    val loaded = rememberSongMetadata(currentSong)

    val artworkImage = remember(loaded.artwork) {
        loaded.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }


    OGNeomorphicSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clickable { PlayerNav.open() },
        shape = RoundedCornerShape(20.dp),
        progress = progress
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            OGNeomorphicSurface(
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (artworkImage != null) {
                    Image(
                        bitmap = artworkImage,
                        contentDescription = "Album artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )

                } else {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = currentSong?.title ?: "Nothing playing",
                    fontFamily = SongFont,
                    fontSize = 15.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.primaryText,
                    maxLines = 1
                )

                Text(
                    text = loaded.artist ?: currentSong?.artist ?: "Choose a track",
                    fontFamily = HeadingFont,
                    fontSize = 10.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = buildTechnicalInfo(
                        bitDepth = loaded.bitDepth,
                        sampleRate = loaded.sampleRate ?: currentSong?.sampleRate
                    ),
                    fontFamily = HeadingFont,
                    fontSize = 10.sp,
                    color = OGRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = if (isPlaying) {
                    Icons.Default.Pause
                } else {
                    Icons.Default.PlayArrow
                },
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = OGRed,
                modifier = Modifier
                    .size(30.dp)
                    .clickable {
                        if (isPlaying) {
                            musicPlayerManager.pause()
                        } else if (currentSong != null) {
                            musicPlayerManager.resume()
                        }
                    }
            )

            Spacer(
                modifier = Modifier.width(14.dp)
            )

            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next track",
                tint = if (canNext) com.teja.ogplayer.ui.theme.OGColors.primaryText else Color(0xFF4A4D55),
                modifier = Modifier
                    .size(25.dp)
                    .clickable(enabled = canNext) {
                        if (onNextClick != null) onNextClick()
                        else musicPlayerManager.playNext()
                    }
            )
        }
    }
}


// =============================================================
// BOTTOM NAVIGATION
// =============================================================

enum class OGBottomNavItem {
    Home,
    Playing,
    Equalizer,
    Settings
}

@Composable
private fun OGBottomNavigationBar(
    selectedItem: OGBottomNavItem,
    onHomeClick: () -> Unit,
    onPlayingClick: () -> Unit,
    onEqualizerClick: () -> Unit,
    onSettingsClick: () -> Unit
) {

    OGNeomorphicSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(27.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = 11.dp,
                    horizontal = 8.dp
                ),
            horizontalArrangement =
                Arrangement.SpaceEvenly,
            verticalAlignment =
                Alignment.CenterVertically
        ) {

            OGBottomNavItem(
                icon = Icons.Default.Home,
                label = "Home",
                selected =
                    selectedItem == OGBottomNavItem.Home,
                onClick = onHomeClick
            )

            OGBottomNavItem(
                icon = Icons.Default.MusicNote,
                label = "Playing",
                selected =
                    selectedItem == OGBottomNavItem.Playing,
                onClick = onPlayingClick
            )

            OGBottomNavItem(
                icon = Icons.Default.Equalizer,
                label = "Equalizer",
                selected =
                    selectedItem == OGBottomNavItem.Equalizer,
                onClick = onEqualizerClick
            )

            OGBottomNavItem(
                icon = Icons.Default.Settings,
                label = "Settings",
                selected =
                    selectedItem == OGBottomNavItem.Settings,
                onClick = onSettingsClick
            )
        }
    }
}


@Composable
private fun OGBottomNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {


    Column(
        modifier = Modifier.clickable(
            onClick = onClick
        ),
        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint =
                if (selected) {
                    OGRed
                } else {
                    com.teja.ogplayer.ui.theme.OGColors.secondaryText
                },
            modifier = Modifier.size(23.dp)
        )

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text(
            text = label,
            fontSize = 11.sp,
            color =
                if (selected) {
                    OGRed
                } else {
                    com.teja.ogplayer.ui.theme.OGColors.secondaryText
                }
        )
    }
}

private fun buildTechnicalInfo(
    bitDepth: Int?,
    sampleRate: Int?
): String {

    val details = mutableListOf<String>()

    bitDepth
        ?.takeIf { it > 0 }
        ?.let {
            details.add("$it-bit")
        }

    sampleRate
        ?.takeIf { it > 0 }
        ?.let {
            val khz = it / 1000f

            val formatted =
                if (khz % 1f == 0f) {
                    "${khz.toInt()} kHz"
                } else {
                    String.format(
                        "%.1f kHz",
                        khz
                    )
                }

            details.add(formatted)
        }

    return details.joinToString(" · ")
}


// =============================================================
// NEOMORPHIC SURFACE
// Same Home design
// =============================================================

@Composable
internal fun OGNeomorphicSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape =
        RoundedCornerShape(18.dp),
    progress: Float = 0f,
    content: @Composable () -> Unit
) {

    Box(
        modifier = modifier
            .neoShadow(OGShadowDark, OGShadowLight, 5.dp, 15.dp, 20.dp)
            .background(
                color = OGBackground,
                shape = shape
            )
            .drawWithContent {

                drawContent()

                if (progress > 0f) {

                    val borderRect = androidx.compose.ui.geometry.Rect(
                        left = 1.5.dp.toPx(),
                        top = 1.5.dp.toPx(),
                        right = size.width - 1.5.dp.toPx(),
                        bottom = size.height - 1.5.dp.toPx()
                    )

                    val borderPath =
                        androidx.compose.ui.graphics.Path().apply {

                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    rect = borderRect,
                                    cornerRadius =
                                        androidx.compose.ui.geometry.CornerRadius(
                                            x = 20.dp.toPx(),
                                            y = 20.dp.toPx()
                                        )
                                ),
                                direction = androidx.compose.ui.graphics.Path.Direction.Clockwise
                            )
                        }

                    val pathMeasure =
                        androidx.compose.ui.graphics.PathMeasure()

                    pathMeasure.setPath(
                        borderPath,
                        false
                    )

                    val totalLength =
                        pathMeasure.length

                    val progressPath =
                        androidx.compose.ui.graphics.Path()

                    pathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = totalLength * progress,
                        destination = progressPath,
                        startWithMoveTo = true
                    )

                    drawPath(
                        path = progressPath,
                        color = OGRed,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2.5.dp.toPx()
                        )
                    )
                }
            }
    ) {

        content()
    }
}