package com.teja.ogplayer.ui.screens.songs


import android.graphics.Bitmap

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import com.teja.ogplayer.ui.components.rememberSongMetadata

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText
private val OGRed = Color(0xFFFF0000)

private data class GridMetadata(
    val artwork: Bitmap? = null,
    val title: String = "",
    val artist: String = ""
)

@Composable
fun SongGridItem(
    song: Song,
    columns: Int,
    musicPlayerManager: MusicPlayerManager,
    modifier: Modifier = Modifier,
    onSongClick: () -> Unit = {}
) {


    val currentSong = musicPlayerManager.currentSong.value

    val isCurrentlyPlaying =
        currentSong?.id == song.id

    val loaded = rememberSongMetadata(song)

    val artworkImage = remember(loaded.artwork) {
        loaded.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    val title =
        loaded.title.orEmpty()
            .ifBlank { song.title }
            .ifBlank { song.fileName.substringBeforeLast(".") }

    val artist =
        loaded.artist.orEmpty()
            .ifBlank { song.artist }
            .ifBlank { "Unknown Artist" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                onSongClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(
                    RoundedCornerShape(
                        when (columns) {
                            6 -> 8.dp
                            5 -> 10.dp
                            else -> 12.dp
                        }
                    )
                )
                .border(
                    width = if (isCurrentlyPlaying) 2.dp else 0.dp,
                    color = if (isCurrentlyPlaying) OGRed else Color.Transparent,
                    shape = RoundedCornerShape(
                        when (columns) {
                            6 -> 8.dp
                            5 -> 10.dp
                            else -> 12.dp
                        }
                    )
                )
                .background(com.teja.ogplayer.ui.theme.OGColors.deep),
            contentAlignment = Alignment.Center
        ) {

            if (artworkImage != null) {
                Image(
                    bitmap = artworkImage,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(
                            RoundedCornerShape(
                                when (columns) {
                                    6 -> 8.dp
                                    5 -> 10.dp
                                    else -> 12.dp
                                }
                            )
                        ),
                    contentScale = ContentScale.Crop
                )

            } else {

                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(
                        when (columns) {
                            6 -> 20.dp
                            5 -> 24.dp
                            else -> 28.dp
                        }
                    ),
                    tint = SecondaryText
                )
            }
        }

        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = when (columns) {
                        6 -> 5.dp
                        5 -> 6.dp
                        else -> 7.dp
                    }
                ),
            fontFamily = SongFont,
            fontSize = when (columns) {
                6 -> 10.sp
                5 -> 12.sp
                else -> 14.sp
            },
            color = PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Text(
            text = artist,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = 1.dp
                ),
            fontFamily = HeadingFont,
            fontSize = when (columns) {
                6 -> 8.sp
                5 -> 9.sp
                else -> 11.sp
            },
            color = SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

