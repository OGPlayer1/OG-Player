package com.teja.ogplayer.ui.screens.albums

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.MusicRepository
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.FilterTag
import com.teja.ogplayer.ui.screens.songs.MoreMenuItem
import com.teja.ogplayer.ui.screens.songs.NeomorphicIconButton
import com.teja.ogplayer.ui.screens.songs.SearchField
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.items
import com.teja.ogplayer.ui.theme.HeadingFont

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

private data class AlbumRow(
    val albumId: Long,
    val name: String,
    val artist: String,
    val year: Int,
    val songs: List<Song>
)

// Cached for the lifetime of the process; not recomputed when the album screen is opened or closed.
private object AlbumsCache {
    var source: List<Song>? = null
    var albums: List<AlbumRow>? = null
    var years: Map<Long, Int>? = null
}

// Preserves the same filter and search state when returning from album details.
object AlbumsScreenState {
    var filter by mutableStateOf("Title")
    var ascending by mutableStateOf(true)
    var query by mutableStateOf("")
}

private fun titleBucket(name: String): Int = when {
    name.firstOrNull()?.isDigit() == true -> 0
    name.firstOrNull()?.isLetter() == true -> 1
    else -> 2
}

@Composable
fun AlbumsScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    onAlbumClick: (Long) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val songs by viewModel.songs.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()

    val albumsState by produceState<List<AlbumRow>?>(
        initialValue = AlbumsCache.albums?.takeIf { AlbumsCache.source === songs },
        songs
    ) {
        if (songs.isEmpty()) {
            value = null
            return@produceState
        }

        val hit = AlbumsCache.albums?.takeIf { AlbumsCache.source === songs }
        if (hit != null) {
            value = hit
            return@produceState
        }

        val result = withContext(Dispatchers.Default) {
            val years = AlbumsCache.years
                ?: runCatching { MusicRepository(appContext).getAlbumYears() }
                    .getOrDefault(emptyMap())
                    .also { AlbumsCache.years = it }

            songs
                .filter { it.album.isNotBlank() }
                .groupBy { it.albumId }
                .mapNotNull { (albumId, albumSongs) ->
                    val first = albumSongs.firstOrNull() ?: return@mapNotNull null
                    AlbumRow(
                        albumId = albumId,
                        name = first.album.trim(),
                        artist = first.artist.takeIf { it.isNotBlank() } ?: "Unknown Artist",
                        year = years[albumId] ?: 0,
                        songs = albumSongs
                    )
                }
        }

        AlbumsCache.source = songs
        AlbumsCache.albums = result
        value = result
    }

    val filter = AlbumsScreenState.filter
    val ascending = AlbumsScreenState.ascending
    val query = AlbumsScreenState.query

    val visible = remember(albumsState, query, filter, ascending, favoriteSongIds) {
        val base = albumsState.orEmpty()

        val searched = if (query.isBlank()) {
            base
        } else {
            base.filter {
                it.name.contains(query, true) || it.artist.contains(query, true)
            }
        }

        when (filter) {
            "Artist" -> searched.sortedWith(
                compareBy({ it.artist.lowercase() }, { it.name.lowercase() })
            )

            "Year" -> searched.sortedWith(
                compareByDescending<AlbumRow> { it.year }.thenBy { it.name.lowercase() }
            )

            "A-Z" -> if (ascending) {
                searched.sortedBy { it.name.lowercase() }
            } else {
                searched.sortedByDescending { it.name.lowercase() }
            }

            "Favorites" -> searched
                .filter { row -> row.songs.all { it.id in favoriteSongIds } }
                .sortedBy { it.name.lowercase() }

            else -> searched.sortedWith(
                compareBy<AlbumRow> { titleBucket(it.name) }.thenBy { it.name.lowercase() }
            )
        }
    }

    val viewPreferences = remember {
        context.getSharedPreferences(
            "og_player_view_preferences",
            android.content.Context.MODE_PRIVATE
        )
    }

    var viewMode by remember {
        mutableStateOf(viewPreferences.getString("albums_view_mode", "LIST") ?: "LIST")
    }

    fun cycleViewMode() {
        viewMode = when (viewMode) {
            "LIST" -> "SMALL"
            "SMALL" -> "MEDIUM"
            "MEDIUM" -> "LARGE"
            else -> "LIST"
        }
        viewPreferences.edit().putString("albums_view_mode", viewMode).apply()
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSortOptions by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(modifier = Modifier.fillMaxSize()) {

            // ───────── FIXED TOP ─────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)
                    .padding(top = 10.dp, bottom = 10.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column {
                        Text(
                            text = "ALBUMS",
                            fontFamily = HeadingFont,
                            fontSize = 17.sp,
                            color = OGRed
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = visible.size.toString(),
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = OGRed
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "albums",
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    SearchField(
                        placeholder = "Search Albums",
                        query = query,
                        onQueryChange = { AlbumsScreenState.query = it },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(8.dp))

                    NeomorphicIconButton(
                        icon = if (viewMode == "LIST") Icons.Default.ViewList
                        else Icons.Default.GridView,
                        contentDescription = "Change view mode",
                        onClick = { cycleViewMode() }
                    )

                    Spacer(Modifier.width(7.dp))

                    Box {
                        NeomorphicIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = "More",
                            onClick = {
                                showSortOptions = false
                                showMoreMenu = !showMoreMenu
                            }
                        )

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.background(Color.Transparent),
                            offset = DpOffset(x = (-225).dp, y = 6.dp),
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            properties = PopupProperties(focusable = true)
                        ) {
                            Column(
                                modifier = Modifier.width(245.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MoreMenuItem(
                                    icon = Icons.Default.Sort,
                                    text = "Sort by",
                                    onClick = { showSortOptions = !showSortOptions }
                                )

                                if (showSortOptions) {
                                    listOf("Title", "Artist", "Year", "A-Z").forEach { option ->
                                        MoreMenuItem(
                                            icon = if (filter == option) Icons.Default.Check
                                            else Icons.Default.Sort,
                                            text = option,
                                            onClick = {
                                                AlbumsScreenState.filter = option
                                                AlbumsScreenState.ascending = true
                                                showMoreMenu = false
                                                showSortOptions = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OGQuickNavigation(
                    selected = OGNavigationItem.TitleAlbum,
                    onItemSelected = { item ->
                        when (item) {
                            OGNavigationItem.Home -> onHomeClick()
                            OGNavigationItem.AllSongs -> onAllSongsClick()
                            OGNavigationItem.Playlists -> onPlaylistsClick()
                            OGNavigationItem.Favorites -> onFavoritesClick()
                            OGNavigationItem.Artists -> onArtistsClick()
                            OGNavigationItem.Search -> onSearchClick()
                            OGNavigationItem.Folders -> onFoldersClick()
                            else -> {}
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(Modifier.width(18.dp))

                    listOf("Title", "Artist", "Year", "A-Z", "Favorites").forEach { tag ->
                        FilterTag(
                            text = if (tag == "A-Z" && !ascending) "Z-A" else tag,
                            selected = tag == filter,
                            onClick = {
                                if (tag == "A-Z") {
                                    if (filter == "A-Z") {
                                        AlbumsScreenState.ascending = !ascending
                                    } else {
                                        AlbumsScreenState.ascending = true
                                    }
                                }
                                AlbumsScreenState.filter = tag
                            }
                        )
                    }

                    Spacer(Modifier.width(18.dp))
                }
            }

            // ───────── CONTENT ─────────
            when {
                albumsState == null -> Box(Modifier.fillMaxSize())

                visible.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isBlank()) "No albums found" else "No matching albums",
                        fontFamily = SongFont,
                        fontSize = 18.sp,
                        color = SecondaryText
                    )
                }

                viewMode == "LIST" -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp, end = 12.dp, top = 8.dp, bottom = 300.dp
                    )
                ) {
                    items(
                        items = visible,
                        key = { it.albumId },
                        contentType = { "album_row" }
                    ) { album ->
                        AlbumListItem(album) { onAlbumClick(album.albumId) }
                    }
                }

                else -> {
                    val columns = when (viewMode) {
                        "SMALL" -> 4
                        "MEDIUM" -> 3
                        else -> 2
                    }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 10.dp, bottom = 300.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(
                            when (columns) { 4 -> 10.dp; 3 -> 12.dp; else -> 16.dp }
                        ),
                        verticalArrangement = Arrangement.spacedBy(
                            when (columns) { 4 -> 16.dp; 3 -> 18.dp; else -> 22.dp }
                        )
                    ) {
                        items(
                            items = visible,
                            key = { it.albumId },
                            contentType = { "album_grid" }
                        ) { album ->
                            AlbumGridCard(album, columns) { onAlbumClick(album.albumId) }
                        }
                    }
                }
            }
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
private fun AlbumThumb(
    song: Song?,
    corner: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val metadata = rememberSongMetadata(song)

    val image = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(com.teja.ogplayer.ui.theme.OGColors.deep),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun AlbumListItem(album: AlbumRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .clickable(onClick = onClick)
            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 12.dp, 16.dp)
            .background(OGBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumThumb(
            song = album.songs.firstOrNull(),
            corner = 13.dp,
            modifier = Modifier.size(52.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                fontFamily = SongFont,
                fontSize = 15.sp,
                color = PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = album.artist,
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = "${album.songs.size} tracks",
                fontFamily = SongFont,
                fontSize = 11.sp,
                color = OGRed,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlbumGridCard(album: AlbumRow, columns: Int, onClick: () -> Unit) {
    val corner = when (columns) { 4 -> 10.dp; 3 -> 14.dp; else -> 18.dp }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 10.dp, corner)
                .background(OGBackground, RoundedCornerShape(corner))
                .padding(if (columns == 4) 4.dp else 6.dp)
        ) {
            AlbumThumb(
                song = album.songs.firstOrNull(),
                corner = corner - 3.dp,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = album.name,
            fontFamily = SongFont,
            fontSize = when (columns) { 4 -> 10.sp; 3 -> 12.sp; else -> 14.sp },
            color = PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = album.artist,
            fontFamily = HeadingFont,
            fontSize = when (columns) { 4 -> 8.sp; 3 -> 10.sp; else -> 11.sp },
            color = SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}