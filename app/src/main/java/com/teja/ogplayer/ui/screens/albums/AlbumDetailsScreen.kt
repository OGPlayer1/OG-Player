package com.teja.ogplayer.ui.screens.albums

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.AlbumArtLoader
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.CreatePlaylistDialog
import com.teja.ogplayer.ui.screens.songs.PlaylistSelectionDialog
import com.teja.ogplayer.ui.screens.songs.SongListItem
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun AlbumDetailsScreen(
    albumId: Long,
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    onBack: () -> Unit = {},
    onHomeClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val songs by viewModel.songs.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    val albumSongs = remember(songs, albumId) {
        songs.filter { it.albumId == albumId }
    }
    val firstSong = albumSongs.firstOrNull()

    val albumName = firstSong?.album?.trim().orEmpty().ifBlank { "Unknown Album" }

    val artists = remember(albumSongs) {
        albumSongs
            .flatMap { it.artist.split(';') }
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("<unknown>", true) }
            .distinct()
            .joinToString("; ")
            .ifBlank { "Unknown Artist" }
    }

    val totalDuration = remember(albumSongs) { albumSongs.sumOf { it.duration } }

    val allFavorite = remember(albumSongs, favoriteSongIds) {
        albumSongs.isNotEmpty() && albumSongs.all { it.id in favoriteSongIds }
    }

    var shuffleOn by rememberSaveable { mutableStateOf(false) }

    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }

    fun playAlbum(start: Song? = null) {
        if (albumSongs.isEmpty()) return
        val first = start ?: if (shuffleOn) albumSongs.random() else albumSongs.first()
        musicPlayerManager.playQueue(albumSongs, first, shuffleOn)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 54.dp),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                bottom = 300.dp
            )
        ) {
            item(key = "album_header") {
                AlbumHeader(
                    artSong = firstSong,
                    albumName = albumName,
                    artists = artists,
                    trackCount = albumSongs.size,
                    durationMs = totalDuration,
                    shuffleOn = shuffleOn,
                    allFavorite = allFavorite,
                    onPlayAll = { playAlbum() },
                    onShuffle = {
                        shuffleOn = !shuffleOn
                        // Reorders the queue immediately if an album is already playing.
                        musicPlayerManager.reorderQueue(albumSongs, shuffleOn)
                    },
                    onFavorite = {
                        val makeFavorite = !allFavorite
                        viewModel.setFavorites(albumSongs.map { it.id }, makeFavorite)
                        Toast.makeText(
                            context,
                            if (makeFavorite) "Album added to Favorites"
                            else "Album removed from Favorites",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
                Spacer(Modifier.height(18.dp))
            }

            items(
                items = albumSongs,
                key = { it.id },
                contentType = { "album_song" }
            ) { song ->
                SongListItem(
                    song = song,
                    musicPlayerManager = musicPlayerManager,
                    isFavorite = song.id in favoriteSongIds,
                    onPlayClick = { playAlbum(song) },
                    onSongClick = { playAlbum(song) },
                    onFavoriteClick = {
                        val added = viewModel.toggleFavorite(song.id)
                        Toast.makeText(
                            context,
                            if (added) "Song added to Favorites"
                            else "Song removed from Favorites",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onPlayNextClick = { musicPlayerManager.addToPlayNext(song) },
                    onAddToQueueClick = {
                        musicPlayerManager.addToQueue(song)
                        Toast.makeText(context, "Added to Queue", Toast.LENGTH_SHORT).show()
                    },
                    onAddToPlaylistClick = {
                        selectedSongForPlaylist = song
                        showPlaylistDialog = true
                    }
                )
            }
        }

        // Fixed top bar: back only
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .align(Alignment.TopCenter)
                .background(OGBackground)
                .zIndex(2f)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = OGRed,
                modifier = Modifier
                    .size(30.dp)
                    .clickable { onBack() }
            )
        }

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(3f),
            selectedItem = OGBottomNavItem.Home,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick,
            // The Next action works only when the current song belongs to the album.
            onNextClick = {
                val current = musicPlayerManager.currentSong.value
                if (current != null && albumSongs.any { it.id == current.id }) {
                    musicPlayerManager.playNext()
                }
            }
        )

        if (showPlaylistDialog) {
            PlaylistSelectionDialog(
                playlists = playlists,
                onPlaylistSelected = { playlistId ->
                    val song = selectedSongForPlaylist
                    val playlist = playlists.firstOrNull { it.id == playlistId }

                    if (song != null && playlist != null) {
                        if (song.id in playlist.songIds) {
                            Toast.makeText(context, "Already in playlist", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addSongToPlaylist(playlistId, song.id)
                            Toast.makeText(context, "Added to playlist", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showPlaylistDialog = false
                    selectedSongForPlaylist = null
                },
                onCreatePlaylist = {
                    showPlaylistDialog = false
                    showCreatePlaylistDialog = true
                },
                onDismiss = {
                    showPlaylistDialog = false
                    selectedSongForPlaylist = null
                }
            )
        }

        if (showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                onCreate = { name ->
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val song = selectedSongForPlaylist
                        val newPlaylist = viewModel.createPlaylist(trimmed)
                        if (song != null) {
                            viewModel.addSongToPlaylist(newPlaylist.id, song.id)
                            Toast.makeText(
                                context,
                                "Playlist created and song added",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        selectedSongForPlaylist = null
                        showCreatePlaylistDialog = false
                    } else {
                        Toast.makeText(context, "Enter playlist name", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = {
                    showCreatePlaylistDialog = false
                    selectedSongForPlaylist = null
                }
            )
        }
    }
}

@Composable
private fun AlbumHeader(
    artSong: Song?,
    albumName: String,
    artists: String,
    trackCount: Int,
    durationMs: Long,
    shuffleOn: Boolean,
    allFavorite: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onFavorite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Raised art card
        Box(
            modifier = Modifier
                .size(230.dp)
                .neoShadow(OGShadowDark, OGShadowLight, 5.dp, 15.dp, 28.dp)
                .background(OGBackground, RoundedCornerShape(28.dp))
                .padding(10.dp)
        ) {
            AlbumArt(artSong)
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = albumName,
            fontFamily = HeadingFont,
            fontSize = 24.sp,
            color = OGRed,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = artists,
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = SecondaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(8.dp))

        AlbumStats(trackCount, durationMs)

        Spacer(Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            NeoCircleButton(
                icon = Icons.Default.PlayArrow,
                tint = OGRed,
                contentDescription = "Play all",
                onClick = onPlayAll
            )
            NeoCircleButton(
                icon = Icons.Default.Shuffle,
                tint = if (shuffleOn) OGRed else SecondaryText,
                active = shuffleOn,
                contentDescription = "Random order",
                onClick = onShuffle
            )
            NeoCircleButton(
                icon = if (allFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                tint = if (allFavorite) OGRed else SecondaryText,
                contentDescription = "Favorite album",
                onClick = onFavorite
            )
        }
    }
}

@Composable
private fun AlbumArt(song: Song?) {
    val context = LocalContext.current.applicationContext

    val thumb = rememberSongMetadata(song).artwork

    var large by remember(song?.id) {
        mutableStateOf(song?.let { AlbumArtLoader.peek(it) })
    }

    LaunchedEffect(song?.id) {
        if (song != null && large == null) {
            large = AlbumArtLoader.load(context, song)
        }
    }

    val bitmap = large ?: thumb
    val image = remember(bitmap) {
        bitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(com.teja.ogplayer.ui.theme.OGColors.deep),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

@Composable
internal fun AlbumStats(trackCount: Int, durationMs: Long) {
    val totalMinutes = (durationMs / 60000L).toInt()
        .coerceAtLeast(if (durationMs > 0L) 1 else 0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    val text = buildAnnotatedString {
        val number = SpanStyle(color = OGRed, fontFamily = HeadingFont)

        withStyle(number) { append("$trackCount") }
        append(if (trackCount == 1) " track" else " tracks")
        append("  ·  ")

        if (hours > 0) {
            withStyle(number) { append("$hours") }
            append(" hr ")
        }
        withStyle(number) { append("$minutes") }
        append(" min")
    }

    Text(
        text = text,
        fontFamily = SongFont,
        fontSize = 13.sp,
        color = SecondaryText
    )
}

@Composable
internal fun NeoCircleButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    active: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 54.dp,
    iconSize: androidx.compose.ui.unit.Dp = 26.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 12.dp, size / 2)
            .background(OGBackground, CircleShape)
            .border(
                width = if (active) 1.5.dp else 0.dp,
                color = if (active) OGRed else Color.Transparent,
                shape = CircleShape
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}