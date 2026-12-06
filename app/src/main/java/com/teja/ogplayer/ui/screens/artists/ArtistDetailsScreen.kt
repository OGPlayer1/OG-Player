package com.teja.ogplayer.ui.screens.artists

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.People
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.teja.ogplayer.ui.screens.albums.AlbumStats
import com.teja.ogplayer.ui.screens.albums.NeoCircleButton
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.CreatePlaylistDialog
import com.teja.ogplayer.ui.screens.songs.PlaylistSelectionDialog
import com.teja.ogplayer.ui.screens.songs.SongListItem
import com.teja.ogplayer.ui.theme.HeadingFont

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun ArtistDetailsScreen(
    artistName: String,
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

    val artistSongs = remember(songs, artistName) {
        songs.filter { it.artist.trim() == artistName }
    }
    val artSong = artistSongs.firstOrNull()

    val totalDuration = remember(artistSongs) { artistSongs.sumOf { it.duration } }

    val allFavorite = remember(artistSongs, favoriteSongIds) {
        artistSongs.isNotEmpty() && artistSongs.all { it.id in favoriteSongIds }
    }

    var shuffleOn by rememberSaveable { mutableStateOf(false) }

    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }

    fun playArtist(start: Song? = null) {
        if (artistSongs.isEmpty()) return
        val first = start ?: if (shuffleOn) artistSongs.random() else artistSongs.first()
        musicPlayerManager.playQueue(artistSongs, first, shuffleOn)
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
            item(key = "artist_header") {
                ArtistHeader(
                    artSong = artSong,
                    name = artistName,
                    trackCount = artistSongs.size,
                    durationMs = totalDuration,
                    shuffleOn = shuffleOn,
                    allFavorite = allFavorite,
                    onPlayAll = { playArtist() },
                    onShuffle = {
                        shuffleOn = !shuffleOn
                        musicPlayerManager.reorderQueue(artistSongs, shuffleOn)
                    },
                    onFavorite = {
                        val makeFavorite = !allFavorite
                        viewModel.setFavorites(artistSongs.map { it.id }, makeFavorite)
                        Toast.makeText(
                            context,
                            if (makeFavorite) "Artist songs added to Favorites"
                            else "Artist songs removed from Favorites",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
                Spacer(Modifier.height(18.dp))
            }

            items(
                items = artistSongs,
                key = { it.id },
                contentType = { "artist_song" }
            ) { song ->
                SongListItem(
                    song = song,
                    musicPlayerManager = musicPlayerManager,
                    isFavorite = song.id in favoriteSongIds,
                    onPlayClick = { playArtist(song) },
                    onSongClick = { playArtist(song) },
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
            onNextClick = {
                val current = musicPlayerManager.currentSong.value
                if (current != null && artistSongs.any { it.id == current.id }) {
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
private fun ArtistHeader(
    artSong: Song?,
    name: String,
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
        Box(
            modifier = Modifier
                .size(230.dp)
                .neoShadow(OGShadowDark, OGShadowLight, 5.dp, 15.dp, 20.dp, circular = true)
                .background(OGBackground, CircleShape)
                .padding(9.dp)
        ) {
            ArtistArt(artSong)
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = name,
            fontFamily = HeadingFont,
            fontSize = 24.sp,
            color = OGRed,
            textAlign = TextAlign.Center,
            maxLines = 3,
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
                contentDescription = "Favorite artist songs",
                onClick = onFavorite
            )
        }
    }
}

@Composable
private fun ArtistArt(song: Song?) {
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
            .clip(CircleShape)
            .background(com.teja.ogplayer.ui.theme.OGColors.deep),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Artist art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.People,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}