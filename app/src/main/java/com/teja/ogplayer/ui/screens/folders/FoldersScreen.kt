package com.teja.ogplayer.ui.screens.folders

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.FolderIndex
import com.teja.ogplayer.data.music.FolderScanner
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.CreatePlaylistDialog
import com.teja.ogplayer.ui.screens.songs.MoreMenuItem
import com.teja.ogplayer.ui.screens.songs.NeomorphicIconButton
import com.teja.ogplayer.ui.screens.songs.PlaylistSelectionDialog
import com.teja.ogplayer.ui.screens.songs.SearchField
import com.teja.ogplayer.ui.screens.songs.SongListItem
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

// The currently open folder is preserved when switching screens.
object FoldersScreenState {
    var path by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var autoScanned = false
}

private data class FolderEntry(
    val name: String,
    val path: String,
    val count: Int,
    val isSd: Boolean,
    val subtitle: String?
)

private class Level(
    val folders: List<FolderEntry>,
    val songIds: List<Long>
)

private fun rootOf(p: String): String {
    if (!p.startsWith("/storage/")) return "/" + p.removePrefix("/").substringBefore('/')
    val segs = p.removePrefix("/storage/").split('/')
    return if (segs[0] == "emulated") "/storage/emulated/${segs.getOrNull(1) ?: "0"}"
    else "/storage/${segs[0]}"
}

private fun rootLabel(root: String): String = when {
    root.startsWith("/storage/emulated/") -> {
        val user = root.substringAfterLast('/')
        if (user == "0") "Internal storage" else "Internal storage (user $user)"
    }
    root.startsWith("/storage/") -> "SD card"
    else -> root.trim('/').ifBlank { "Storage" }
}

private fun isSdRoot(root: String) =
    root.startsWith("/storage/") && !root.startsWith("/storage/emulated/")

private fun computeLevel(paths: Map<Long, String>, path: String?): Level {
    if (path == null) {
        val counts = LinkedHashMap<String, Int>()
        paths.values.forEach { p ->
            val root = rootOf(p)
            counts[root] = (counts[root] ?: 0) + 1
        }
        val roots = counts.entries
            .map { (root, count) ->
                FolderEntry(
                    name = rootLabel(root),
                    path = root,
                    count = count,
                    isSd = isSdRoot(root),
                    subtitle = if (isSdRoot(root)) root.substringAfterLast('/') else null
                )
            }
            .sortedBy { it.isSd }
        return Level(roots, emptyList())
    }

    val prefix = "$path/"
    val counts = HashMap<String, Int>()
    val direct = mutableListOf<Long>()

    paths.forEach { (id, p) ->
        if (!p.startsWith(prefix)) return@forEach
        val rel = p.substring(prefix.length)
        val slash = rel.indexOf('/')
        if (slash == -1) {
            direct.add(id)
        } else {
            val child = rel.substring(0, slash)
            counts[child] = (counts[child] ?: 0) + 1
        }
    }

    val folders = counts.entries
        .map { (name, count) -> FolderEntry(name, "$prefix$name", count, false, null) }
        .sortedBy { it.name.lowercase() }

    return Level(folders, direct)
}

@Composable
fun FoldersScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    onHomeClick: () -> Unit = {},
    onAllSongsClick: () -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onSearchClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val songs by viewModel.songs.collectAsState()
    val latestSongs by rememberUpdatedState(songs)
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    val path = FoldersScreenState.path
    val query = FoldersScreenState.query

    var showMoreMenu by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }

    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }

    // songId -> path (cached)
    val pathsState by produceState<Map<Long, String>?>(null, songs) {
        value = if (songs.isEmpty()) null else FolderIndex.paths(appContext, songs)
    }

    val songsById = remember(songs) { songs.associateBy { it.id } }

    val level = remember(pathsState, songsById, path) {
        val paths = pathsState ?: return@remember null
        // Skip songs that have been removed from the library.
        computeLevel(paths.filterKeys { it in songsById }, path)
    }

    val visibleFolders = remember(level, query) {
        level?.folders.orEmpty().filter { query.isBlank() || it.name.contains(query, true) }
    }

    val folderSongs = remember(level, songsById) {
        level?.songIds.orEmpty()
            .mapNotNull { songsById[it] }
            .sortedBy { it.fileName.lowercase() }
    }

    val visibleSongs = remember(folderSongs, query) {
        folderSongs.filter {
            query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.fileName.contains(query, true)
        }
    }

    fun runScan(trees: List<Uri>, silent: Boolean) {
        if (scanning || trees.isEmpty()) return
        scope.launch {
            scanning = true
            val beforeList = latestSongs
            val beforeCount = beforeList.size

            FolderScanner.scan(appContext, trees)
            viewModel.loadSongs()

            // Wait for the library to refresh (up to 4 seconds).
            var waited = 0
            while (latestSongs === beforeList && waited < 4000) {
                delay(300L)
                waited += 300
            }

            val added = latestSongs.size - beforeCount
            scanning = false

            when {
                added > 0 -> Toast.makeText(
                    context, "+$added songs added to player", Toast.LENGTH_SHORT
                ).show()

                !silent -> Toast.makeText(
                    context, "No new songs found", Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            FolderScanner.addTree(appContext, uri)
            runScan(listOf(uri), silent = false)
        }
    }

    // Silently rescan previously added folders when the screen opens.
    LaunchedEffect(Unit) {
        if (!FoldersScreenState.autoScanned) {
            FoldersScreenState.autoScanned = true
            runScan(FolderScanner.savedTrees(appContext), silent = true)
        }
    }

    // On Back, navigate up one level; return Home if already at the root.
    BackHandler {
        if (FoldersScreenState.path == null) {
            onHomeClick()
        } else {
            val current = FoldersScreenState.path!!
            val root = rootOf(current)
            FoldersScreenState.path =
                if (current == root) null else current.substringBeforeLast('/')
            FoldersScreenState.query = ""
        }
    }

    fun playFrom(song: Song) {
        musicPlayerManager.playQueue(folderSongs, song, false)
    }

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
                            text = "FOLDERS",
                            fontFamily = HeadingFont,
                            fontSize = 17.sp,
                            color = OGRed
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (scanning) "Scanning..." else visibleFolders.size.toString(),
                                fontFamily = SongFont,
                                fontSize = 12.sp,
                                color = OGRed
                            )
                            if (!scanning) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "folders",
                                    fontFamily = SongFont,
                                    fontSize = 12.sp,
                                    color = SecondaryText
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    SearchField(
                        query = query,
                        onQueryChange = { FoldersScreenState.query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = "Search Folders"
                    )

                    Spacer(Modifier.width(8.dp))

                    Box {
                        NeomorphicIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = "More",
                            onClick = { showMoreMenu = !showMoreMenu }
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
                                    icon = Icons.Default.CreateNewFolder,
                                    text = "Add folder",
                                    onClick = {
                                        showMoreMenu = false
                                        pickFolder.launch(null)
                                    }
                                )
                                MoreMenuItem(
                                    icon = Icons.Default.Refresh,
                                    text = "Rescan folders",
                                    onClick = {
                                        showMoreMenu = false
                                        val trees = FolderScanner.savedTrees(appContext)
                                        if (trees.isEmpty()) {
                                            Toast.makeText(
                                                context,
                                                "Add a folder first",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            runScan(trees, silent = false)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                OGQuickNavigation(
                    selected = OGNavigationItem.Folders,
                    onItemSelected = { item ->
                        when (item) {
                            OGNavigationItem.Home -> onHomeClick()
                            OGNavigationItem.AllSongs -> onAllSongsClick()
                            OGNavigationItem.TitleAlbum -> onAlbumsClick()
                            OGNavigationItem.Artists -> onArtistsClick()
                            OGNavigationItem.Playlists -> onPlaylistsClick()
                            OGNavigationItem.Favorites -> onFavoritesClick()
                            OGNavigationItem.Search -> onSearchClick()
                            else -> {}
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))

                // Breadcrumb
                if (path != null) {
                    val root = rootOf(path)
                    val crumb = buildString {
                        append(rootLabel(root))
                        path.removePrefix(root).split('/').filter { it.isNotBlank() }
                            .forEach { append(" / ").append(it) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Up",
                            tint = OGRed,
                            modifier = Modifier
                                .size(26.dp)
                                .clickable {
                                    FoldersScreenState.path =
                                        if (path == root) null else path.substringBeforeLast('/')
                                    FoldersScreenState.query = ""
                                }
                        )

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (path == root) rootLabel(root) else path.substringAfterLast('/'),
                                fontFamily = SongFont,
                                fontSize = 15.sp,
                                color = PrimaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = crumb,
                                fontFamily = HeadingFont,
                                fontSize = 10.sp,
                                color = OGRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Storage locations",
                        fontFamily = HeadingFont,
                        fontSize = 13.sp,
                        color = SecondaryText,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }

            // ───────── CONTENT ─────────
            when {
                level == null -> Box(Modifier.fillMaxSize())

                visibleFolders.isEmpty() && visibleSongs.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isBlank()) "No music found here" else "No matches",
                        fontFamily = SongFont,
                        fontSize = 18.sp,
                        color = SecondaryText
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp, end = 12.dp, top = 8.dp, bottom = 300.dp
                    )
                ) {
                    items(
                        items = visibleFolders,
                        key = { "f${it.path}" },
                        contentType = { "folder" }
                    ) { folder ->
                        FolderRow(folder) {
                            FoldersScreenState.path = folder.path
                            FoldersScreenState.query = ""
                        }
                    }

                    items(
                        items = visibleSongs,
                        key = { "s${it.id}" },
                        contentType = { "song" }
                    ) { song ->
                        SongListItem(
                            song = song,
                            musicPlayerManager = musicPlayerManager,
                            isFavorite = song.id in favoriteSongIds,
                            onPlayClick = { playFrom(song) },
                            onSongClick = { playFrom(song) },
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
            }
        }

        OGBottomPlayer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f),
            selectedItem = OGBottomNavItem.Home,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick,
            // Enable Next only when the currently playing song belongs to the open folder.
            onNextClick = {
                val current = musicPlayerManager.currentSong.value
                if (current != null && folderSongs.any { it.id == current.id }) {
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
                                context, "Playlist created and song added", Toast.LENGTH_SHORT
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
private fun FolderRow(folder: FolderEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .clickable(onClick = onClick)
            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 12.dp, 16.dp)
            .background(OGBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (folder.isSd) Icons.Default.SdCard else Icons.Default.Folder,
            contentDescription = null,
            tint = OGRed,
            modifier = Modifier.size(28.dp)
        )

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                fontFamily = SongFont,
                fontSize = 15.sp,
                color = PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (folder.subtitle != null) {
                Text(
                    text = folder.subtitle,
                    fontFamily = HeadingFont,
                    fontSize = 10.sp,
                    color = SecondaryText,
                    maxLines = 1
                )
            }
        }

        Text(
            text = folder.count.toString(),
            fontFamily = HeadingFont,
            fontSize = 13.sp,
            color = OGRed
        )

        Spacer(Modifier.width(6.dp))

        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = SecondaryText,
            modifier = Modifier.size(22.dp)
        )
    }
}