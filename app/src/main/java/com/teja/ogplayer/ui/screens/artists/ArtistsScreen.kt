package com.teja.ogplayer.ui.screens.artists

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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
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
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.OGColors
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

private data class ArtistRow(
    val name: String,
    val songs: List<Song>,
    val hasFlac: Boolean,
    val hasWav: Boolean
)

private object ArtistsCache {
    var source: List<Song>? = null
    var artists: List<ArtistRow>? = null
}

// Preserves the same filter and search state when returning from artist details.
object ArtistsScreenState {
    var filter by mutableStateOf("Title")
    var ascending by mutableStateOf(true)
    var query by mutableStateOf("")
}

private fun isFlac(s: Song) =
    s.mimeType?.contains("flac", true) == true || s.fileName.endsWith(".flac", true)

private fun isWav(s: Song) =
    s.mimeType?.lowercase() in setOf("audio/wav", "audio/x-wav", "audio/wave") ||
            s.fileName.endsWith(".wav", true)

private fun titleBucket(name: String): Int = when {
    name.firstOrNull()?.isDigit() == true -> 0
    name.firstOrNull()?.isLetter() == true -> 1
    else -> 2
}

@Composable
fun ArtistsScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    onArtistClick: (String) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
) {
    val context = LocalContext.current

    val songs by viewModel.songs.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()

    val artistsState by produceState<List<ArtistRow>?>(
        initialValue = ArtistsCache.artists?.takeIf { ArtistsCache.source === songs },
        songs
    ) {
        if (songs.isEmpty()) {
            value = null
            return@produceState
        }

        val hit = ArtistsCache.artists?.takeIf { ArtistsCache.source === songs }
        if (hit != null) {
            value = hit
            return@produceState
        }

        val result = withContext(Dispatchers.Default) {
            songs
                .filter {
                    it.artist.isNotBlank() &&
                            !it.artist.equals("<unknown>", true) &&
                            !it.artist.equals("Unknown artist", true)
                }
                .groupBy { it.artist.trim() }
                .map { (name, list) ->
                    ArtistRow(
                        name = name,
                        songs = list,
                        hasFlac = list.any { isFlac(it) },
                        hasWav = list.any { isWav(it) }
                    )
                }
        }

        ArtistsCache.source = songs
        ArtistsCache.artists = result
        value = result
    }

    val filter = ArtistsScreenState.filter
    val ascending = ArtistsScreenState.ascending
    val query = ArtistsScreenState.query

    val visible = remember(artistsState, query, filter, ascending, favoriteSongIds) {
        val base = artistsState.orEmpty()

        val searched = if (query.isBlank()) base
        else base.filter { it.name.contains(query, true) }

        when (filter) {
            "A-Z" -> if (ascending) searched.sortedBy { it.name.lowercase() }
            else searched.sortedByDescending { it.name.lowercase() }

            "Favorites" -> searched
                .filter { row -> row.songs.all { it.id in favoriteSongIds } }
                .sortedBy { it.name.lowercase() }

            "FLAC" -> searched.filter { it.hasFlac }.sortedBy { it.name.lowercase() }
            "WAV" -> searched.filter { it.hasWav }.sortedBy { it.name.lowercase() }

            else -> searched.sortedWith(
                compareBy<ArtistRow> { titleBucket(it.name) }.thenBy { it.name.lowercase() }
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
        mutableStateOf(viewPreferences.getString("artists_view_mode", "LIST") ?: "LIST")
    }

    fun cycleViewMode() {
        viewMode = when (viewMode) {
            "LIST" -> "SMALL"
            "SMALL" -> "MEDIUM"
            "MEDIUM" -> "LARGE"
            else -> "LIST"
        }
        viewPreferences.edit().putString("artists_view_mode", viewMode).apply()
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
                            text = "ARTISTS",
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
                                text = "artists",
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = SecondaryText
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    SearchField(
                        query = query,
                        onQueryChange = { ArtistsScreenState.query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = "Search Artist"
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
                                    listOf("Title", "A-Z").forEach { option ->
                                        MoreMenuItem(
                                            icon = if (filter == option) Icons.Default.Check
                                            else Icons.Default.Sort,
                                            text = option,
                                            onClick = {
                                                ArtistsScreenState.filter = option
                                                ArtistsScreenState.ascending = true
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
                    selected = OGNavigationItem.Artists,
                    onItemSelected = { item ->
                        when (item) {
                            OGNavigationItem.Home -> onHomeClick()
                            OGNavigationItem.AllSongs -> onAllSongsClick()
                            OGNavigationItem.TitleAlbum -> onAlbumsClick()
                            OGNavigationItem.Playlists -> onPlaylistsClick()
                            OGNavigationItem.Favorites -> onFavoritesClick()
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

                    listOf("Title", "A-Z", "Favorites", "FLAC", "WAV").forEach { tag ->
                        FilterTag(
                            text = if (tag == "A-Z" && !ascending) "Z-A" else tag,
                            selected = tag == filter,
                            onClick = {
                                if (tag == "A-Z") {
                                    ArtistsScreenState.ascending =
                                        if (filter == "A-Z") !ascending else true
                                }
                                ArtistsScreenState.filter = tag
                            }
                        )
                    }

                    Spacer(Modifier.width(18.dp))
                }
            }

            // ───────── CONTENT ─────────
            when {
                artistsState == null -> Box(Modifier.fillMaxSize())

                visible.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isBlank()) "No artists found" else "No matching artists",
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
                        key = { it.name },
                        contentType = { "artist_row" }
                    ) { artist ->
                        ArtistListItem(artist) { onArtistClick(artist.name) }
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
                            key = { it.name },
                            contentType = { "artist_grid" }
                        ) { artist ->
                            ArtistGridCard(artist, columns) { onArtistClick(artist.name) }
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
private fun ArtistThumb(song: Song?, modifier: Modifier = Modifier) {
    val metadata = rememberSongMetadata(song)

    val image = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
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
                imageVector = Icons.Default.People,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ArtistListItem(artist: ArtistRow, onClick: () -> Unit) {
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
        ArtistThumb(
            song = artist.songs.firstOrNull(),
            modifier = Modifier.size(52.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                fontFamily = SongFont,
                fontSize = 15.sp,
                color = OGColors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = "${artist.songs.size} tracks",
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = OGRed,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ArtistGridCard(artist: ArtistRow, columns: Int, onClick: () -> Unit) {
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
                .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 10.dp, 20.dp, circular = true)
                .background(OGBackground, CircleShape)
                .padding(if (columns == 4) 4.dp else 6.dp)
        ) {
            ArtistThumb(
                song = artist.songs.firstOrNull(),
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = artist.name,
            fontFamily = SongFont,
            fontSize = when (columns) { 4 -> 10.sp; 3 -> 12.sp; else -> 14.sp },
            color = OGColors.primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "${artist.songs.size} tracks",
            fontFamily = HeadingFont,
            fontSize = when (columns) { 4 -> 8.sp; 3 -> 10.sp; else -> 11.sp },
            color = OGRed,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}