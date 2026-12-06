package com.teja.ogplayer.ui.screens.playlists

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.DropdownMenu
import androidx.compose.ui.window.PopupProperties

import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.foundation.layout.navigationBarsPadding


import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector


import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.R
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.SongListItem
import com.teja.ogplayer.ui.screens.songs.SongGrid
import com.teja.ogplayer.ui.theme.SongFont
import com.teja.ogplayer.data.music.Song
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.zIndex
import com.teja.ogplayer.ui.components.neoInset
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.OGColors
import kotlinx.coroutines.launch


private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val DarkShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val LightShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailsScreen(
    playlistId: Long,
    modifier: Modifier = Modifier,
    viewModel: AllSongsViewModel = viewModel(),
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
) {

    val playlists by viewModel.playlists.collectAsState()

    val songs by viewModel.songs.collectAsState()

    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()

    LaunchedEffect(songs) {

        if (songs.isNotEmpty()) {
            musicPlayerManager.setLibraryPlaylist(songs)
        }
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    val context = LocalContext.current

    val viewPreferences = remember {
        context.getSharedPreferences(
            "og_player_view_preferences",
            android.content.Context.MODE_PRIVATE
        )
    }


    var viewMode by remember {
        mutableStateOf(
            viewPreferences.getString(
                "playlist_view_mode",
                "LIST"
            ) ?: "LIST"
        )
    }

    var showMoreMenu by remember {
        mutableStateOf(false)
    }

    var selectedFilter by remember {
        mutableStateOf("Title")
    }

    var isAscending by remember {
        mutableStateOf(true)
    }

    var showAddToPlaylistSheet by remember {
        mutableStateOf(false)
    }

    var addPlaylistSearchQuery by remember {
        mutableStateOf("")
    }

    var selectedSongIds by remember {
        mutableStateOf<Set<Long>>(emptySet())
    }

    val scope = rememberCoroutineScope()

    val playlistPlaybackMode =
        musicPlayerManager.playbackMode.value

    val playlist =
        playlists.firstOrNull {
            it.id == playlistId
        }

    val playlistSongs =
        playlist?.songIds
            ?.mapNotNull { songId ->
                songs.firstOrNull {
                    it.id == songId
                }
            }
            ?: emptyList()

    val filteredPlaylistSongs =
        remember(
            playlistSongs,
            searchQuery,
            selectedFilter,
            isAscending
        ) {

            val searchedSongs =
                if (searchQuery.isBlank()) {

                    playlistSongs

                } else {

                    val query =
                        searchQuery.trim()

                    playlistSongs.filter { song ->

                        song.title.contains(
                            query,
                            ignoreCase = true
                        ) ||
                                song.artist.contains(
                                    query,
                                    ignoreCase = true
                                ) ||
                                song.album.contains(
                                    query,
                                    ignoreCase = true
                                )
                    }
                }

            when (selectedFilter) {

                "Artist" ->
                    searchedSongs.sortedWith(
                        compareBy(
                            {
                                it.artist
                                    .lowercase()
                                    .ifBlank {
                                        "unknown artist"
                                    }
                            },
                            {
                                it.title.lowercase()
                            }
                        )
                    )

                "Album" ->
                    searchedSongs.sortedWith(
                        compareBy(
                            {
                                val album =
                                    it.album.trim()

                                when {
                                    album.isEmpty() -> 2

                                    album.firstOrNull()
                                        ?.isDigit() == true -> 0

                                    else -> 1
                                }
                            },
                            {
                                it.album.lowercase()
                            },
                            {
                                it.title.lowercase()
                            }
                        )
                    )

                "Title" ->
                    searchedSongs.sortedBy {
                        it.title.lowercase()
                    }

                "A-Z" ->
                    if (isAscending) {

                        searchedSongs.sortedBy {
                            it.title.lowercase()
                        }

                    } else {

                        searchedSongs.sortedByDescending {
                            it.title.lowercase()
                        }
                    }

                else ->
                    searchedSongs
            }
        }



    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            // ─────────────────────────────
            // FIXED TOP SECTION
            // ─────────────────────────────

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)

                    .padding(
                        top = 10.dp,
                        bottom = 10.dp
                    )
            ) {

                // ─────────────────────────
                // PLAYLIST NAME + SEARCH + ACTIONS
                // ─────────────────────────

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // PLAYLIST NAME + COUNT

                    Column(
                        modifier = Modifier.width(102.dp)
                    ) {

                        Text(
                            text = playlist?.name ?: "Playlist",
                            fontFamily = HeadingFont,
                            fontSize = 17.sp,
                            color = OGRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(
                            modifier = Modifier.height(2.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = playlistSongs.size.toString(),
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = OGRed
                            )

                            Spacer(
                                modifier = Modifier.width(4.dp)
                            )

                            Text(
                                text = "songs",
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    // SEARCH BAR

                    PlaylistDetailsSearchField(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    // VIEW MODE

                    PlaylistDetailsIconButton(
                        icon = when (viewMode) {

                            "LIST" ->
                                Icons.Default.ViewList

                            "COMPACT" ->
                                Icons.Default.GridView

                            "SMALL" ->
                                Icons.Default.GridView

                            "MEDIUM" ->
                                Icons.Default.GridView

                            else ->
                                Icons.Default.ViewList
                        },
                        contentDescription = "Change view mode",
                        onClick = {

                            viewMode = when (viewMode) {

                                "LIST" ->
                                    "COMPACT"

                                "COMPACT" ->
                                    "SMALL"

                                "SMALL" ->
                                    "MEDIUM"

                                else ->
                                    "LIST"
                            }

                            viewPreferences
                                .edit()
                                .putString(
                                    "playlist_view_mode",
                                    viewMode
                                )
                                .apply()
                        }
                    )

                    Spacer(
                        modifier = Modifier.width(7.dp)
                    )

                    // THREE DOTS

                    Box {

                        PlaylistDetailsIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = "More",
                            onClick = {
                                showMoreMenu = !showMoreMenu
                            }
                        )

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = {
                                showMoreMenu = false
                            },
                            modifier = Modifier.background(Color.Transparent),
                            offset = androidx.compose.ui.unit.DpOffset(
                                x = (-225).dp,
                                y = 6.dp
                            ),
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            properties = PopupProperties(
                                focusable = true
                            )
                        ) {

                            PlaylistDetailsMoreMenu(
                                onPlayAll = {

                                    showMoreMenu = false

                                    if (playlistSongs.isNotEmpty()) {

                                        musicPlayerManager.setPlaylist(
                                            playlistSongs,
                                            MusicPlayerManager.PlaylistType.PLAYLIST,
                                            playlistId
                                        )

                                        musicPlayerManager.playSong(
                                            playlistSongs.first()
                                        )
                                    }
                                },

                                onRandomOrder = {

                                    showMoreMenu = false

                                    if (playlistSongs.isNotEmpty()) {

                                        val shuffledSongs =
                                            playlistSongs.shuffled()

                                        musicPlayerManager.setPlaylist(
                                            shuffledSongs,
                                            MusicPlayerManager.PlaylistType.PLAYLIST,
                                            playlistId
                                        )

                                        musicPlayerManager.playSong(
                                            shuffledSongs.first()
                                        )
                                    }
                                },

                                onPlayNext = {

                                    showMoreMenu = false

                                    musicPlayerManager.playQueuedNextFromPlaylist(
                                        playlistSongs
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                // ─────────────────────────
                // SHARED QUICK NAVIGATION
                // ─────────────────────────

                OGQuickNavigation(
                    selected = OGNavigationItem.Playlists,
                    onItemSelected = { item ->

                        when (item) {

                            OGNavigationItem.Home ->
                                onHomeClick()

                            OGNavigationItem.AllSongs ->
                                onAllSongsClick()

                            OGNavigationItem.Folders -> onFoldersClick()

                            OGNavigationItem.Playlists ->
                                onPlaylistsClick()

                            OGNavigationItem.Favorites ->
                                onFavoritesClick()

                            OGNavigationItem.TitleAlbum -> onAlbumsClick()

                            OGNavigationItem.Artists -> onArtistsClick()


                            OGNavigationItem.Search -> onSearchClick()
                        }
                    }
                )

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                // ─────────────────────────
                // FILTER TAGS
                // ─────────────────────────

                PlaylistDetailsFilterTags(
                    selectedFilter = selectedFilter,
                    isAscending = isAscending,
                    onFilterSelected = {
                        selectedFilter = it
                    },
                    onToggleAscending = {
                        isAscending = !isAscending
                    }
                )

                Spacer(
                    modifier = Modifier.height(30.dp)
                )

                // ─────────────────────────
                // PLAY / LOOP / ADD
                // ─────────────────────────

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    PlaylistDetailsActionButton(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = "Play all",
                        onClick = {

                            if (filteredPlaylistSongs.isNotEmpty()) {

                                musicPlayerManager.setPlaylist(
                                    filteredPlaylistSongs,
                                    MusicPlayerManager.PlaylistType.PLAYLIST,
                                    playlistId
                                )

                                musicPlayerManager.playSong(
                                    filteredPlaylistSongs.first()
                                )
                            }
                        }
                    )

                    Spacer(
                        modifier = Modifier.width(26.dp)
                    )

                    when (playlistPlaybackMode) {

                        MusicPlayerManager.PlaybackMode.REPEAT_ONE -> {

                            PlaylistDetailsDrawableActionButton(
                                iconRes = R.drawable.ic_repeat_one,
                                contentDescription = "Repeat one",
                                onClick = {

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.REPEAT_PLAYLIST
                                    )
                                }
                            )
                        }

                        MusicPlayerManager.PlaybackMode.REPEAT_PLAYLIST -> {

                            PlaylistDetailsDrawableActionButton(
                                iconRes = R.drawable.ic_repeat_all,
                                contentDescription = "Repeat all",
                                onClick = {

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.SHUFFLE
                                    )
                                }
                            )
                        }

                        MusicPlayerManager.PlaybackMode.SHUFFLE -> {

                            PlaylistDetailsActionButton(
                                icon = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                onClick = {

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.NORMAL
                                    )
                                }
                            )
                        }

                        MusicPlayerManager.PlaybackMode.NORMAL -> {

                            PlaylistDetailsActionButton(
                                icon = Icons.Default.Repeat,
                                contentDescription = "Playback mode",
                                onClick = {

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.REPEAT_ONE
                                    )
                                }
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.width(26.dp)
                    )

                    PlaylistDetailsActionButton(
                        icon = Icons.Default.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        onClick = {
                            addPlaylistSearchQuery = ""
                            selectedSongIds = emptySet()
                            showAddToPlaylistSheet = true
                        }
                    )
                }
            }


            // ─────────────────────────────
// SONG CONTENT
// Same bottom structure as PlaylistScreen
// ─────────────────────────────

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        bottom = 230.dp
                    )
            ) {

                if (playlistSongs.isEmpty()) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = null,
                                tint = SecondaryText,
                                modifier = Modifier.size(42.dp)
                            )

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )

                            Text(
                                text = "No songs in this playlist",
                                fontFamily = SongFont,
                                fontSize = 17.sp,
                                color = SecondaryText
                            )
                        }
                    }

                } else if (filteredPlaylistSongs.isEmpty()) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = null,
                                tint = SecondaryText,
                                modifier = Modifier.size(42.dp)
                            )

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )

                            Text(
                                text = "No matches found",
                                fontFamily = SongFont,
                                fontSize = 17.sp,
                                color = PrimaryText
                            )

                            Spacer(
                                modifier = Modifier.height(6.dp)
                            )

                            Text(
                                text = "Add songs from your library to this playlist.",
                                fontFamily = SongFont,
                                fontSize = 13.sp,
                                color = SecondaryText
                            )
                        }
                    }

                } else {

                    when (viewMode) {

                        "LIST" -> {

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 20.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {

                                items(
                                    items = filteredPlaylistSongs,

                                ) { song ->

                                    SongListItem(
                                        song = song,
                                        musicPlayerManager = musicPlayerManager,

                                        isFavorite =
                                            song.id in favoriteSongIds,

                                        onFavoriteClick = {

                                            val added =
                                                viewModel.toggleFavorite(song.id)

                                            android.widget.Toast
                                                .makeText(
                                                    context,
                                                    if (added) {
                                                        "Song added to Favorites"
                                                    } else {
                                                        "Song removed from Favorites"
                                                    },
                                                    android.widget.Toast.LENGTH_SHORT
                                                )
                                                .show()
                                        },

                                        onSongClick = {

                                            musicPlayerManager.setPlaylist(
                                                playlistSongs,
                                                MusicPlayerManager.PlaylistType.PLAYLIST,
                                                playlistId
                                            )

                                            musicPlayerManager.playSong(
                                                song
                                            )
                                        },

                                        onPlayClick = {

                                            musicPlayerManager.setPlaylist(
                                                playlistSongs,
                                                MusicPlayerManager.PlaylistType.PLAYLIST,
                                                playlistId
                                            )

                                            musicPlayerManager.playSong(
                                                song
                                            )
                                        },

                                        onPlayNextClick = {
                                            musicPlayerManager.addToPlayNext(song)
                                        },

                                        showRemoveFromPlaylist = true,

                                        onRemoveFromPlaylistClick = {

                                            viewModel.removeSongFromPlaylist(
                                                playlistId = playlistId,
                                                songId = song.id
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        "COMPACT" -> {

                            SongGrid(
                                songs = filteredPlaylistSongs,
                                columns = 6,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        playlistSongs,
                                        MusicPlayerManager.PlaylistType.PLAYLIST,
                                        playlistId
                                    )

                                    musicPlayerManager.playSong(
                                        song
                                    )
                                }
                            )
                        }

                        "SMALL" -> {

                            SongGrid(
                                songs = filteredPlaylistSongs,
                                columns = 5,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        playlistSongs,
                                        MusicPlayerManager.PlaylistType.PLAYLIST
                                    )

                                    musicPlayerManager.playSong(
                                        song
                                    )
                                }
                            )
                        }

                        "MEDIUM" -> {

                            SongGrid(
                                songs = filteredPlaylistSongs,
                                columns = 4,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        playlistSongs,
                                        MusicPlayerManager.PlaylistType.PLAYLIST
                                    )

                                    musicPlayerManager.playSong(
                                        song
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        // ─────────────────────────────
        // FIXED BOTTOM PLAYER
        // Matches PlaylistScreen position
        // ─────────────────────────────

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
            .zIndex(5f),
            selectedItem = OGBottomNavItem.Home,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick
        )

        if (showAddToPlaylistSheet) {

            val sheetState =
                rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                )

            val currentPlaylistSongIds =
                playlist?.songIds?.toSet()
                    ?: emptySet()

            val availableSongs =
                songs.filter {
                    it.id !in currentPlaylistSongIds
                }

            val filteredAvailableSongs =
                if (addPlaylistSearchQuery.isBlank()) {
                    availableSongs
                } else {
                    val query =
                        addPlaylistSearchQuery.trim()

                    availableSongs.filter { song ->
                        song.title.contains(
                            query,
                            ignoreCase = true
                        ) ||
                                song.artist.contains(
                                    query,
                                    ignoreCase = true
                                ) ||
                                song.album.contains(
                                    query,
                                    ignoreCase = true
                                )
                    }
                }

            ModalBottomSheet(
                onDismissRequest = {
                    showAddToPlaylistSheet = false
                    addPlaylistSearchQuery = ""
                    selectedSongIds = emptySet()
                },
                sheetState = sheetState,
                containerColor = OGBackground,
                contentColor = PrimaryText,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(52.dp)
                            .height(5.dp)
                            .clip(
                                RoundedCornerShape(50)
                            )
                            .background(
                                OGRed
                            )
                    )
                }
            ) {

                AddSongsToPlaylistSheet(
                    playlistName =
                        playlist?.name ?: "Playlist",

                    searchQuery =
                        addPlaylistSearchQuery,

                    onSearchQueryChange = {
                        addPlaylistSearchQuery = it
                    },

                    songs =
                        filteredAvailableSongs,

                    selectedSongIds =
                        selectedSongIds,

                    onSongSelected = { songId ->

                        selectedSongIds =
                            if (songId in selectedSongIds) {
                                selectedSongIds - songId
                            } else {
                                selectedSongIds + songId
                            }
                    },

                    onSelectAll = {

                        selectedSongIds =
                            if (
                                filteredAvailableSongs.isNotEmpty() &&
                                filteredAvailableSongs.all {
                                    it.id in selectedSongIds
                                }
                            ) {
                                selectedSongIds -
                                        filteredAvailableSongs.map {
                                            it.id
                                        }.toSet()
                            } else {
                                selectedSongIds +
                                        filteredAvailableSongs.map {
                                            it.id
                                        }.toSet()
                            }
                    },

                    onCancel = {
                        scope.launch {
                            sheetState.hide()

                            showAddToPlaylistSheet = false
                            addPlaylistSearchQuery = ""
                            selectedSongIds = emptySet()
                        }
                    },

                    onAdd = {

                        val addedSongs =
                            songs.filter {
                                it.id in selectedSongIds
                            }

                        selectedSongIds.forEach { songId ->

                            viewModel.addSongToPlaylist(
                                playlistId = playlistId,
                                songId = songId
                            )
                        }

                        // Update the active playback queue only
                        // when this playlist is currently being played.
                        if (addedSongs.isNotEmpty()) {

                            musicPlayerManager.updateActivePlaylist(
                                playlistSongs + addedSongs
                            )
                        }

                        scope.launch {
                            sheetState.hide()

                            showAddToPlaylistSheet = false
                            addPlaylistSearchQuery = ""
                            selectedSongIds = emptySet()
                        }
                    }
                )
            }
        }

    }



}


// ─────────────────────────────────────
// SEARCH FIELD
// ─────────────────────────────────────

@Composable
private fun PlaylistDetailsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    Box(
        modifier = modifier
            .height(46.dp)
            .neoInset(15.dp)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.CenterStart
    ) {

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = SongFont,
                fontSize = 14.sp,
                color = OGRed
            ),
            cursorBrush = SolidColor(OGRed),
            decorationBox = { innerTextField ->

                if (query.isEmpty()) {

                    Text(
                        text = "Search songs...",
                        fontFamily = SongFont,
                        fontSize = 14.sp,
                        color = OGRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                innerTextField()
            }
        )
    }
}


// ─────────────────────────────────────
// VIEW / MORE BUTTON
// ─────────────────────────────────────

@Composable
private fun PlaylistDetailsIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {

    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier
            .size(27.dp)
            .clickable {
                onClick()
            },
        tint = OGRed
    )
}


// ─────────────────────────────────────
// FILTER TAGS
// ─────────────────────────────────────

@Composable
private fun PlaylistDetailsFilterTags(
    selectedFilter: String,
    isAscending: Boolean,
    onFilterSelected: (String) -> Unit,
    onToggleAscending: () -> Unit
) {

    val filters = listOf(
        "Title",
        "Artist",
        "Album",
        "A-Z"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(
                rememberScrollState()
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Spacer(
            modifier = Modifier.width(18.dp)
        )

        filters.forEach { filter ->

            val displayText =
                if (filter == "A-Z") {

                    if (isAscending) {
                        "A-Z"
                    } else {
                        "Z-A"
                    }

                } else {
                    filter
                }

            PlaylistDetailsFilterTag(
                text = displayText,
                selected = filter == selectedFilter,
                onClick = {

                    if (filter == "A-Z") {

                        onToggleAscending()

                        onFilterSelected(
                            "A-Z"
                        )

                    } else {

                        onFilterSelected(
                            filter
                        )
                    }
                }
            )
        }

        Spacer(
            modifier = Modifier.width(18.dp)
        )
    }
}


// ─────────────────────────────────────
// FILTER TAG
// ─────────────────────────────────────

@Composable
private fun PlaylistDetailsFilterTag(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier
            .height(38.dp)
            .clickable {
                onClick()
            }
            .drawBehind {

                val offset = 3.dp.toPx()
                val blur = 9.dp.toPx()
                val radius = 19.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {

                        isAntiAlias = true

                        this.color =
                            color.toArgb()

                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(
                            DarkShadow
                        )
                    )

                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(
                            LightShadow
                        )
                    )
                }
            }
            .background(
                color = OGBackground,
                shape = RoundedCornerShape(19.dp)
            )
            .padding(
                horizontal = 16.dp
            ),
        contentAlignment = Alignment.Center
    ) {

        Text(
            text = text,
            fontFamily = SongFont,
            fontSize = 14.sp,
            color =
                if (selected) {
                    OGRed
                } else {
                    SecondaryText
                },
            maxLines = 1
        )
    }
}


// ─────────────────────────────────────
// ACTION BUTTON
// ─────────────────────────────────────

@Composable
private fun PlaylistDetailsActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier
            .size(58.dp)
            .drawBehind {

                val radius = size.minDimension / 2f
                val offset = 5.dp.toPx()
                val blur = 10.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {

                        isAntiAlias = true
                        this.color = color.toArgb()

                        maskFilter = BlurMaskFilter(
                            blur,
                            BlurMaskFilter.Blur.NORMAL
                        )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    // Dark bottom-right shadow
                    nativeCanvas.drawCircle(
                        size.width / 2f + offset,
                        size.height / 2f + offset,
                        radius,
                        shadowPaint(
                            DarkShadow
                        )
                    )

                    // Light top-left highlight
                    nativeCanvas.drawCircle(
                        size.width / 2f - offset,
                        size.height / 2f - offset,
                        radius,
                        shadowPaint(
                            LightShadow
                        )
                    )
                }
            }
            .background(
                color = OGBackground,
                shape = RoundedCornerShape(50)
            )
            .clickable {
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {

        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = OGRed,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun PlaylistDetailsDrawableActionButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {

    Box(
        modifier = Modifier
            .size(58.dp)
            .drawBehind {

                val radius = size.minDimension / 2f
                val offset = 5.dp.toPx()
                val blur = 10.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter = BlurMaskFilter(
                            blur,
                            BlurMaskFilter.Blur.NORMAL
                        )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    nativeCanvas.drawCircle(
                        size.width / 2f + offset,
                        size.height / 2f + offset,
                        radius,
                        shadowPaint(DarkShadow)
                    )

                    nativeCanvas.drawCircle(
                        size.width / 2f - offset,
                        size.height / 2f - offset,
                        radius,
                        shadowPaint(LightShadow)
                    )
                }
            }
            .background(
                color = OGBackground,
                shape = RoundedCornerShape(50)
            )
            .clickable {
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {

        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = OGRed,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun PlaylistDetailsMoreMenu(
    onPlayAll: () -> Unit,
    onRandomOrder: () -> Unit,
    onPlayNext: () -> Unit
) {

    Column(
        modifier = Modifier
            .width(245.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        PlaylistMoreMenuItem(
            icon = Icons.Default.PlayArrow,
            text = "Play all",
            onClick = onPlayAll
        )

        PlaylistMoreMenuItem(
            icon = Icons.Default.Shuffle,
            text = "Random order",
            onClick = onRandomOrder
        )

        PlaylistMoreMenuItem(
            icon = Icons.Default.PlaylistPlay,
            text = "Play next",
            onClick = onPlayNext
        )
    }
}

@Composable
private fun PlaylistMoreMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {

    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .drawBehind {

                val offset = 4.dp.toPx()
                val blur = 12.dp.toPx()
                val radius = 16.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {

                        isAntiAlias = true

                        this.color = color.toArgb()

                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    // Dark shadow
                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(DarkShadow)
                    )

                    // Light highlight
                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(LightShadow)
                    )
                }
            }
            .background(
                color = OGBackground,
                shape = shape
            )
            .border(
                width = 1.dp,
                color = com.teja.ogplayer.ui.theme.OGColors.border,
                shape = shape
            )
            .clickable {
                onClick()
            }
            .padding(
                horizontal = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = OGRed
        )

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        Text(
            text = text,
            fontFamily = SongFont,
            fontSize = 14.sp,
            color = PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


@Composable
private fun AddSongsToPlaylistSheet(
    playlistName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    songs: List<Song>,
    selectedSongIds: Set<Long>,
    onSongSelected: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
    onAdd: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(
                min = 0.dp,
                max = LocalConfiguration.current.screenHeightDp.dp * 0.90f
            )
            .navigationBarsPadding()
            .padding(
                start = 18.dp,
                end = 18.dp,
                bottom = 12.dp
            )
    ) {

        // ADD TO + PLAYLIST NAME
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Add to ",
                fontFamily = SongFont,
                fontSize = 22.sp,
                color = PrimaryText
            )

            Text(
                text = "\"$playlistName\"",
                fontFamily = SongFont,
                fontSize = 22.sp,
                color = OGRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text(
            text = "Select tracks from your library",
            fontFamily = SongFont,
            fontSize = 14.sp,
            color = SecondaryText
        )

        Spacer(
            modifier = Modifier.height(18.dp)
        )

        AddPlaylistSearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange
        )

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        // SELECTED COUNT + SELECT ALL
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = selectedSongIds.size.toString(),
                    fontFamily = HeadingFont,
                    fontSize = 15.sp,
                    color = OGRed
                )

                Spacer(
                    modifier = Modifier.width(4.dp)
                )

                Text(
                    text = "selected",
                    fontFamily = SongFont,
                    fontSize = 14.sp,
                    color = SecondaryText
                )
            }

            Spacer(
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "Select all",
                fontFamily = SongFont,
                fontSize = 14.sp,
                color = OGRed,
                modifier = Modifier.clickable {
                    onSelectAll()
                }
            )
        }

        Spacer(
            modifier = Modifier.height(12.dp)
        )

        // SONG LIBRARY
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            items(
                items = songs,
                key = {
                    it.id
                }
            ) { song ->

                AddPlaylistSongRow(
                    song = song,
                    selected = song.id in selectedSongIds,
                    onClick = {
                        onSongSelected(song.id)
                    }
                )
            }
        }

        Spacer(
            modifier = Modifier.height(14.dp)
        )

        // BOTTOM BUTTONS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {

            AddPlaylistBottomButton(
                text = "Cancel",
                enabled = true,
                modifier = Modifier.weight(1f),
                onClick = onCancel
            )

            AddPlaylistBottomButton(
                text = "Add track",
                enabled = selectedSongIds.isNotEmpty(),
                modifier = Modifier.weight(1f),
                onClick = onAdd
            )
        }
    }
}

@Composable
private fun AddPlaylistSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {

    val outerShape =
        RoundedCornerShape(17.dp)

    val innerShape =
        RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(outerShape)
            .drawBehind {

                val offset = 4.dp.toPx()
                val blur = 12.dp.toPx()
                val radius = 17.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    // RAISED DARK SHADOW
                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(
                            DarkShadow
                        )
                    )

                    // RAISED LIGHT HIGHLIGHT
                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(
                            LightShadow
                        )
                    )
                }
            }
            .background(
                OGBackground,
                outerShape
            )
            .padding(5.dp)
    ) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(
                    com.teja.ogplayer.ui.theme.OGColors.inset
                )
                .drawBehind {

                    val radius = 14.dp.toPx()
                    val offset = 2.dp.toPx()
                    val blur = 5.dp.toPx()

                    fun shadowPaint(
                        color: Color
                    ): AndroidPaint =
                        AndroidPaint().apply {
                            isAntiAlias = true
                            this.color =
                                color.toArgb()
                            maskFilter =
                                BlurMaskFilter(
                                    blur,
                                    BlurMaskFilter.Blur.NORMAL
                                )
                        }

                    drawIntoCanvas { canvas ->

                        val nativeCanvas =
                            canvas.nativeCanvas

                        // INSET DARK SHADOW
                        nativeCanvas.drawRoundRect(
                            offset,
                            offset,
                            size.width - offset,
                            size.height - offset,
                            radius,
                            radius,
                            shadowPaint(
                                DarkShadow
                            )
                        )

                        // INNER LIGHT EDGE
                        nativeCanvas.drawRoundRect(
                            -offset,
                            -offset,
                            size.width + offset,
                            size.height + offset,
                            radius,
                            radius,
                            shadowPaint(
                                LightShadow
                            )
                        )
                    }
                }
                .border(
                    width = 1.dp,
                    color = com.teja.ogplayer.ui.theme.OGColors.border,
                    shape = innerShape
                )
                .padding(
                    horizontal = 16.dp
                ),
            contentAlignment =
                Alignment.CenterStart
        ) {

            // NO SEARCH ICON
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = SongFont,
                    fontSize = 15.sp,
                    color = PrimaryText
                ),
                cursorBrush =
                    SolidColor(OGRed),
                decorationBox = {
                        innerTextField ->

                    if (query.isEmpty()) {

                        Text(
                            text = "Search library...",
                            fontFamily = SongFont,
                            fontSize = 15.sp,
                            color = OGRed,
                            maxLines = 1
                        )
                    }

                    innerTextField()
                }
            )
        }
    }
}

@Composable
private fun AddPlaylistSongRow(
    song: Song,
    selected: Boolean,
    onClick: () -> Unit
) {

    val shape =
        RoundedCornerShape(16.dp)

    val format =
        when {

            song.fileName
                .lowercase()
                .endsWith(".flac") ->
                "FLAC"

            song.fileName
                .lowercase()
                .endsWith(".wav") ->
                "WAV"

            song.fileName
                .lowercase()
                .endsWith(".mp3") ->
                "MP3"

            song.fileName
                .lowercase()
                .endsWith(".aac") ->
                "AAC"

            song.mimeType
                ?.lowercase()
                ?.contains("flac") == true ->
                "FLAC"

            song.mimeType
                ?.lowercase()
                ?.contains("wav") == true ->
                "WAV"

            song.mimeType
                ?.lowercase()
                ?.contains("mpeg") == true ->
                "MP3"

            else ->
                "AUDIO"
        }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .drawBehind {

                val offset = 4.dp.toPx()
                val blur = 12.dp.toPx()
                val radius = 16.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    // DARK RAISED SHADOW
                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(
                            DarkShadow
                        )
                    )

                    // LIGHT RAISED HIGHLIGHT
                    nativeCanvas.drawRoundRect(
                        -offset,
                        -offset,
                        size.width - offset,
                        size.height - offset,
                        radius,
                        radius,
                        shadowPaint(
                            LightShadow
                        )
                    )
                }
            }
            .background(
                OGBackground,
                RoundedCornerShape(16.dp)
            )
            .clip(
                RoundedCornerShape(16.dp)
            )
            .clickable {
                onClick()
            }
            .padding(
                horizontal = 12.dp
            ),
        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Checkbox(
            checked = selected,
            onCheckedChange = {
                onClick()
            },
            colors =
                CheckboxDefaults.colors(
                    checkedColor = OGRed,
                    uncheckedColor = SecondaryText,
                    checkmarkColor = OGColors.primaryText
                )
        )

        Spacer(
            modifier = Modifier.width(8.dp)
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = song.title,
                fontFamily = SongFont,
                fontSize = 15.sp,
                color = PrimaryText,
                maxLines = 1,
                overflow =
                    TextOverflow.Ellipsis
            )

            Spacer(
                modifier = Modifier.height(3.dp)
            )

            Text(
                text =
                    "${song.artist.ifBlank { "Unknown Artist" }} · $format",
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = SecondaryText,
                maxLines = 1,
                overflow =
                    TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddPlaylistBottomButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {

    val shape =
        RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .height(54.dp)
            .drawBehind {

                val offset = 4.dp.toPx()
                val blur = 12.dp.toPx()
                val radius = 26.dp.toPx()

                fun shadowPaint(
                    color: Color
                ): AndroidPaint =
                    AndroidPaint().apply {
                        isAntiAlias = true
                        this.color = color.toArgb()
                        maskFilter =
                            BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                    }

                drawIntoCanvas { canvas ->

                    val nativeCanvas =
                        canvas.nativeCanvas

                    if (enabled) {

                        // DARK SHADOW
                        nativeCanvas.drawRoundRect(
                            offset,
                            offset,
                            size.width + offset,
                            size.height + offset,
                            radius,
                            radius,
                            shadowPaint(
                                DarkShadow
                            )
                        )

                        // LIGHT HIGHLIGHT
                        nativeCanvas.drawRoundRect(
                            -offset,
                            -offset,
                            size.width - offset,
                            size.height - offset,
                            radius,
                            radius,
                            shadowPaint(
                                LightShadow
                            )
                        )
                    }
                }
            }
            .background(
                if (enabled) {
                    OGBackground
                } else {
                    Color(0xFF292B30)
                },
                shape
            )
            .clip(shape)
            .border(
                width = 1.dp,
                color = com.teja.ogplayer.ui.theme.OGColors.border,
                shape = shape
            )
            .clickable(
                enabled = enabled
            ) {
                onClick()
            },
        contentAlignment =
            Alignment.Center
    ) {

        Text(
            text = text,
            fontFamily = SongFont,
            fontSize = 15.sp,
            color =
                when {

                    text == "Add track" &&
                            enabled ->
                        OGRed

                    enabled ->
                        SecondaryText

                    else ->
                        Color(0xFF777A80)
                }
        )
    }
}