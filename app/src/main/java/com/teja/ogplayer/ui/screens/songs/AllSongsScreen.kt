
package com.teja.ogplayer.ui.screens.songs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.viewmodel.compose.viewModel
import android.graphics.BlurMaskFilter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.clickable
import android.graphics.Paint as AndroidPaint
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.theme.OGFont
import com.teja.ogplayer.ui.theme.SongFont

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.DropdownMenu
import com.teja.ogplayer.ui.theme.HeadingFont
import androidx.compose.ui.zIndex
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer

import com.teja.ogplayer.data.music.MusicRepository


import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.graphics.Brush

import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import com.teja.ogplayer.data.music.Song
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.Surface
import com.teja.ogplayer.ui.components.neoInset

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val DarkShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val LightShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun AllSongsScreen(
    modifier: Modifier = Modifier,
    viewModel: AllSongsViewModel = viewModel(),
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
) {
    val songs by viewModel.songs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    val context = androidx.compose.ui.platform.LocalContext.current

    val musicRepository = remember {
        MusicRepository(context)
    }



    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedFilter by remember {
        mutableStateOf("Title")
    }

    var isAscending by remember {
        mutableStateOf(true)
    }

    val viewPreferences = remember {
        context.getSharedPreferences(
            "og_player_view_preferences",
            android.content.Context.MODE_PRIVATE
        )
    }

    var viewMode by remember {
        mutableStateOf(
            viewPreferences.getString(
                "all_songs_view_mode",
                "LIST"
            ) ?: "LIST"
        )
    }

    var showMoreMenu by remember {
        mutableStateOf(false)
    }

    var showDuplicateDialog by remember {
        mutableStateOf(false)
    }

    var isScanningDuplicates by remember {
        mutableStateOf(false)
    }

    var duplicateScanProgress by remember {
        mutableStateOf(0)
    }

    var duplicateGroups by remember {
        mutableStateOf<List<com.teja.ogplayer.data.music.DuplicateGroup>>(
            emptyList()
        )
    }

    var pendingDeleteIds by remember {
        mutableStateOf<Set<Long>>(emptySet())
    }

    var showDeleteConfirmation by remember {
        mutableStateOf(false)
    }

    var showPlaylistDialog by remember {
        mutableStateOf(false)
    }

    var selectedSongForPlaylist by remember {
        mutableStateOf<Song?>(null)
    }

    var showCreatePlaylistDialog by remember {
        mutableStateOf(false)
    }

    val deleteLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->

            if (result.resultCode ==
                android.app.Activity.RESULT_OK
            ) {
                pendingDeleteIds = emptySet()
                showDeleteConfirmation = false
                showDuplicateDialog = false
                duplicateGroups = emptyList()

                viewModel.loadSongs()
            }
        }


    fun cycleViewMode() {

        viewMode = when (viewMode) {

            "LIST" -> "COMPACT"

            "COMPACT" -> "SMALL"

            "SMALL" -> "MEDIUM"

            else -> "LIST"
        }

        viewPreferences
            .edit()
            .putString(
                "all_songs_view_mode",
                viewMode
            )
            .apply()
    }


    val filteredSongs = remember(
        songs,
        searchQuery,
        selectedFilter,
        isAscending,
        favoriteSongIds
    ) {
        val searchedSongs =
            if (searchQuery.isBlank()) {
                songs
            } else {
                songs.filter { song ->
                    song.title.contains(
                        searchQuery,
                        ignoreCase = true
                    ) ||
                            song.artist.contains(
                                searchQuery,
                                ignoreCase = true
                            ) ||
                            song.album.contains(
                                searchQuery,
                                ignoreCase = true
                            )
                }
            }

        when (selectedFilter) {

            "Artist" ->
                searchedSongs.sortedWith(
                    compareBy(
                        { it.artist.lowercase().ifBlank { "unknown artist" } },
                        { it.title.lowercase() }
                    )
                )

            "Album" ->
                searchedSongs.sortedWith(
                    compareBy(
                        {
                            val album = it.album.trim()

                            when {
                                album.isEmpty() -> 2
                                album.firstOrNull()?.isDigit() == true -> 0
                                else -> 1
                            }
                        },
                        { it.album.lowercase() },
                        { it.title.lowercase() }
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

            "Favorites" ->
                searchedSongs.filter {
                    it.id in favoriteSongIds
                }

            "Hi-Res" ->
                searchedSongs.filter { song ->

                    val sampleRate =
                        song.sampleRate ?: 0

                    val format =
                        song.mimeType
                            ?.lowercase()
                            ?: song.fileName
                                .substringAfterLast(
                                    ".",
                                    ""
                                )
                                .lowercase()

                    val isLossless =
                        format.contains("flac") ||
                                format.contains("wav") ||
                                format.contains("alac") ||
                                song.fileName
                                    .lowercase()
                                    .let {
                                        it.endsWith(".flac") ||
                                                it.endsWith(".wav") ||
                                                it.endsWith(".alac")
                                    }

                    isLossless && sampleRate >= 96000
                }

            "FLAC" ->
                searchedSongs.filter {
                    it.mimeType
                        ?.lowercase()
                        ?.contains("flac") == true ||
                            it.fileName
                                .lowercase()
                                .endsWith(".flac")
                }

            "WAV" ->
                searchedSongs.filter {
                    it.mimeType
                        ?.lowercase()
                        ?.let {
                            it == "audio/wav" ||
                                    it == "audio/x-wav" ||
                                    it == "audio/wave"
                        } == true ||
                            it.fileName
                                .lowercase()
                                .endsWith(".wav")
                }

            else ->
                searchedSongs
        }
    }




    LaunchedEffect(songs) {
        musicPlayerManager.setLibraryPlaylist(songs)
    }
    LaunchedEffect(showDuplicateDialog) {

        if (!showDuplicateDialog || !isScanningDuplicates) {
            return@LaunchedEffect
        }

        try {

            duplicateScanProgress = 0

            val result =
                musicRepository.findDuplicateGroups { progress ->
                    duplicateScanProgress =
                        progress.coerceIn(0, 100)
                }

            duplicateGroups = result

            duplicateScanProgress = 100

            kotlinx.coroutines.delay(300)

        } catch (e: Exception) {

            duplicateGroups = emptyList()
            duplicateScanProgress = 100

        } finally {

            isScanningDuplicates = false
        }
    }

    LaunchedEffect(showDeleteConfirmation) {

        if (!showDeleteConfirmation) {
            return@LaunchedEffect
        }

        try {
            val intentSender =
                musicRepository.createDeleteRequest(
                    pendingDeleteIds
                )

            if (intentSender != null) {

                deleteLauncher.launch(
                    IntentSenderRequest.Builder(
                        intentSender
                    ).build()
                )

            } else {
                showDeleteConfirmation = false

                android.widget.Toast
                    .makeText(
                        context,
                        "Unable to create delete request",
                        android.widget.Toast.LENGTH_SHORT
                    )
                    .show()
            }

        } catch (e: Exception) {

            showDeleteConfirmation = false

            android.widget.Toast
                .makeText(
                    context,
                    "Unable to delete selected files",
                    android.widget.Toast.LENGTH_SHORT
                )
                .show()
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
                // BRAND + SEARCH + ACTIONS
                // ─────────────────────────

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // OG MUSIC + COUNT
                    Column(
                        modifier = Modifier.width(102.dp)
                    ) {

                        Text(
                            text = "ALL SONGS",
                            fontFamily = HeadingFont,
                            fontSize = 17.sp,
                            color = OGRed
                        )

                        Spacer(
                            modifier = Modifier.height(2.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Text(
                                text = songs.size.toString(),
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

                    // SEARCH
                    SearchField(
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
                    NeomorphicIconButton(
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
                            cycleViewMode()
                        }
                    )

                    Spacer(
                        modifier = Modifier.width(7.dp)
                    )

                    // MORE
                    Box {
                        NeomorphicIconButton(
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
                            properties = androidx.compose.ui.window.PopupProperties(
                                focusable = true
                            )
                        ) {
                            MoreOptionsMenu(
                                onDismiss = {
                                    showMoreMenu = false
                                },
                                onPlayAll = {
                                    showMoreMenu = false
                                    musicPlayerManager.playAll()
                                },
                                onRandomOrder = {
                                    showMoreMenu = false
                                    musicPlayerManager.playRandom()
                                },
                                onPlayNext = {
                                    showMoreMenu = false
                                    musicPlayerManager.playQueuedNextNow()
                                },
                                onRemoveDuplicates = {
                                    showMoreMenu = false

                                    duplicateScanProgress = 0
                                    duplicateGroups = emptyList()
                                    isScanningDuplicates = true
                                    showDuplicateDialog = true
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
                    selected = OGNavigationItem.AllSongs,
                    onItemSelected = { item ->
                        when (item) {
                            OGNavigationItem.Home -> onHomeClick()

                            OGNavigationItem.Folders -> onFoldersClick()

                            OGNavigationItem.Playlists -> onPlaylistsClick()

                            OGNavigationItem.Favorites -> onFavoritesClick()

                            OGNavigationItem.TitleAlbum -> onAlbumsClick()

                            OGNavigationItem.Artists -> onArtistsClick()

                            OGNavigationItem.Search -> onSearchClick()

                            else -> {}
                        }
                    }
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                SongFilterTags(
                    selectedFilter = selectedFilter,
                    isAscending = isAscending,
                    onFilterSelected = {
                        selectedFilter = it
                    },
                    onToggleAscending = {
                        isAscending = !isAscending
                    }
                )
            }

            // ─────────────────────────────
            // SONG CONTENT
            // ─────────────────────────────

            when {

                isLoading -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = "Scanning music...",
                            fontFamily = SongFont,
                            fontSize = 18.sp,
                            color = PrimaryText
                        )
                    }
                }

                error != null -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = error
                                ?: "Unable to load songs",
                            color = OGRed
                        )
                    }
                }

                filteredSongs.isEmpty() -> {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "No songs found"
                            } else {
                                "No matching songs"
                            },
                            fontFamily = SongFont,
                            fontSize = 18.sp,
                            color = SecondaryText
                        )
                    }
                }

                else -> {

                    when (viewMode) {

                        "LIST" -> {

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding =
                                    androidx.compose.foundation.layout.PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 8.dp,
                                        bottom = 300.dp
                                    )
                            ) {

                                items(
                                    items = filteredSongs,
                                    key = { it.id }
                                ) { song ->

                                    SongListItem(
                                        song = song,
                                        musicPlayerManager = musicPlayerManager,
                                        isFavorite =
                                            song.id in favoriteSongIds,
                                        onPlayClick = {
                                            musicPlayerManager.setPlaylist(
                                                filteredSongs,
                                                MusicPlayerManager.PlaylistType.ALL_SONGS
                                            )

                                            musicPlayerManager.playSong(song)
                                        },

                                        onSongClick = {
                                            musicPlayerManager.setPlaylist(
                                                filteredSongs,
                                                MusicPlayerManager.PlaylistType.ALL_SONGS
                                            )

                                            musicPlayerManager.playSong(song)
                                        },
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
                                        onPlayNextClick = {
                                            musicPlayerManager.addToPlayNext(song)
                                        },
                                        onAddToQueueClick = {
                                            musicPlayerManager.addToQueue(song)

                                            android.widget.Toast
                                                .makeText(
                                                    context,
                                                    "Added to Queue",
                                                    android.widget.Toast.LENGTH_SHORT
                                                )
                                                .show()
                                        },
                                        onAddToPlaylistClick = {
                                            selectedSongForPlaylist = song
                                            showPlaylistDialog = true
                                        }
                                    )
                                }
                            }
                        }

                        "COMPACT" -> {

                            SongGrid(
                                songs = filteredSongs,
                                columns = 6,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        filteredSongs,
                                        MusicPlayerManager.PlaylistType.ALL_SONGS
                                    )

                                    musicPlayerManager.playSong(song)
                                }
                            )
                        }

                        "SMALL" -> {

                            SongGrid(
                                songs = filteredSongs,
                                columns = 5,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        filteredSongs,
                                        MusicPlayerManager.PlaylistType.ALL_SONGS
                                    )

                                    musicPlayerManager.playSong(song)
                                }
                            )
                        }

                        "MEDIUM" -> {

                            SongGrid(
                                songs = filteredSongs,
                                columns = 4,
                                musicPlayerManager = musicPlayerManager,
                                onSongClick = { song ->

                                    musicPlayerManager.setPlaylist(
                                        filteredSongs,
                                        MusicPlayerManager.PlaylistType.ALL_SONGS
                                    )

                                    musicPlayerManager.playSong(song)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showDuplicateDialog) {

            Dialog(
                onDismissRequest = {
                    showDuplicateDialog = false
                    isScanningDuplicates = false
                },
                properties = DialogProperties(
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    usePlatformDefaultWidth = false
                )
            ) {

                DuplicateScanDialog(
                    progress = duplicateScanProgress,
                    isScanning = isScanningDuplicates,
                    duplicateGroups = duplicateGroups,

                    onRemoveFromLibrary = { selectedIds ->
                        musicRepository.excludeSongs(selectedIds)

                        showDuplicateDialog = false
                        viewModel.loadSongs()
                    },

                    onPermanentlyDelete = { selectedIds ->
                        pendingDeleteIds = selectedIds
                        showDeleteConfirmation = true
                    }
                )
            }
        }

        if (showPlaylistDialog) {
            PlaylistSelectionDialog(
                playlists = playlists,
                onPlaylistSelected = { playlistId ->

                    val song =
                        selectedSongForPlaylist

                    val selectedPlaylist =
                        playlists.firstOrNull {
                            it.id == playlistId
                        }

                    if (song != null && selectedPlaylist != null) {

                        if (song.id in selectedPlaylist.songIds) {

                            Toast.makeText(
                                context,
                                "Already in playlist",
                                Toast.LENGTH_SHORT
                            ).show()

                        } else {

                            viewModel.addSongToPlaylist(
                                playlistId = playlistId,
                                songId = song.id
                            )

                            Toast.makeText(
                                context,
                                "Added to playlist",
                                Toast.LENGTH_SHORT
                            ).show()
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
                onCreate = { playlistName ->

                    val trimmedName =
                        playlistName.trim()

                    if (trimmedName.isNotEmpty()) {

                        val song =
                            selectedSongForPlaylist

                        val newPlaylist =
                            viewModel.createPlaylist(
                                name = trimmedName
                            )

                        if (song != null) {
                            viewModel.addSongToPlaylist(
                                playlistId = newPlaylist.id,
                                songId = song.id
                            )

                            Toast.makeText(
                                context,
                                "Playlist created and song added",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        selectedSongForPlaylist = null
                        showCreatePlaylistDialog = false

                    } else {
                        Toast.makeText(
                            context,
                            "Enter playlist name",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onDismiss = {
                    showCreatePlaylistDialog = false
                    selectedSongForPlaylist = null
                }
            )
        }

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f),
            selectedItem = OGBottomNavItem.Home,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick
        )

    }
}

@Composable
fun SongGrid(
    songs: List<com.teja.ogplayer.data.music.Song>,
    columns: Int,
    musicPlayerManager: MusicPlayerManager,
    onSongClick: (com.teja.ogplayer.data.music.Song) -> Unit
) {

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            androidx.compose.foundation.layout.PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 10.dp,
                bottom = 300.dp
            ),
        horizontalArrangement =
            Arrangement.spacedBy(
                when (columns) {
                    6 -> 7.dp
                    5 -> 10.dp
                    else -> 14.dp
                }
            ),
        verticalArrangement =
            Arrangement.spacedBy(
                when (columns) {
                    6 -> 14.dp
                    5 -> 18.dp
                    else -> 22.dp
                }
            )
    ) {

        items(
            items = songs,
            key = { it.id }
        ) { song ->

            SongGridItem(
                song = song,
                columns = columns,
                musicPlayerManager = musicPlayerManager,
                onSongClick = {
                    onSongClick(song)
                }
            )
        }
    }
}

// ─────────────────────────────────────
// SEARCH FIELD
// ─────────────────────────────────────

@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search Song"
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
                        text = placeholder,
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
// NEOMORPHIC ICON BUTTON
// ─────────────────────────────────────

@Composable
internal fun NeomorphicIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit = {}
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


@Composable
private fun SongFilterTags(
    selectedFilter: String,
    isAscending: Boolean,
    onFilterSelected: (String) -> Unit,
    onToggleAscending: () -> Unit
) {

    val filters = listOf(
        "Title",
        "Artist",
        "Album",
        "A-Z",
        "Favorites",
        "Hi-Res",
        "FLAC",
        "WAV"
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
                    if (isAscending) "A-Z" else "Z-A"
                } else {
                    filter
                }

            FilterTag(
                text = displayText,
                selected = filter == selectedFilter,
                onClick = {
                    if (filter == "A-Z") {
                        onToggleAscending()
                        onFilterSelected("A-Z")
                    } else {
                        onFilterSelected(filter)
                    }
                }
            )
        }

        Spacer(
            modifier = Modifier.width(18.dp)
        )
    }
}

@Composable
internal fun FilterTag(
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
                        this.color = color.toArgb()
                        maskFilter = BlurMaskFilter(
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
            fontSize = 13.sp,
            color = if (selected) {
                OGRed
            } else {
                SecondaryText
            },
            maxLines = 1
        )
    }
}

@Composable
private fun MoreOptionsMenu(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onRandomOrder: () -> Unit,
    onPlayNext: () -> Unit,
    onRemoveDuplicates: () -> Unit
) {

    Column(
        modifier = modifier
            .width(245.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        MoreMenuItem(
            icon = Icons.Default.PlayArrow,
            text = "Play all",
            onClick = onPlayAll
        )

        MoreMenuItem(
            icon = Icons.Default.Shuffle,
            text = "Random order",
            onClick = onRandomOrder
        )

        MoreMenuItem(
            icon = Icons.Default.PlaylistPlay,
            text = "Play next",
            onClick = onPlayNext
        )

        MoreMenuItem(
            icon = Icons.Default.RemoveCircleOutline,
            text = "Remove duplicates",
            onClick = onRemoveDuplicates
        )
    }
}

@Composable
internal fun MoreMenuItem(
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

                // Same neomorphic shadow used by SongListItem.
                val offset = 4.dp.toPx()
                val blur = 12.dp.toPx()
                val radius = 16.dp.toPx()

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

                    nativeCanvas.drawRoundRect(
                        offset,
                        offset,
                        size.width + offset,
                        size.height + offset,
                        radius,
                        radius,
                        shadowPaint(DarkShadow)
                    )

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

        // No icon background — only the OG red icon.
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
private fun DuplicateScanDialog(
    progress: Int,
    isScanning: Boolean,
    duplicateGroups: List<com.teja.ogplayer.data.music.DuplicateGroup>,
    onRemoveFromLibrary: (Set<Long>) -> Unit,
    onPermanentlyDelete: (Set<Long>) -> Unit
) {
    var selectedDuplicateIds by remember {
        mutableStateOf<Set<Long>>(emptySet())
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0, 100) / 100f,
        animationSpec = tween(
            durationMillis = 120
        ),
        label = "duplicate_scan_progress"
    )

    val dialogShape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .widthIn(min = 340.dp, max = 400.dp)
            .heightIn(
                min = 230.dp,
                max = 640.dp
            )
            .clip(dialogShape)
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
                        maskFilter = BlurMaskFilter(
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
                        shadowPaint(DarkShadow)
                    )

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
                shape = dialogShape
            )
            .border(
                width = 1.dp,
                color = com.teja.ogplayer.ui.theme.OGColors.border,
                shape = dialogShape
            )
            .padding(
                horizontal = 18.dp,
                vertical = 20.dp
            ),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isScanning) {
                // ─────────────────────────────
                // OG PROGRESS
                // ─────────────────────────────

                val fillProgress = animatedProgress.coerceIn(0f, 1f)

                val dimColor = com.teja.ogplayer.ui.theme.OGColors.border

                val ogBrush =
                    if (fillProgress <= 0f) {

                        Brush.linearGradient(
                            colors = listOf(
                                dimColor,
                                dimColor
                            )
                        )

                    } else if (fillProgress >= 1f) {

                        Brush.horizontalGradient(
                            colors = listOf(
                                OGRed,
                                Color.Black
                            )
                        )

                    } else {

                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to OGRed,
                                (fillProgress * 0.75f) to Color.Black,
                                fillProgress to dimColor,
                                1.0f to dimColor
                            )
                        )
                    }

                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = "OG",
                        fontFamily = OGFont,
                        fontSize = 78.sp,
                        style = TextStyle(
                            brush = ogBrush
                        )
                    )
                }

                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                Text(
                    text = if (isScanning) {
                        "Scanning duplicates..."
                    } else {
                        "Scan complete"
                    },
                    fontFamily = SongFont,
                    fontSize = 12.sp,
                    color = PrimaryText
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    fontFamily = SongFont,
                    fontSize = 10.sp,
                    color = SecondaryText
                )
            }

            if (!isScanning) {

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                if (duplicateGroups.isEmpty()) {

                    Text(
                        text = "No duplicates found",
                        fontFamily = SongFont,
                        fontSize = 15.sp,
                        color = PrimaryText
                    )

                } else {

                    Text(
                        text = "${selectedDuplicateIds.size} files selected",
                        fontFamily = SongFont,
                        fontSize = 12.sp,
                        color = SecondaryText
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = "${duplicateGroups.size} duplicate groups found",
                        fontFamily = SongFont,
                        fontSize = 15.sp,
                        color = OGRed
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(
                                rememberScrollState()
                            )
                    ) {

                        duplicateGroups.forEach { group ->

                            Text(
                                text = group.fileName,
                                fontFamily = SongFont,
                                fontSize = 15.sp,
                                color = PrimaryText
                            )

                            Spacer(
                                modifier = Modifier.height(6.dp)
                            )

                            group.files.forEach { duplicateFile ->

                                val songId = duplicateFile.song.id

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedDuplicateIds =
                                                if (songId in selectedDuplicateIds) {
                                                    selectedDuplicateIds - songId
                                                } else {
                                                    selectedDuplicateIds + songId
                                                }
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Checkbox(
                                        checked = songId in selectedDuplicateIds,
                                        onCheckedChange = { checked ->

                                            selectedDuplicateIds =
                                                if (checked) {
                                                    selectedDuplicateIds + songId
                                                } else {
                                                    selectedDuplicateIds - songId
                                                }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = OGRed,
                                            uncheckedColor = SecondaryText,
                                            checkmarkColor = Color.Black
                                        )
                                    )

                                    Text(
                                        text = duplicateFile.song.fileName,
                                        fontFamily = SongFont,
                                        fontSize = 12.sp,
                                        color = SecondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(
                                        modifier = Modifier.width(8.dp)
                                    )

                                    Text(
                                        text = String.format(
                                            "%.2f MB",
                                            duplicateFile.sizeBytes / (1024.0 * 1024.0)
                                        ),
                                        fontFamily = SongFont,
                                        fontSize = 10.sp,
                                        color = SecondaryText,
                                        maxLines = 1
                                    )
                                }

                                Spacer(
                                    modifier = Modifier.height(4.dp)
                                )
                            }

                            Spacer(
                                modifier = Modifier.height(12.dp)
                            )
                        }
                    }
                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .drawBehind {

                                    val offset = 4.dp.toPx()
                                    val blur = 12.dp.toPx()
                                    val radius = 12.dp.toPx()

                                    fun shadowPaint(color: Color): AndroidPaint =
                                        AndroidPaint().apply {
                                            isAntiAlias = true
                                            this.color = color.toArgb()
                                            maskFilter = BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                        }

                                    drawIntoCanvas { canvas ->

                                        val nativeCanvas = canvas.nativeCanvas

                                        // Raised dark shadow
                                        nativeCanvas.drawRoundRect(
                                            offset,
                                            offset,
                                            size.width + offset,
                                            size.height + offset,
                                            radius,
                                            radius,
                                            shadowPaint(DarkShadow)
                                        )

                                        // Raised light highlight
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
                                    shape = RoundedCornerShape(12.dp)
                                )

                                .clickable(enabled = selectedDuplicateIds.isNotEmpty()) {
                                    onRemoveFromLibrary(selectedDuplicateIds)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Remove from Library",
                                fontFamily = HeadingFont,
                                fontSize = 11.sp,
                                color = if (selectedDuplicateIds.isEmpty()) {
                                    SecondaryText
                                } else {
                                    PrimaryText
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .drawBehind {

                                    val offset = 4.dp.toPx()
                                    val blur = 12.dp.toPx()
                                    val radius = 12.dp.toPx()

                                    fun shadowPaint(color: Color): AndroidPaint =
                                        AndroidPaint().apply {
                                            isAntiAlias = true
                                            this.color = color.toArgb()
                                            maskFilter = BlurMaskFilter(
                                                blur,
                                                BlurMaskFilter.Blur.NORMAL
                                            )
                                        }

                                    drawIntoCanvas { canvas ->

                                        val nativeCanvas = canvas.nativeCanvas

                                        // Raised dark shadow
                                        nativeCanvas.drawRoundRect(
                                            offset,
                                            offset,
                                            size.width + offset,
                                            size.height + offset,
                                            radius,
                                            radius,
                                            shadowPaint(DarkShadow)
                                        )

                                        // Raised light highlight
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

                                .background(OGBackground,
                                    RoundedCornerShape(12.dp)
                                )

                                .clickable(
                                    enabled = selectedDuplicateIds.isNotEmpty()
                                ) {
                                    onPermanentlyDelete(selectedDuplicateIds)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Permanently Delete",
                                fontFamily = HeadingFont,
                                fontSize = 11.sp,
                                color = if (selectedDuplicateIds.isEmpty()) {
                                    SecondaryText
                                } else {
                                    OGRed
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlaylistSelectionDialog(
    playlists: List<com.teja.ogplayer.data.music.Playlist>,
    onPlaylistSelected: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f),
            color = OGBackground,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 0.dp
        ) {

            Column(
                modifier = Modifier
                    .padding(20.dp)
            ) {

                Text(
                    text = "Add to playlist",
                    fontFamily = HeadingFont,
                    fontSize = 22.sp,
                    color = PrimaryText
                )

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                if (playlists.isEmpty()) {

                    Text(
                        text = "No playlists yet",
                        fontFamily = SongFont,
                        fontSize = 16.sp,
                        color = SecondaryText
                    )

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                } else {

                    playlists.forEach { playlist ->

                        PlaylistSelectionItem(
                            playlist = playlist,
                            onClick = {
                                onPlaylistSelected(
                                    playlist.id
                                )
                            }
                        )

                        Spacer(
                            modifier = Modifier.height(10.dp)
                        )
                    }
                }

                PlaylistSelectionItem(
                    playlistName = "Create new playlist",
                    onClick = onCreatePlaylist,
                    isCreateItem = true
                )
            }
        }
    }
}

@Composable
private fun PlaylistSelectionItem(
    playlist: com.teja.ogplayer.data.music.Playlist? = null,
    playlistName: String? = null,
    onClick: () -> Unit,
    isCreateItem: Boolean = false
) {

    val name =
        playlist?.name
            ?: playlistName
            ?: ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(
                onClick = onClick
            )
            .background(
                color = OGBackground,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(
                horizontal = 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector =
                if (isCreateItem) {
                    Icons.Default.Add
                } else {
                    Icons.Default.QueueMusic
                },
            contentDescription = null,
            tint = OGRed,
            modifier = Modifier.size(24.dp)
        )

        Spacer(
            modifier = Modifier.width(14.dp)
        )

        Text(
            text = name,
            fontFamily = SongFont,
            fontSize = 17.sp,
            color = PrimaryText
        )
    }
}

@Composable
internal fun CreatePlaylistDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {

    var playlistName by remember {
        mutableStateOf("")
    }

    val buttonShape = RoundedCornerShape(18.dp)
    val inputShape = RoundedCornerShape(18.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(
                    color = OGBackground,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(
                    horizontal = 24.dp,
                    vertical = 24.dp
                )
        ) {

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {

                // ─────────────────────────────
                // TITLE
                // ─────────────────────────────

                Text(
                    text = "Create playlist",
                    fontFamily = HeadingFont,
                    fontSize = 22.sp,
                    color = PrimaryText
                )

                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                // ─────────────────────────────
// RECESSED PLAYLIST NAME FIELD
// ─────────────────────────────

                // ─────────────────────────────
// RECESSED PLAYLIST NAME FIELD
// ─────────────────────────────

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(
                            color = com.teja.ogplayer.ui.theme.OGColors.inset,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .drawBehind {

                            val radius = 18.dp.toPx()

                            // Soft outer dark shadow
                            drawRoundRect(
                                color = Color(0xFF0D0F12),
                                topLeft = androidx.compose.ui.geometry.Offset(
                                    2.dp.toPx(),
                                    3.dp.toPx()
                                ),
                                size = androidx.compose.ui.geometry.Size(
                                    size.width,
                                    size.height
                                ),
                                cornerRadius =
                                    androidx.compose.ui.geometry.CornerRadius(
                                        radius,
                                        radius
                                    ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 3.dp.toPx()
                                )
                            )

                            // Simple grey border
                            drawRoundRect(
                                color = LightShadow,
                                topLeft = androidx.compose.ui.geometry.Offset(
                                    0.5.dp.toPx(),
                                    0.5.dp.toPx()
                                ),
                                size = androidx.compose.ui.geometry.Size(
                                    size.width - 1.dp.toPx(),
                                    size.height - 1.dp.toPx()
                                ),
                                cornerRadius =
                                    androidx.compose.ui.geometry.CornerRadius(
                                        radius,
                                        radius
                                    ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 2.dp.toPx()
                                )
                            )
                        }
                        .padding(
                            horizontal = 20.dp
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {

                    BasicTextField(
                        value = playlistName,
                        onValueChange = {
                            playlistName = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = SongFont,
                            fontSize = 17.sp,
                            color = PrimaryText
                        ),
                        cursorBrush = SolidColor(OGRed),
                        decorationBox = { innerTextField ->

                            if (playlistName.isEmpty()) {
                                Text(
                                    text = "Playlist name",
                                    fontFamily = SongFont,
                                    fontSize = 17.sp,
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            innerTextField()
                        }
                    )
                }

                Spacer(
                    modifier = Modifier.height(30.dp)
                )

                // ─────────────────────────────
                // BUTTONS
                // ─────────────────────────────

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(18.dp)
                ) {

                    // ─────────────────────────
                    // CANCEL BUTTON
                    // ─────────────────────────

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .drawBehind {

                                val offset = 4.dp.toPx()
                                val blur = 12.dp.toPx()
                                val radius = 18.dp.toPx()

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

                                    // Bottom-right dark shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            Color(0xFF111318)
                                        )
                                    )

                                    // Top-left light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            Color(0xFF30343D)
                                        )
                                    )
                                }
                            }
                            .background(
                                color = OGBackground,
                                shape = buttonShape
                            )
                            .clickable {
                                onDismiss()
                            },
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text = "Cancel",
                            fontFamily = HeadingFont,
                            fontSize = 13.sp,
                            color = SecondaryText
                        )
                    }

                    // ─────────────────────────
                    // CREATE BUTTON
                    // ─────────────────────────

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .drawBehind {

                                val offset = 4.dp.toPx()
                                val blur = 12.dp.toPx()
                                val radius = 18.dp.toPx()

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

                                    // Bottom-right dark shadow
                                    nativeCanvas.drawRoundRect(
                                        offset,
                                        offset,
                                        size.width + offset,
                                        size.height + offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            Color(0xFF111318)
                                        )
                                    )

                                    // Top-left light highlight
                                    nativeCanvas.drawRoundRect(
                                        -offset,
                                        -offset,
                                        size.width - offset,
                                        size.height - offset,
                                        radius,
                                        radius,
                                        shadowPaint(
                                            Color(0xFF30343D)
                                        )
                                    )
                                }
                            }
                            .background(
                                color = OGBackground,
                                shape = buttonShape
                            )
                            .clickable {
                                onCreate(
                                    playlistName
                                )
                            },
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text = "Create",
                            fontFamily = HeadingFont,
                            fontSize = 13.sp,
                            color = OGRed
                        )
                    }
                }
            }
        }
    }
}