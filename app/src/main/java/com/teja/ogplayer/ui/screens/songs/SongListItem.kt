package com.teja.ogplayer.ui.screens.songs


import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.theme.SongFont
import com.teja.ogplayer.ui.theme.HeadingFont

import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.zIndex


import androidx.compose.runtime.remember
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.FolderIndex
import com.teja.ogplayer.data.music.LibraryStore
import com.teja.ogplayer.data.music.MusicRepository
import com.teja.ogplayer.ui.components.PlayerNav
import com.teja.ogplayer.ui.screens.player.SongInfoDialog

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

private typealias LoadedMetadata =
        com.teja.ogplayer.data.music.SongMetadata

@Composable
fun SongListItem(
    song: Song,
    musicPlayerManager: MusicPlayerManager,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onPlayClick: () -> Unit = {},
    onSongClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onPlayNextClick: () -> Unit = {},
    onAddToQueueClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit = {},
    showRemoveFromPlaylist: Boolean = false,
    showOnlyQueueActions: Boolean = false,
    onRemoveFromPlaylistClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val vm: AllSongsViewModel = viewModel()
    var showInfo by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var infoPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showInfo) {
        if (showInfo) {
            infoPath = FolderIndex.paths(context.applicationContext, LibraryStore.songs.value)[song.id]
        }
    }

    if (showInfo) SongInfoDialog(song, infoPath) { showInfo = false }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = OGBackground,
            title = { Text("Delete from library", fontFamily = HeadingFont, color = OGRed) },
            text = {
                Text(
                    "\"${song.title}\" will be removed from your app library. The file will remain on your device.",
                    fontFamily = SongFont,
                    color = SecondaryText
                )
            },
            confirmButton = {
                Text("Delete", fontFamily = HeadingFont, color = OGRed,
                    modifier = Modifier.clickable {
                        MusicRepository(context.applicationContext).excludeSongs(setOf(song.id))
                        vm.loadSongs()
                        android.widget.Toast.makeText(context, "Removed from library", android.widget.Toast.LENGTH_SHORT).show()
                        showDelete = false
                    }.padding(10.dp))
            },
            dismissButton = {
                Text("Cancel", fontFamily = HeadingFont, color = SecondaryText,
                    modifier = Modifier.clickable { showDelete = false }.padding(10.dp))
            }
        )
    }

    val currentSong = musicPlayerManager.currentSong.value

    val isCurrentlyPlaying =
        currentSong?.id == song.id

    val loaded = rememberSongMetadata(song)

    val artworkImage = remember(loaded.artwork) {
        loaded.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    val displayTitle =
        loaded.title
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: filenameWithoutExtension(song.fileName)

    val displayArtist =
        loaded.artist
            ?.trim()
            ?.takeIf {
                it.isNotBlank() &&
                        !it.equals("<unknown>", ignoreCase = true)
            }
            ?: "Unknown artist"

    val displayAlbum =
        loaded.album
            ?.trim()
            ?.takeIf {
                it.isNotBlank() &&
                        !it.equals("<unknown>", ignoreCase = true)
            }
            ?: "Unknown album"

    val format =
        getAudioFormat(
            mimeType = loaded.mimeType ?: song.mimeType,
            fileName = song.fileName
        )

    val showMoreMenu = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (showMoreMenu.value) 10f else 0f)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 6.dp,
                    vertical = 7.dp
                )
                .clickable {
                    onSongClick()
                }
                .neoShadow(
                    dark = if (isCurrentlyPlaying) OGRed else OGShadowDark,
                    light = if (isCurrentlyPlaying) Color.Transparent else OGShadowLight,
                    offset = if (isCurrentlyPlaying) 0.dp else 4.dp,
                    blur = if (isCurrentlyPlaying) 5.dp else 12.dp,
                    radius = 16.dp
                )
                .background(
                    color = OGBackground,
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = if (isCurrentlyPlaying) 1.5.dp else 0.dp,
                    color = if (isCurrentlyPlaying) OGRed else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(
                    horizontal = 10.dp,
                    vertical = 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // COVER
            if (artworkImage != null) {

                Image(
                    bitmap = artworkImage,
                    contentDescription = "Album artwork",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                )

            } else {

                Row(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            color = OGBackground,
                            shape = RoundedCornerShape(13.dp)
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {

                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Music",
                        tint = SecondaryText,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            // SONG INFORMATION
            Column(
                modifier = Modifier.weight(1f)
            ) {

                // LINE 1 — SONG NAME
                Text(
                    text = displayTitle,
                    fontFamily = SongFont,
                    fontSize = 16.sp,
                    color = PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                // LINE 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = buildString {

                            append(displayArtist)

                            if (
                                displayAlbum.isNotBlank() &&
                                !displayAlbum.equals(
                                    "Unknown album",
                                    ignoreCase = true
                                )
                            ) {
                                append(" · ")
                                append(displayAlbum)
                            }

                            append(" · ")
                            append(format)
                        },
                        fontFamily = HeadingFont,
                        fontSize = 11.sp,
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text = buildTechnicalInfo(
                            bitDepth = loaded.bitDepth,
                            sampleRate = loaded.sampleRate
                                ?: song.sampleRate
                        ),
                        fontFamily = HeadingFont,
                        fontSize = 10.sp,
                        color = OGRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(
                modifier = Modifier.width(8.dp)
            )

            // FAVORITE
            Icon(
                imageVector = if (isFavorite) {
                    Icons.Default.Favorite
                } else {
                    Icons.Default.FavoriteBorder
                },
                contentDescription = if (isFavorite) {
                    "Remove from Favorites"
                } else {
                    "Add to Favorites"
                },
                tint = if (isFavorite) {
                    OGRed
                } else {
                    SecondaryText
                },
                modifier = Modifier
                    .size(21.dp)
                    .clickable {
                        onFavoriteClick()
                    }
            )

            Spacer(
                modifier = Modifier.width(4.dp)
            )

            // MORE + SONG OPTIONS MENU
            Box(
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More",
                    tint = OGRed,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable {
                            showMoreMenu.value = !showMoreMenu.value
                        }
                )

                DropdownMenu(
                    expanded = showMoreMenu.value,
                    onDismissRequest = {
                        showMoreMenu.value = false
                    },
                    modifier = Modifier
                        .background(Color.Transparent),
                    offset = androidx.compose.ui.unit.DpOffset(
                        x = (-8).dp,
                        y = 6.dp
                    ),
                    shape = RectangleShape,
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    properties = androidx.compose.ui.window.PopupProperties(
                        focusable = true
                    )
                ) {
                    SongMoreMenu(
                        onPlayClick = {
                            onPlayClick()
                        },
                        onPlayNextClick = onPlayNextClick,
                        onAddToQueueClick = onAddToQueueClick,
                        onAddToPlaylistClick = onAddToPlaylistClick,
                        showRemoveFromPlaylist = showRemoveFromPlaylist,
                        onRemoveFromPlaylistClick = onRemoveFromPlaylistClick,
                        showOnlyQueueActions = showOnlyQueueActions,
                        onGoToArtist = { PlayerNav.openArtist(song.artist.trim().ifBlank { "" }) },
                        onGoToAlbum = { PlayerNav.openAlbum(song.albumId) },
                        onSongInfo = { showInfo = true },
                        onDeleteFromLibrary = { showDelete = true },
                        onDismiss = {
                            showMoreMenu.value = false
                        },


                    )
                }
            }
        }


    }
}

@Composable
private fun SongMoreMenu(
    modifier: Modifier = Modifier,
    onPlayClick: () -> Unit,
    onPlayNextClick: () -> Unit,
    onAddToQueueClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    showRemoveFromPlaylist: Boolean,
    showOnlyQueueActions: Boolean = false,
    onRemoveFromPlaylistClick: () -> Unit,
    onGoToArtist: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onSongInfo: () -> Unit = {},
    onDeleteFromLibrary: () -> Unit = {},

    onDismiss: () -> Unit
) {

    Column(
        modifier = modifier
            .width(245.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {


        if (showOnlyQueueActions) {
            SongMoreMenuItem(
                icon = Icons.Default.PlaylistPlay,
                text = "Play next",
                onClick = {
                    onPlayNextClick()
                    onDismiss()
                }
            )

            SongMoreMenuItem(
                icon = Icons.Default.QueueMusic,
                text = "Add to queue",
                onClick = {
                    onAddToQueueClick()
                    onDismiss()
                }
            )
        } else {

            SongMoreMenuItem(
                icon = Icons.Default.PlayArrow,
                text = "Play",
                onClick = {
                    onPlayClick()
                    onDismiss()
                }
            )

            SongMoreMenuItem(
                icon = Icons.Default.PlaylistPlay,
                text = "Play next",
                onClick = {
                    onPlayNextClick()
                    onDismiss()
                }
            )

            SongMoreMenuItem(
                icon = Icons.Default.QueueMusic,
                text = "Add to queue",
                onClick = {
                    onAddToQueueClick()
                    onDismiss()
                }
            )

            SongMoreMenuItem(
                icon = Icons.Default.PlaylistAdd,
                text = "Add to playlist",
                onClick = {
                    onAddToPlaylistClick()
                    onDismiss()
                }
            )

            if (showRemoveFromPlaylist) {
                SongMoreMenuItem(
                    icon = Icons.Default.DeleteOutline,
                    text = "Remove from playlist",
                    destructive = true,
                    onClick = {
                        onRemoveFromPlaylistClick()
                        onDismiss()
                    }
                )
            }

            SongMoreMenuItem(icon = Icons.Default.Person, text = "Go to Artist",
                onClick = { onGoToArtist(); onDismiss() })

            SongMoreMenuItem(icon = Icons.Default.Album, text = "Go to Album",
                onClick = { onGoToAlbum(); onDismiss() })

            SongMoreMenuItem(icon = Icons.Default.Info, text = "Song info",
                onClick = { onSongInfo(); onDismiss() })

            SongMoreMenuItem(icon = Icons.Default.DeleteOutline, text = "Delete from library",
                destructive = true, onClick = { onDeleteFromLibrary(); onDismiss() })

        }
    }
}

@Composable
private fun SongMoreMenuItem(
    icon: ImageVector,
    text: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {

    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(
                RoundedCornerShape(16.dp)
            )
            .background(
                color = com.teja.ogplayer.ui.theme.OGColors.background,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = com.teja.ogplayer.ui.theme.OGColors.border,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                onClick()
            }
            .padding(
                horizontal = 12.dp
            ),
        contentAlignment = Alignment.CenterStart
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (destructive) {
                    Color(0xFFFF5555)
                } else {
                    OGRed
                }
            )

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Text(
                text = text,
                fontFamily = SongFont,
                fontSize = 14.sp,
                color = if (destructive) {
                    Color(0xFFFF8A8A)
                } else {
                    PrimaryText
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


private fun filenameWithoutExtension(
    fileName: String
): String {

    val cleanName =
        fileName.substringBeforeLast(
            ".",
            fileName
        )

    return cleanName
        .trim()
        .ifBlank {
            "Unknown title"
        }
}

private fun getAudioFormat(
    mimeType: String?,
    fileName: String
): String {

    return when (
        mimeType
            ?.trim()
            ?.lowercase()
    ) {

        "audio/flac" ->
            "FLAC"

        "audio/wav",
        "audio/x-wav",
        "audio/wave" ->
            "WAV"

        "audio/mpeg",
        "audio/mp3" ->
            "MP3"

        "audio/aac",
        "audio/aacp" ->
            "AAC"

        "audio/mp4",
        "audio/x-m4a" ->
            "M4A"

        "audio/ogg",
        "application/ogg" ->
            "OGG"

        "audio/opus" ->
            "OPUS"

        else ->
            when (
                fileName
                    .substringAfterLast(
                        ".",
                        ""
                    )
                    .lowercase()
            ) {

                "flac" -> "FLAC"
                "wav" -> "WAV"
                "mp3" -> "MP3"
                "aac" -> "AAC"
                "m4a" -> "M4A"
                "ogg" -> "OGG"
                "opus" -> "OPUS"

                else -> "AUDIO"
            }
    }
}

private fun buildTechnicalInfo(
    bitDepth: Int?,
    sampleRate: Int?
): String {

    val details =
        mutableListOf<String>()

    bitDepth
        ?.takeIf { it > 0 }
        ?.let {
            details.add(
                "$it-bit"
            )
        }

    sampleRate
        ?.takeIf { it > 0 }
        ?.let {

            val khz =
                it / 1000f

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