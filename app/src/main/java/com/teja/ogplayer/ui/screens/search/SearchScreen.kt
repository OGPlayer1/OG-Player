package com.teja.ogplayer.ui.screens.search

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.PlayerNav
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

import com.teja.ogplayer.ui.components.neoInset

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

private val quickSettings = listOf(
    "Equalizer", "Settings", "Theme", "Light theme", "Dark theme", "Fonts", "Lyrics",
    "Bit-perfect", "Reverb", "Limiter", "Bass", "Treble", "Stereo", "Updates",
    "Storage", "Cache", "Battery", "Notifications", "Headset", "About"
)

private fun settingTarget(name: String): String = when (name) {
    "Equalizer", "Reverb", "Limiter", "Bass", "Treble", "Stereo" -> "EQ"
    else -> "SETTINGS"
}

// ───────── Recents storage ─────────

data class RecentSearch(val type: String, val key: String, val label: String)

private object RecentSearchStore {
    private const val PREF = "og_player_search"
    private const val KEY = "recents"
    private const val MAX = 12

    fun clear(context: Context): List<RecentSearch> {
        write(context, emptyList()); return emptyList()
    }

    fun read(context: Context): List<RecentSearch> = runCatching {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        List(array.length()) {
            val o = array.getJSONObject(it)
            RecentSearch(o.getString("type"), o.getString("key"), o.getString("label"))
        }
    }.getOrDefault(emptyList())

    fun write(context: Context, list: List<RecentSearch>) {
        val array = JSONArray()
        list.take(MAX).forEach {
            array.put(
                JSONObject()
                    .put("type", it.type)
                    .put("key", it.key)
                    .put("label", it.label)
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, item: RecentSearch): List<RecentSearch> {
        val updated = (listOf(item) + read(context).filterNot {
            it.type == item.type && it.key == item.key
        }).take(MAX)
        write(context, updated)
        return updated
    }

    fun remove(context: Context, item: RecentSearch): List<RecentSearch> {
        val updated = read(context).filterNot {
            it.type == item.type && it.key == item.key
        }
        write(context, updated)
        return updated
    }
}

// Preserve the search query when navigating back.
object SearchScreenState {
    var query by mutableStateOf("")
}

private data class AlbumHit(val albumId: Long, val name: String, val artist: String, val art: Song)
private data class ArtistHit(val name: String, val art: Song)

private data class SearchResults(
    val songs: List<Song> = emptyList(),
    val albums: List<AlbumHit> = emptyList(),
    val artists: List<ArtistHit> = emptyList(),
    val settings: List<String> = emptyList()
) {
    val isEmpty get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && settings.isEmpty()
}

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    onBack: () -> Unit = {},
    onAlbumClick: (Long) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onHomeClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val songs by viewModel.songs.collectAsState()
    val query = SearchScreenState.query

    var recents by remember { mutableStateOf(RecentSearchStore.read(context)) }

    LaunchedEffect(Unit) {
        delay(120L)
        focusRequester.requestFocus()
        keyboard?.show()
    }

    val results by produceState(SearchResults(), songs, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            value = SearchResults()
            return@produceState
        }
        delay(150L) // debounce
        value = withContext(Dispatchers.Default) {
            val matchedSongs = songs.filter {
                it.title.contains(q, true) ||
                        it.artist.contains(q, true) ||
                        it.album.contains(q, true)
            }

            val albums = songs
                .filter { it.album.isNotBlank() && it.album.contains(q, true) }
                .distinctBy { it.albumId }
                .take(6)
                .map {
                    AlbumHit(
                        it.albumId, it.album.trim(),
                        it.artist.ifBlank { "Unknown Artist" }, it
                    )
                }

            val artists = songs
                .filter { it.artist.isNotBlank() && it.artist.contains(q, true) }
                .distinctBy { it.artist.trim() }
                .take(6)
                .map { ArtistHit(it.artist.trim(), it) }

            SearchResults(
                songs = matchedSongs.take(8),
                albums = albums,
                artists = artists,
                settings = quickSettings.filter { it.contains(q, true) }
            )
        }
    }

    fun remember(item: RecentSearch) {
        recents = RecentSearchStore.add(context, item)
    }

    fun openSong(song: Song) {
        keyboard?.hide()
        remember(RecentSearch("song", song.id.toString(), song.title))
        musicPlayerManager.playJumpBackInSong(song)
    }

    fun openAlbum(id: Long, name: String) {
        keyboard?.hide()
        remember(RecentSearch("album", id.toString(), name))
        onAlbumClick(id)
    }

    fun openArtist(name: String) {
        keyboard?.hide()
        remember(RecentSearch("artist", name, name))
        onArtistClick(name)
    }

    fun openSetting(name: String) {
        keyboard?.hide()
        remember(RecentSearch("setting", name, name))
        if (settingTarget(name) == "EQ") PlayerNav.openEqualizer() else PlayerNav.openSettings()
    }

    fun openRecent(item: RecentSearch, art: Song?) {
        when (item.type) {
            "song" -> art?.let { openSong(it) }
            "album" -> openAlbum(item.key.toLong(), item.label)
            "artist" -> openArtist(item.key)
            else -> openSetting(item.key)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(modifier = Modifier.fillMaxSize()) {

            // ───────── TOP: back + search field ─────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = OGRed,
                    modifier = Modifier
                        .size(30.dp)
                        .clickable {
                            keyboard?.hide()
                            onBack()
                        }
                )

                Spacer(Modifier.width(14.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .neoInset(15.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = { SearchScreenState.query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = SongFont,
                            fontSize = 14.sp,
                            color = OGRed
                        ),
                        cursorBrush = SolidColor(OGRed),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search songs, albums, artists, settings",
                                    fontFamily = SongFont,
                                    fontSize = 13.sp,
                                    color = OGRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    )
                }

                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = OGRed,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { SearchScreenState.query = "" }
                    )
                }
            }

            // ───────── CONTENT ─────────
            if (query.isBlank()) {
                RecentsGrid(
                    recents = recents,
                    songs = songs,
                    onClick = { item, art -> openRecent(item, art) },
                    onClearAll = { recents = RecentSearchStore.clear(context) },
                    onRemove = { recents = RecentSearchStore.remove(context, it) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp, end = 18.dp, top = 4.dp, bottom = 300.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (results.isEmpty) {
                        item {
                            Text(
                                text = "No results found",
                                fontFamily = SongFont,
                                fontSize = 16.sp,
                                color = SecondaryText,
                                modifier = Modifier.padding(top = 30.dp)
                            )
                        }
                    }

                    if (results.songs.isNotEmpty()) {
                        item(key = "h_songs") { SectionHeader("Songs") }
                        items(results.songs, key = { "s${it.id}" }) { song ->
                            val currentId = musicPlayerManager.currentSong.value?.id
                            ResultRow(
                                art = song,
                                icon = Icons.Default.MusicNote,
                                shape = RoundedCornerShape(12.dp),
                                title = song.title,
                                subtitle = song.artist.ifBlank { "Unknown Artist" },
                                highlight = currentId == song.id,
                                onClick = { openSong(song) }
                            )
                        }
                    }

                    if (results.albums.isNotEmpty()) {
                        item(key = "h_albums") { SectionHeader("Albums") }
                        items(results.albums, key = { "a${it.albumId}" }) { album ->
                            ResultRow(
                                art = album.art,
                                icon = Icons.Default.Album,
                                shape = RoundedCornerShape(12.dp),
                                title = album.name,
                                subtitle = album.artist,
                                onClick = { openAlbum(album.albumId, album.name) }
                            )
                        }
                    }

                    if (results.artists.isNotEmpty()) {
                        item(key = "h_artists") { SectionHeader("Artists") }
                        items(results.artists, key = { "r${it.name}" }) { artist ->
                            ResultRow(
                                art = artist.art,
                                icon = Icons.Default.People,
                                shape = CircleShape,
                                title = artist.name,
                                subtitle = "Artist",
                                onClick = { openArtist(artist.name) }
                            )
                        }
                    }

                    if (results.settings.isNotEmpty()) {
                        item(key = "h_settings") { SectionHeader("Quick settings") }
                        items(results.settings, key = { "t$it" }) { name ->
                            ResultRow(
                                art = null,
                                icon = Icons.Default.Settings,
                                shape = RoundedCornerShape(12.dp),
                                title = name,
                                subtitle = "Setting",
                                onClick = { openSetting(name) }
                            )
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
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontFamily = HeadingFont,
        fontSize = 17.sp,
        color = OGRed,
        modifier = Modifier.padding(top = 6.dp)
    )
}

// ───────── Recents: 4 x 3 grid ─────────

@Composable
private fun RecentsGrid(
    recents: List<RecentSearch>,
    songs: List<Song>,
    onClick: (RecentSearch, Song?) -> Unit,
    onRemove: (RecentSearch) -> Unit,
    onClearAll: () -> Unit
) {
    if (recents.isEmpty()) {
        Text(
            text = "Your recent searches will appear here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = SecondaryText,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
        )
        return
    }

    // Resolve the artwork song for each recent search, only when the data changes.
    val resolved = remember(recents, songs) {
        val byId = songs.associateBy { it.id }
        recents.map { item ->
            val art = when (item.type) {
                "song" -> byId[item.key.toLongOrNull()]
                "album" -> songs.firstOrNull { it.albumId == item.key.toLongOrNull() }
                "artist" -> songs.firstOrNull { it.artist.trim() == item.key }
                else -> null
            }
            Triple(item, art, item.type == "setting" || art != null)
        }.filter { it.third }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent searches", fontFamily = HeadingFont, fontSize = 17.sp, color = OGRed,
                modifier = Modifier.weight(1f))
            Text("Clear all", fontFamily = SongFont, fontSize = 13.sp, color = SecondaryText,
                modifier = Modifier.clickable { onClearAll() }.padding(6.dp))
        }

        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            resolved.take(12).chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (item, art, _) ->
                        RecentTile(
                            item = item,
                            art = art,
                            modifier = Modifier.weight(1f),
                            onClick = { onClick(item, art) },
                            onRemove = { onRemove(item) }
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun RecentTile(
    item: RecentSearch,
    art: Song?,
    modifier: Modifier,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val shape = if (item.type == "artist") CircleShape else RoundedCornerShape(14.dp)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .neoShadow(
                        OGShadowDark, OGShadowLight, 3.dp, 8.dp, 14.dp,
                        circular = item.type == "artist"
                    )
                    .background(OGBackground, shape)
                    .padding(4.dp)
            ) {
                Thumb(
                    song = art,
                    icon = when (item.type) {
                        "album" -> Icons.Default.Album
                        "artist" -> Icons.Default.People
                        "setting" -> Icons.Default.Settings
                        else -> Icons.Default.MusicNote
                    },
                    shape = shape,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC13151A))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = OGRed,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.label,
            fontFamily = SongFont,
            fontSize = 10.sp,
            color = PrimaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// ───────── Result row ─────────

@Composable
private fun ResultRow(
    art: Song?,
    icon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape,
    title: String,
    subtitle: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .neoShadow(
                if (highlight) OGRed else OGShadowDark,
                if (highlight) Color.Transparent else OGShadowLight,
                if (highlight) 0.dp else 4.dp,
                if (highlight) 5.dp else 12.dp,
                16.dp
            )
            .background(OGBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Thumb(
            song = art,
            icon = icon,
            shape = shape,
            modifier = Modifier.size(48.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = SongFont,
                fontSize = 14.sp,
                color = if (highlight) OGRed else PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Thumb(
    song: Song?,
    icon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier
) {
    val metadata = rememberSongMetadata(song)

    val image = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(shape)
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
                imageVector = icon,
                contentDescription = null,
                tint = if (song == null) OGRed else SecondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}