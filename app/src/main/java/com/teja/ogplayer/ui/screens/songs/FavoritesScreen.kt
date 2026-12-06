package com.teja.ogplayer.ui.screens.songs

import android.graphics.BlurMaskFilter
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect

import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.theme.HeadingFont

import com.teja.ogplayer.ui.theme.SongFont
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.neoInset


private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGRed = Color(0xFFFF0000)

private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

private val DarkShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val LightShadow get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight


@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier,
    viewModel: AllSongsViewModel = viewModel(),
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},

) {



    val favoriteSongIds by
    viewModel.favoriteSongIds.collectAsState()
    val songs by viewModel.songs.collectAsState()


    LaunchedEffect(songs) {
        musicPlayerManager.setLibraryPlaylist(songs)
    }

    val context =
        androidx.compose.ui.platform.LocalContext.current


    var searchQuery by remember {
        mutableStateOf("")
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
                "favorites_view_mode",
                "LIST"
            ) ?: "LIST"
        )
    }

    var showMoreMenu by remember {
        mutableStateOf(false)
    }

    // Same filter system as All Songs
    var selectedFilter by remember {
        mutableStateOf("Favorites")
    }

    var isAscending by remember {
        mutableStateOf(true)
    }


    // ═════════════════════════════════════
    // FAVORITES
    // ═════════════════════════════════════

    val favoriteSongs =
        remember(
            songs,
            favoriteSongIds,
            searchQuery,
            selectedFilter,
            isAscending
        ) {

            var result =
                songs.filter {
                    it.id in favoriteSongIds
                }


            // SEARCH
            if (searchQuery.isNotBlank()) {

                val query =
                    searchQuery.trim()

                result =
                    result.filter { song ->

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


            // FILTER / SORT
            result =
                when (selectedFilter) {

                    "Title" -> {

                        result.sortedBy {
                            it.title.lowercase()
                        }
                    }

                    "Artist" -> {

                        result.sortedWith(
                            compareBy<Song> {
                                it.artist.lowercase()
                            }.thenBy {
                                it.title.lowercase()
                            }
                        )
                    }

                    "Album" -> {

                        result.sortedWith(
                            compareBy<Song> {
                                it.album.lowercase()
                            }.thenBy {
                                it.title.lowercase()
                            }
                        )
                    }

                    "A-Z" -> {

                        if (isAscending) {

                            result.sortedBy {
                                it.title.lowercase()
                            }

                        } else {

                            result.sortedByDescending {
                                it.title.lowercase()
                            }
                        }
                    }

                    "Hi-Res" -> {

                        result.filter { song ->

                            val mime =
                                song.mimeType
                                    ?.lowercase()
                                    ?: ""

                            val isLossless =
                                mime == "audio/flac" ||
                                        mime == "audio/x-flac" ||
                                        mime == "audio/wav" ||
                                        mime == "audio/x-wav" ||
                                        mime == "audio/wave" ||
                                        song.fileName
                                            .lowercase()
                                            .endsWith(".flac") ||
                                        song.fileName
                                            .lowercase()
                                            .endsWith(".wav")

                            isLossless &&
                                    (song.sampleRate
                                        ?: 0) >= 96000
                        }
                    }

                    "FLAC" -> {

                        result.filter { song ->

                            val mime =
                                song.mimeType
                                    ?.lowercase()
                                    ?: ""

                            mime == "audio/flac" ||
                                    mime == "audio/x-flac" ||
                                    song.fileName
                                        .lowercase()
                                        .endsWith(".flac")
                        }
                    }

                    "WAV" -> {

                        result.filter { song ->

                            val mime =
                                song.mimeType
                                    ?.lowercase()
                                    ?: ""

                            mime == "audio/wav" ||
                                    mime == "audio/x-wav" ||
                                    mime == "audio/wave" ||
                                    song.fileName
                                        .lowercase()
                                        .endsWith(".wav")
                        }
                    }

                    else -> result
                }

            result
        }


    // ═════════════════════════════════════
    // ROOT
    // ═════════════════════════════════════

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OGBackground)
        ) {

            // ═════════════════════════════
            // FIXED TOP SECTION
            // ═════════════════════════════

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)
                    .padding(
                        top = 10.dp,
                        bottom = 10.dp
                    )
            ) {

                // ═════════════════════════
                // HEADER
                // ═════════════════════════

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(
                            horizontal = 18.dp
                        ),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    // ─────────────────────
                    // FAVOURITES + COUNT
                    // ─────────────────────

                    Column(
                        modifier =
                            Modifier.width(138.dp)
                    ) {

                        Text(
                            text = "FAVORITES",

                            fontFamily =
                                HeadingFont,

                            fontSize = 17.sp,

                            color =
                                OGRed,

                            maxLines = 1,

                            softWrap = false
                        )

                        Spacer(
                            modifier =
                                Modifier.height(2.dp)
                        )

                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Text(
                                text =
                                    favoriteSongs.size
                                        .toString(),

                                fontFamily =
                                    SongFont,

                                fontSize = 12.sp,

                                color =
                                    OGRed
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(4.dp)
                            )

                            Text(
                                text = "songs",

                                fontFamily =
                                    SongFont,

                                fontSize = 12.sp,

                                color =
                                    SecondaryText
                            )
                        }
                    }


                    Spacer(
                        modifier =
                            Modifier.width(4.dp)
                    )


                    // ─────────────────────
                    // SEARCH
                    // ─────────────────────

                    FavoritesSearchField(
                        query = searchQuery,

                        onQueryChange = {
                            searchQuery = it
                        },

                        modifier =
                            Modifier.weight(1f)
                    )


                    Spacer(
                        modifier =
                            Modifier.width(7.dp)
                    )


                    // ─────────────────────
                    // VIEW MODE
                    // ─────────────────────

                    FavoritesIconButton(
                        icon =
                            when (viewMode) {

                                "LIST" ->
                                    Icons.Default.ViewList

                                else ->
                                    Icons.Default.GridView
                            },

                        contentDescription =
                            "Change view mode",

                        onClick = {

                            viewMode =
                                when (viewMode) {
                                    "LIST" -> "COMPACT"
                                    "COMPACT" -> "SMALL"
                                    "SMALL" -> "MEDIUM"
                                    else -> "LIST"
                                }

                            viewPreferences
                                .edit()
                                .putString(
                                    "favorites_view_mode",
                                    viewMode
                                )
                                .apply()
                        }
                    )


                    Spacer(
                        modifier =
                            Modifier.width(7.dp)
                    )


                    // ─────────────────────
                    // MORE
                    // ─────────────────────

                    Box {

                        FavoritesIconButton(
                            icon =
                                Icons.Default.MoreVert,

                            contentDescription =
                                "More",

                            onClick = {
                                showMoreMenu =
                                    !showMoreMenu
                            }
                        )


                        DropdownMenu(
                            expanded =
                                showMoreMenu,

                            onDismissRequest = {
                                showMoreMenu = false
                            },

                            modifier =
                                Modifier.background(
                                    Color.Transparent
                                ),

                            offset =
                                DpOffset(
                                    x = (-220).dp,
                                    y = 6.dp
                                ),

                            containerColor =
                                Color.Transparent,

                            tonalElevation = 0.dp,

                            shadowElevation = 0.dp
                        ) {

                            FavoritesMoreOptionsMenu(

                                onPlayAll = {

                                    showMoreMenu = false

                                    if (
                                        favoriteSongs.isNotEmpty()
                                    ) {

                                        musicPlayerManager
                                            .setPlaylist(
                                                favoriteSongs,
                                                MusicPlayerManager.PlaylistType.PLAYLIST,
                                                isFavorites = true
                                            )

                                        musicPlayerManager.setPlaybackMode(
                                            MusicPlayerManager.PlaybackMode.NORMAL
                                        )

                                        musicPlayerManager
                                            .playSong(
                                                favoriteSongs.first()
                                            )
                                    }
                                },

                                onRandomOrder = {

                                    showMoreMenu = false

                                    if (
                                        favoriteSongs.isNotEmpty()
                                    ) {

                                        val shuffled =
                                            favoriteSongs
                                                .shuffled()

                                        musicPlayerManager
                                            .setPlaylist(
                                                shuffled,
                                                MusicPlayerManager.PlaylistType.PLAYLIST,
                                                isFavorites = true
                                            )

                                        musicPlayerManager.setPlaybackMode(
                                            MusicPlayerManager.PlaybackMode.NORMAL
                                        )

                                        musicPlayerManager
                                            .playSong(
                                                shuffled.first()
                                            )
                                    }
                                },

                                onPlayNext = {

                                    showMoreMenu = false

                                    musicPlayerManager
                                        .playQueuedNextNow()
                                }
                            )
                        }
                    }
                }


                Spacer(
                    modifier =
                        Modifier.height(14.dp)
                )


                // ═════════════════════════
                // QUICK NAVIGATION
                // ═════════════════════════

                OGQuickNavigation(
                    selected =
                        OGNavigationItem.Favorites,

                    onItemSelected = { item ->

                        when (item) {

                            OGNavigationItem.Home ->
                                onHomeClick()

                            OGNavigationItem.AllSongs ->
                                onAllSongsClick()

                            OGNavigationItem.Folders ->
                                onFoldersClick()

                            OGNavigationItem.Playlists ->
                                onPlaylistsClick()

                            OGNavigationItem.Favorites -> {}

                            OGNavigationItem.TitleAlbum -> onAlbumsClick()

                            OGNavigationItem.Artists -> onArtistsClick()

                            OGNavigationItem.Search -> onSearchClick()

                            else -> {}
                        }
                    }
                )


                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )


                // ═════════════════════════
                // FILTER TAGS
                // ═════════════════════════

                FavoritesFilterTags(
                    selectedFilter =
                        selectedFilter,

                    isAscending =
                        isAscending,

                    onFilterSelected = {
                        selectedFilter = it
                    },

                    onToggleAscending = {
                        isAscending =
                            !isAscending
                    }
                )
            }


            // ═════════════════════════════
            // SONG CONTENT
            // ═════════════════════════════

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {

                if (favoriteSongs.isEmpty()) {

                    Box(
                        modifier =
                            Modifier.fillMaxSize(),

                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text =
                                if (
                                    searchQuery.isBlank()
                                ) {
                                    "No favorite songs yet"
                                } else {
                                    "No favorite songs found"
                                },

                            fontFamily =
                                SongFont,

                            fontSize = 18.sp,

                            color =
                                SecondaryText
                        )
                    }

                } else {

                    when (viewMode) {

                        // ═══════════════
                        // LIST
                        // ═══════════════

                        "LIST" -> {

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),

                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 300.dp
                                )
                            ) {

                                items(
                                    items =
                                        favoriteSongs,

                                ) { song ->

                                    SongListItem(

                                        song = song,

                                        musicPlayerManager =
                                            musicPlayerManager,

                                        isFavorite =
                                            song.id in
                                                    favoriteSongIds,

                                        onPlayClick = {

                                            musicPlayerManager
                                                .setPlaylist(
                                                    favoriteSongs,
                                                    MusicPlayerManager.PlaylistType.PLAYLIST,
                                                    isFavorites = true
                                                )

                                            musicPlayerManager.setPlaybackMode(
                                                MusicPlayerManager.PlaybackMode.NORMAL
                                            )

                                            musicPlayerManager
                                                .playSong(song)
                                        },

                                        onSongClick = {

                                            musicPlayerManager
                                                .setPlaylist(
                                                    favoriteSongs,
                                                    MusicPlayerManager.PlaylistType.PLAYLIST,
                                                    isFavorites = true
                                                )

                                            musicPlayerManager.setPlaybackMode(
                                                MusicPlayerManager.PlaybackMode.NORMAL
                                            )

                                            musicPlayerManager
                                                .playSong(song)
                                        },

                                        onFavoriteClick = {

                                            val added =
                                                viewModel
                                                    .toggleFavorite(
                                                        song.id
                                                    )

                                            Toast.makeText(
                                                context,

                                                if (added) {
                                                    "Song added to Favorites"
                                                } else {
                                                    "Song removed from Favorites"
                                                },

                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },

                                        onPlayNextClick = {

                                            musicPlayerManager
                                                .addToPlayNext(song)
                                        },

                                        onAddToQueueClick = {

                                            musicPlayerManager
                                                .addToQueue(song)

                                            Toast.makeText(
                                                context,
                                                "Added to Queue",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            }
                        }


                        // ═══════════════
                        // COMPACT
                        // ═══════════════

                        "COMPACT" -> {

                            SongGrid(
                                songs =
                                    favoriteSongs,

                                columns = 6,

                                musicPlayerManager =
                                    musicPlayerManager,

                                onSongClick = { song ->

                                    musicPlayerManager
                                        .setPlaylist(
                                            favoriteSongs,
                                            MusicPlayerManager.PlaylistType.PLAYLIST,
                                            isFavorites = true
                                        )

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.NORMAL
                                    )

                                    musicPlayerManager
                                        .playSong(song)
                                }
                            )
                        }


                        // ═══════════════
                        // SMALL
                        // ═══════════════

                        "SMALL" -> {

                            SongGrid(
                                songs =
                                    favoriteSongs,

                                columns = 5,

                                musicPlayerManager =
                                    musicPlayerManager,

                                onSongClick = { song ->

                                    musicPlayerManager
                                        .setPlaylist(
                                            favoriteSongs,
                                            MusicPlayerManager.PlaylistType.PLAYLIST,
                                            isFavorites = true
                                        )

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.NORMAL
                                    )

                                    musicPlayerManager
                                        .playSong(song)
                                }
                            )
                        }


                        // ═══════════════
                        // MEDIUM
                        // ═══════════════

                        "MEDIUM" -> {

                            SongGrid(
                                songs =
                                    favoriteSongs,

                                columns = 4,

                                musicPlayerManager =
                                    musicPlayerManager,

                                onSongClick = { song ->

                                    musicPlayerManager
                                        .setPlaylist(
                                            favoriteSongs,
                                            MusicPlayerManager.PlaylistType.PLAYLIST,
                                            isFavorites = true
                                        )

                                    musicPlayerManager.setPlaybackMode(
                                        MusicPlayerManager.PlaybackMode.NORMAL
                                    )

                                    musicPlayerManager
                                        .playSong(song)
                                }
                            )
                        }
                    }
                }
            }
        }


        // ═════════════════════════════════
        // FIXED BOTTOM PLAYER
        // ═════════════════════════════════

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f),

            selectedItem =
                OGBottomNavItem.Home,

            musicPlayerManager =
                musicPlayerManager,

            onHomeClick =
                onHomeClick
        )
    }
}


// ═══════════════════════════════════════════
// SEARCH FIELD
// ═══════════════════════════════════════════

@Composable
private fun FavoritesSearchField(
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
                        text = "Search Song",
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


// ═══════════════════════════════════════════
// ICON BUTTON
// ═══════════════════════════════════════════

@Composable
private fun FavoritesIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {

    Icon(
        imageVector = icon,

        contentDescription =
            contentDescription,

        modifier = Modifier
            .size(27.dp)
            .clickable {
                onClick()
            },

        tint = OGRed
    )
}


// ═══════════════════════════════════════════
// MORE OPTIONS MENU
// ═══════════════════════════════════════════

@Composable
private fun FavoritesMoreOptionsMenu(
    onPlayAll: () -> Unit,
    onRandomOrder: () -> Unit,
    onPlayNext: () -> Unit
) {

    Column(
        modifier =
            Modifier.width(245.dp),

        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {

        FavoritesMoreMenuItem(
            icon =
                Icons.Default.PlayArrow,

            text = "Play all",

            onClick =
                onPlayAll
        )

        FavoritesMoreMenuItem(
            icon =
                Icons.Default.Shuffle,

            text = "Random order",

            onClick =
                onRandomOrder
        )

        FavoritesMoreMenuItem(
            icon =
                Icons.Default.PlaylistPlay,

            text = "Play next",

            onClick =
                onPlayNext
        )
    }
}


// ═══════════════════════════════════════════
// MENU TILE
// ═══════════════════════════════════════════

@Composable
private fun FavoritesMoreMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {

    val shape =
        RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(
                OGBackground,
                shape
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
                horizontal = 18.dp
            ),

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Icon(
            imageVector = icon,

            contentDescription = null,

            modifier =
                Modifier.size(24.dp),

            tint = OGRed
        )

        Spacer(
            modifier =
                Modifier.width(18.dp)
        )

        Text(
            text = text,

            fontFamily =
                SongFont,

            fontSize = 15.sp,

            color =
                PrimaryText,

            maxLines = 1
        )
    }
}


@Composable
private fun FavoritesFilterTags(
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

            FavFilterTag(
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
private fun FavFilterTag(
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
                ): Paint {
                    return Paint().apply {
                        this.color = color

                        asFrameworkPaint().apply {
                            isAntiAlias = true
                            maskFilter = BlurMaskFilter(
                                blur,
                                BlurMaskFilter.Blur.NORMAL
                            )
                        }
                    }
                }

                drawIntoCanvas { canvas ->

                    // Dark shadow
                    canvas.drawRoundRect(
                        left = offset,
                        top = offset,
                        right = size.width + offset,
                        bottom = size.height + offset,
                        radiusX = radius,
                        radiusY = radius,
                        paint = shadowPaint(
                            DarkShadow
                        )
                    )

                    // Light shadow
                    canvas.drawRoundRect(
                        left = -offset,
                        top = -offset,
                        right = size.width - offset,
                        bottom = size.height - offset,
                        radiusX = radius,
                        radiusY = radius,
                        paint = shadowPaint(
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