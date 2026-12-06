package com.teja.ogplayer.ui.screens.home

import com.teja.ogplayer.ui.components.OGMiniPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.text.style.TextOverflow
import com.teja.ogplayer.data.music.SongMetadata
import com.teja.ogplayer.data.music.SongMetadataLoader
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import android.net.Uri
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.OGFont
import com.teja.ogplayer.ui.theme.SongFont
import java.util.Calendar
import kotlinx.coroutines.delay
import com.teja.ogplayer.ui.components.OGNavigationItem
import com.teja.ogplayer.ui.components.OGQuickNavigation
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.teja.ogplayer.data.music.Song
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.DropdownMenu
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import androidx.compose.foundation.Image

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import com.teja.ogplayer.R

import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.material.icons.filled.Pause
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton


import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import com.teja.ogplayer.ui.components.PlayerNav


import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import com.teja.ogplayer.ui.screens.songs.SongListItem
import com.teja.ogplayer.data.music.MusicPlayerManager.PlaylistType

import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.teja.ogplayer.ui.theme.OGColors


private val OGRed = Color(0xFFFF0000)
private val OGBlack = Color(0xFF000000)

// Exact dark neomorphic palette requested from the reference UI.
private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    onAllSongsClick: () -> Unit = {},
    onFoldersClick: () -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onAlbumClick: (Long) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onAlbumsClick: () -> Unit = {},
    onArtistsClick: () -> Unit = {},
    albumsRowState: LazyListState = rememberLazyListState(),
    artistsRowState: LazyListState = rememberLazyListState(),
    madeForYouRowState: LazyListState = rememberLazyListState(),
    onSearchClick: () -> Unit = {},
) {
    val songs by viewModel.songs.collectAsState()

    val recentlyAdded by viewModel.recentlyAdded.collectAsState()

    val rediscoverSeed = remember {
        val calendar = Calendar.getInstance()
        calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }

    val rediscover by produceState<List<Song>>(emptyList(), songs, rediscoverSeed) {
        value = if (songs.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val counts = musicPlayerManager.songPlayCounts.value
                val random = kotlin.random.Random(rediscoverSeed + 7)

                songs
                    .distinctBy { it.id }
                    .groupBy { counts[it.id] ?: 0 }
                    .toSortedMap()
                    .values
                    .flatMap { it.shuffled(random) }
                    .take(18)
            }
        }
    }
    val moreFromArtists by produceState<List<Song>>(emptyList(), songs, rediscoverSeed) {
        value = if (songs.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val counts = musicPlayerManager.songPlayCounts.value
                val random = kotlin.random.Random(rediscoverSeed + 21)

                val byArtist = songs
                    .filter {
                        it.artist.isNotBlank() &&
                                !it.artist.equals("<unknown>", true) &&
                                !it.artist.equals("Unknown artist", true)
                    }
                    .groupBy { it.artist.trim() }

                // Select the top artists based on total play counts; use random artists if there is no play history.
                val topArtists = byArtist.entries
                    .map { (name, list) -> name to list.sumOf { counts[it.id] ?: 0 } }
                    .let { scored ->
                        if (scored.any { it.second > 0 }) {
                            scored.filter { it.second > 0 }.sortedByDescending { it.second }.take(5)
                        } else {
                            scored.shuffled(random).take(5)
                        }
                    }
                    .map { it.first }

                // Prioritize the least-played songs from each artist.
                val queues = topArtists.map { name ->
                    byArtist.getValue(name)
                        .groupBy { counts[it.id] ?: 0 }
                        .toSortedMap()
                        .values
                        .flatMap { it.shuffled(random) }
                        .toMutableList()
                }

                // Round-robin mix.
                buildList {
                    while (size < 18 && queues.any { it.isNotEmpty() }) {
                        queues.forEach { q ->
                            if (q.isNotEmpty() && size < 18) add(q.removeAt(0))
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(songs) {
        musicPlayerManager.setLibraryPlaylist(songs)
    }

    var showMoreMenu by rememberSaveable {
        mutableStateOf(false)
    }

    var selectedDailyMix by remember {
        mutableStateOf<DailyMix?>(null)
    }

    val recentlyPlayed = musicPlayerManager.recentlyPlayed.value

    val homeContext = LocalContext.current.applicationContext
    val recentForWarmUp = musicPlayerManager.recentlyPlayed.value
    val jumpForWarmUp = musicPlayerManager.jumpBackInSongs.value

    LaunchedEffect(recentForWarmUp, jumpForWarmUp, songs, recentlyAdded, rediscover, moreFromArtists) {
        SongMetadataLoader.warmUp(
            homeContext,
            recentForWarmUp.take(6) +
                    jumpForWarmUp.take(6) +
                    recentlyAdded.take(6) +
                    rediscover.take(6) +
                    moreFromArtists.take(6) +
                    songs.take(12)
        )
    }

    var libraryReady by remember { mutableStateOf(false) }

    LaunchedEffect(songs) {
        if (songs.isNotEmpty()) {
            libraryReady = true
        } else {
            delay(3000L) // If the library is genuinely empty, don't keep showing the skeleton indefinitely.
            libraryReady = true
        }
    }


    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {
        // Scrollable content is drawn first so the fixed top/bottom chrome
        // always stays visually above it while scrolling.

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 154.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 300.dp
            )
        ) {
            item {
                GreetingTitle()
                Spacer(modifier = Modifier.height(18.dp))
                HeroCarousel()
            }

            item {
                Spacer(modifier = Modifier.height(28.dp))
                SectionTitle("Recently played tracks")
                Spacer(modifier = Modifier.height(12.dp))
                val recent = musicPlayerManager.recentlyPlayed.value
                if (!libraryReady && recent.isEmpty()) {
                    SkeletonList(rows = 3, height = 70.dp, columns = 2)
                } else {
                    RecentlyPlayedGrid(
                        songs = recent,
                        musicPlayerManager = musicPlayerManager
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Daily mixes")
                Spacer(modifier = Modifier.height(14.dp))
                DailyMixes(
                    songs = songs,
                    musicPlayerManager = musicPlayerManager,
                    onMixClick = { mix ->
                        selectedDailyMix = mix
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Jump back in")
                Spacer(modifier = Modifier.height(14.dp))
                val jumpBack = musicPlayerManager.jumpBackInSongs.value
                if (!libraryReady && jumpBack.isEmpty()) {
                    SkeletonCardRow()
                } else {
                    JumpBackInSectionContent(
                        songs = jumpBack,
                        musicPlayerManager = musicPlayerManager
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Your top tracks")
                Spacer(modifier = Modifier.height(14.dp))
                TrackList(
                    count = 5,
                    songs = songs,
                    playCounts = musicPlayerManager.songPlayCounts.value,
                    musicPlayerManager = musicPlayerManager
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Albums")
                Spacer(modifier = Modifier.height(14.dp))
                AlbumsSection(
                    songs = songs,
                    onAlbumClick = onAlbumClick,
                    rowState = albumsRowState
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Recently added")
                Spacer(modifier = Modifier.height(14.dp))
                if (!libraryReady && recentlyAdded.isEmpty()) {
                    SkeletonCardRow()
                } else {
                    RecentlyAddedSection(
                        songs = recentlyAdded,
                        musicPlayerManager = musicPlayerManager
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Artists")
                Spacer(modifier = Modifier.height(14.dp))
                ArtistsSection(
                    songs = songs,
                    onArtistClick = onArtistClick,
                    rowState = artistsRowState
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Rediscover")
                Spacer(modifier = Modifier.height(14.dp))
                if (!libraryReady && rediscover.isEmpty()) {
                    SkeletonCardRow()
                } else {
                    RecentlyAddedSection(
                        songs = rediscover,
                        musicPlayerManager = musicPlayerManager,
                        emptyText = "Songs to rediscover will appear here"
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("Made for you")
                Spacer(modifier = Modifier.height(14.dp))
                MadeForYouSection(
                    songs = songs,
                    onAlbumClick = onAlbumClick,
                    rowState = madeForYouRowState
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                SectionTitle("More from artists you love")
                Spacer(modifier = Modifier.height(14.dp))
                if (!libraryReady && moreFromArtists.isEmpty()) {
                    SkeletonCardRow()
                } else {
                    RecentlyAddedSection(
                        songs = moreFromArtists,
                        musicPlayerManager = musicPlayerManager,
                        emptyText = "Songs from artists you love will appear here"
                    )
                }
                Spacer(modifier = Modifier.height(70.dp))
            }
        }


        // Fixed top chrome. Opaque background prevents scrolling content/text
        // from showing through the navigation row.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(OGBackground)
                .zIndex(2f)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            TopHeader(
                showMoreMenu = showMoreMenu,
                onMoreClick = {
                    showMoreMenu = !showMoreMenu
                },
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
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
            OGQuickNavigation(
                selected = OGNavigationItem.Home,
                onItemSelected = { item ->
                    when (item) {
                        OGNavigationItem.AllSongs -> onAllSongsClick()

                        OGNavigationItem.Folders -> onFoldersClick()

                        OGNavigationItem.Playlists -> onPlaylistsClick()

                        OGNavigationItem.Favorites -> onFavoritesClick()

                        OGNavigationItem.TitleAlbum -> onAlbumsClick()

                        OGNavigationItem.Artists -> onArtistsClick()

                        OGNavigationItem.Search -> onSearchClick()

                        else -> {
                            // Other sections later
                        }
                    }
                }
            )
        }

        // Fixed player + bottom navigation. A real gap separates the two cards.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)

                .background(OGBackground)
                .pointerInput(Unit) { detectTapGestures { } }
                .zIndex(3f)
                .padding(top = 10.dp, bottom = 8.dp)
        ) {
            OGMiniPlayer(musicPlayerManager = musicPlayerManager)
            Spacer(modifier = Modifier.height(14.dp))
            BottomNavigationBar()
        }

        selectedDailyMix?.let { mix ->
            DailyMixBottomSheet(
                mix = mix,
                musicPlayerManager = musicPlayerManager,
                viewModel = viewModel,
                onDismiss = {
                    selectedDailyMix = null
                }
            )
        }
    }
}

// =============================================================
// TOP HEADER
// Only OG and 3-dots have their own neomorphic surfaces.
// =============================================================

@Composable
private fun TopHeader(
    showMoreMenu: Boolean,
    onMoreClick: () -> Unit,
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onRandomOrder: () -> Unit,
    onPlayNext: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(58.dp)
    ) {
        Text(
            text = "OG",
            fontFamily = OGFont,
            fontSize = 42.sp,
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(OGRed, OGBlack)
                )
            ),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = OGRed,
                modifier = Modifier
                    .size(30.dp)
                    .clickable {
                        onMoreClick()
                    }
            )

            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = onDismiss,
                modifier = Modifier.background(Color.Transparent),
                offset = androidx.compose.ui.unit.DpOffset(
                    x = (-225).dp,
                    y = 6.dp
                ),
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                HomeMoreOptionsMenu(
                    onPlayAll = onPlayAll,
                    onRandomOrder = onRandomOrder,
                    onPlayNext = onPlayNext
                )
            }
        }
    }
}

@Composable
private fun HomeMoreOptionsMenu(
    onPlayAll: () -> Unit,
    onRandomOrder: () -> Unit,
    onPlayNext: () -> Unit
) {
    Column(
        modifier = Modifier.width(245.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HomeMoreMenuItem(
            icon = Icons.Default.PlayArrow,
            text = "Play all",
            onClick = onPlayAll
        )

        HomeMoreMenuItem(
            icon = Icons.Default.Shuffle,
            text = "Random order",
            onClick = onRandomOrder
        )

        HomeMoreMenuItem(
            icon = Icons.Default.PlaylistPlay,
            text = "Play next",
            onClick = onPlayNext
        )
    }
}

@Composable
private fun HomeMoreMenuItem(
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
            .background(OGBackground, shape)
            .border(
                width = 1.dp,
                color = com.teja.ogplayer.ui.theme.OGColors.border,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = OGRed
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = text,
            fontFamily = SongFont,
            fontSize = 14.sp,
            color = com.teja.ogplayer.ui.theme.OGColors.primaryText,
            maxLines = 1
        )
    }
}

// =============================================================
// TIME-BASED GREETING
// =============================================================

@Composable
private fun GreetingTitle() {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = greeting,
            fontFamily = HeadingFont,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "OG",
            fontFamily = OGFont,
            fontSize = 39.sp,
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(OGRed, OGBlack)
                )
            )
        )
    }
}

// =============================================================
// IMAGE CAROUSEL
// One fixed box. Add real images later.
// Slides every 5 seconds.
// =============================================================





@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun HeroCarousel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imageFolder = remember(context) {
        File(context.filesDir, "carousel_images").apply { mkdirs() }
    }

    val preferences = remember(context) {
        context.getSharedPreferences("og_player_home", Context.MODE_PRIVATE)
    }

    // Detect drawable images that actually exist.
    val defaultImages = remember(context) {
        listOf("hero_01", "hero_02", "hero_03", "hero_04")
            .filter { name ->
                context.resources.getIdentifier(
                    name, "drawable", context.packageName
                ) != 0
            }
            .map { name -> "drawable:$name" }
    }

    var imageFiles by remember(context) {
        mutableStateOf(loadCarouselImages(context, defaultImages))
    }

    var currentIndex by rememberSaveable {
        mutableIntStateOf(0)
    }

    var showImageManager by rememberSaveable {
        mutableStateOf(false)
    }

    val customImageCount = imageFiles.count {
        it.startsWith("file:")
    }

    val remainingSlots = 10 - customImageCount

    // Used when exactly one slot remains.
    val singleImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            importCarouselImages(
                uris = listOf(uri),
                context = context,
                imageFolder = imageFolder,
                imageFiles = imageFiles,
                onImagesUpdated = { updated ->
                    imageFiles = updated
                    currentIndex = 0
                }
            )
        }
    }

    // The picker limit follows the remaining slots.
    val multipleImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = remainingSlots.coerceAtLeast(2)
        )
    ) { uris ->
        if (uris.isNotEmpty()) {
            importCarouselImages(
                uris = uris.take(remainingSlots),
                context = context,
                imageFolder = imageFolder,
                imageFiles = imageFiles,
                onImagesUpdated = { updated ->
                    imageFiles = updated
                    currentIndex = 0
                }
            )
        }
    }

    LaunchedEffect(imageFiles) {
        currentIndex = 0

        if (imageFiles.isNotEmpty()) {
            while (true) {
                delay(5000L)
                currentIndex = (currentIndex + 1) % imageFiles.size
            }
        }
    }

    NeomorphicSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(185.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (imageFiles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No carousel images",
                        fontFamily = HeadingFont,
                        color = OGRed
                    )
                }
            } else {
                val safeIndex = currentIndex.coerceIn(
                    0, imageFiles.lastIndex
                )

                AnimatedContent(
                    targetState = imageFiles[safeIndex],
                    transitionSpec = {
                        (
                                slideInHorizontally { width -> width } +
                                        fadeIn()
                                ).togetherWith(
                                slideOutHorizontally { width -> -width } +
                                        fadeOut()
                            ).using(SizeTransform(clip = true))
                    },
                    label = "hero_carousel"
                ) { imageKey ->
                    val imageModifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))

                    when {
                        imageKey.startsWith("drawable:") -> {
                            val resourceId = context.resources.getIdentifier(
                                imageKey.removePrefix("drawable:"),
                                "drawable",
                                context.packageName
                            )

                            if (resourceId != 0) {
                                Image(
                                    painter = painterResource(resourceId),
                                    contentDescription = "Carousel image",
                                    contentScale = ContentScale.Crop,
                                    modifier = imageModifier
                                )
                            }
                        }

                        imageKey.startsWith("file:") -> {
                            val path = File(
                                imageFolder,
                                imageKey.removePrefix("file:")
                            ).absolutePath

                            val bitmap = remember(path) {
                                decodeCarouselImage(path)
                            }

                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Custom carousel image",
                                    contentScale = ContentScale.Crop,
                                    modifier = imageModifier
                                )
                            }
                        }
                    }
                }
            }

            // Transparent + icon at bottom-right.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { showImageManager = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Manage carousel images",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    if (showImageManager) {
        AlertDialog(
            onDismissRequest = { showImageManager = false },
            containerColor = OGBackground,
            title = {
                Text(
                    text = "Manage Carousel Images (${imageFiles.size}/10)",
                    fontFamily = HeadingFont,
                    color = OGRed
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = imageFiles,
                            key = { it }
                        ) { imageKey ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color(0xFF25282E),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(
                                        start = 12.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                        end = 4.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (imageKey.startsWith("drawable:")) {
                                        imageKey.removePrefix("drawable:")
                                    } else {
                                        "Custom image"
                                    },
                                    fontFamily = SongFont,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )

                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove image",
                                    tint = OGRed,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val updated = imageFiles - imageKey

                                            // Delete the file only for custom images.
                                            if (imageKey.startsWith("file:")) {
                                                File(
                                                    imageFolder,
                                                    imageKey.removePrefix("file:")
                                                ).delete()
                                            }

                                            // If the last custom image is removed,
                                            // restore the bundled drawable images.
                                            val finalImages = if (updated.isEmpty()) {
                                                defaultImages.take(10)
                                            } else {
                                                updated.take(10)
                                            }

                                            imageFiles = finalImages
                                            saveCarouselImages(
                                                context,
                                                finalImages
                                            )
                                            currentIndex = 0
                                        }
                                        .padding(9.dp)
                                )
                            }
                        }
                    }

                    TextButton(
                        enabled = customImageCount < 10,
                        onClick = {
                            when {
                                customImageCount >= 10 -> Unit

                                customImageCount == 9 -> {
                                    singleImagePicker.launch("image/*")
                                }

                                else -> {
                                    multipleImagePicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts
                                                .PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = if (customImageCount < 10) OGRed else Color.Gray
                        )

                        Spacer(Modifier.width(6.dp))

                        Text(
                            text = if (customImageCount >= 10) {
                                "Maximum 10 images reached"
                            } else {
                                "Add Images ($customImageCount/10)"
                            },
                            color = if (customImageCount < 10) OGRed else Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImageManager = false }) {
                    Text("Done", color = OGRed)
                }
            }
        )
    }
}









private fun loadCarouselImages(
    context: Context,
    defaultImages: List<String>
): List<String> {
    val preferences = context.getSharedPreferences(
        "og_player_home",
        Context.MODE_PRIVATE
    )

    val imageFolder = File(context.filesDir, "carousel_images")

    val savedKeys = preferences.getString(
        "carousel_image_files",
        null
    ).orEmpty()
        .split("\n")
        .filter { it.isNotBlank() }

    val validCustomImages = savedKeys
        .filter { it.startsWith("file:") }
        .filter { key ->
            File(
                imageFolder,
                key.removePrefix("file:")
            ).exists()
        }
        .take(10)

    // If custom images exist, restore only those.
    if (validCustomImages.isNotEmpty()) {
        saveCarouselImages(context, validCustomImages)
        return validCustomImages
    }

    // No custom images: restore the saved drawable selection,
    // or defaults if the saved list is empty/invalid.
    val validDrawables = savedKeys
        .filter { it.startsWith("drawable:") }
        .filter { key ->
            context.resources.getIdentifier(
                key.removePrefix("drawable:"),
                "drawable",
                context.packageName
            ) != 0
        }
        .take(10)

    val result = validDrawables.ifEmpty {
        defaultImages.take(10)
    }

    saveCarouselImages(context, result)
    return result
}



private fun saveCarouselImages(
    context: Context,
    images: List<String>
) {
    context.getSharedPreferences(
        "og_player_home",
        Context.MODE_PRIVATE
    ).edit()
        .putString(
            "carousel_image_files",
            images.take(10).joinToString("\n")
        )
        .putBoolean("carousel_selection_initialized", true)
        .apply()
}



private fun importCarouselImages(
    uris: List<Uri>,
    context: Context,
    imageFolder: File,
    imageFiles: List<String>,
    onImagesUpdated: (List<String>) -> Unit
) {
    if (uris.isEmpty()) return

    // Drawable defaults don't count toward the 10 custom-image limit.
    val existingCustomImages = imageFiles.filter {
        it.startsWith("file:")
    }

    val availableSlots = 10 - existingCustomImages.size
    if (availableSlots <= 0) return

    kotlinx.coroutines.MainScope().launch {
        val copiedKeys = withContext(Dispatchers.IO) {
            uris.take(availableSlots).mapIndexedNotNull { index, uri ->
                runCatching {
                    val fileName =
                        "slide_${System.currentTimeMillis()}_$index.img"
                    val destination = File(imageFolder, fileName)

                    val copied = context.contentResolver
                        .openInputStream(uri)
                        ?.use { input ->
                            destination.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }

                    if (copied != null && destination.length() > 0L) {
                        "file:$fileName"
                    } else {
                        destination.delete()
                        null
                    }
                }.getOrNull()
            }
        }

        // First custom upload replaces defaults.
        // Later uploads append to existing custom images.
        val updated = (existingCustomImages + copiedKeys)
            .distinct()
            .take(10)

        saveCarouselImages(context, updated)
        onImagesUpdated(updated)
    }
}


private fun decodeCarouselImage(
    path: String
): androidx.compose.ui.graphics.ImageBitmap? {
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }

    BitmapFactory.decodeFile(path, bounds)

    var sampleSize = 1

    while (
        bounds.outWidth / sampleSize > 1600 ||
        bounds.outHeight / sampleSize > 1000
    ) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }

    return BitmapFactory.decodeFile(path, options)
        ?.asImageBitmap()
}



// =============================================================
// SECTION TITLE
// Solid #FF0000 only.
// =============================================================

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontFamily = HeadingFont,
        fontSize = 17.sp,
        color = OGRed
    )
}

// =============================================================
// RECENTLY PLAYED — 3 ROWS × 2 COLUMNS
// Not square-card style.
// =============================================================



@Composable
private fun RecentlyPlayedGrid(
    songs: List<Song>,
    musicPlayerManager: MusicPlayerManager
) {
    val recentSongs = songs.take(6)
    val currentSong = musicPlayerManager.currentSong.value

    if (recentSongs.isEmpty()) {
        Text(
            text = "Play some tracks to see them here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = Color(0xFF9A9CA5),
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        recentSongs.chunked(2).forEach { rowSongs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowSongs.forEach { song ->
                    RecentTrackItem(
                        song = song,
                        isCurrentlyPlaying = currentSong?.id == song.id,
                        onClick = {
                            if (currentSong?.id != song.id) {
                                musicPlayerManager.playSong(song)
                            } else if (musicPlayerManager.isPlaying.value) {
                                musicPlayerManager.pause()
                            } else {
                                musicPlayerManager.resume()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (rowSongs.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}


@Composable
private fun JumpBackInSectionContent(
    songs: List<Song>,
    musicPlayerManager: MusicPlayerManager
) {
    if (songs.isEmpty()) {
        Text(
            text = "Incomplete tracks will appear here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = Color(0xFF9A9CA5),
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    val visibleSongs = remember(songs) { songs.take(18) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = visibleSongs,
                key = { it.id },
                contentType = { "jump_back_card" }
            ) { song ->
                JumpBackInCard(
                    song = song,
                    isCurrentlyPlaying =
                        musicPlayerManager.currentSong.value?.id == song.id,
                    onClick = { musicPlayerManager.playJumpBackInSong(song) }
                )
            }
        }
    }
}

@Composable
private fun JumpBackInCard(
    song: Song,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    artistColor: Color = com.teja.ogplayer.ui.theme.OGColors.secondaryText
) {
    val metadata = rememberSongMetadata(song)

    val artworkImage = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    val cardShape = RoundedCornerShape(20.dp)

    NeomorphicSurface(
        modifier = Modifier
            .width(145.dp)
            .clickable(onClick = onClick),
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isCurrentlyPlaying) 1.5.dp else 0.dp,
                    color = if (isCurrentlyPlaying) OGRed else Color.Transparent,
                    shape = cardShape
                )
                .padding(8.dp)
        ) {
            NeomorphicSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(129.dp),
                shape = RoundedCornerShape(15.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkImage != null) {
                        Image(
                            bitmap = artworkImage,
                            contentDescription = "${song.title} album cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = if (isCurrentlyPlaying) OGRed
                            else com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = song.title,
                fontFamily = SongFont,
                fontSize = 13.sp,
                color = if (isCurrentlyPlaying) OGRed else com.teja.ogplayer.ui.theme.OGColors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = song.artist.ifBlank { "Unknown artist" },
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = artistColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
private fun RecentTrackItem(
    song: Song,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {



    val metadata = rememberSongMetadata(song)
    val artwork = metadata.artwork


    val cardShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .clickable(onClick = onClick)
            .neoShadow(
                dark = if (isCurrentlyPlaying) OGRed else OGShadowDark,
                light = if (isCurrentlyPlaying) Color.Transparent else OGShadowLight,
                offset = if (isCurrentlyPlaying) 0.dp else 4.dp,
                blur = if (isCurrentlyPlaying) 5.dp else 12.dp,
                radius = 16.dp
            )
            .background(OGBackground, cardShape)
            .border(
                width = if (isCurrentlyPlaying) 1.5.dp else 0.dp,
                color = if (isCurrentlyPlaying) {
                    OGRed
                } else {
                    Color.Transparent
                },
                shape = cardShape
            )
            .padding(8.dp)
            .height(54.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Album cover
        NeomorphicSurface(
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(13.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = artwork

                if (bitmap != null && !bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "${song.title} album cover",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(13.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (isCurrentlyPlaying) {
                            OGRed
                        } else {
                            com.teja.ogplayer.ui.theme.OGColors.secondaryText
                        },
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(9.dp))

        Text(
            text = song.title,
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = if (isCurrentlyPlaying) {
                OGRed
            } else {
                com.teja.ogplayer.ui.theme.OGColors.primaryText
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}



private data class DailyMix(
    val number: Int,
    val songs: List<Song>
)

@Composable
private fun DailyMixes(
    songs: List<Song>,
    musicPlayerManager: MusicPlayerManager,
    onMixClick: (DailyMix) -> Unit
) {
    val todaySeed = remember {
        val calendar = Calendar.getInstance()
        calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }

    // Perform heavy grouping and shuffling in the background instead of on the main thread.
    val mixes by produceState<List<DailyMix>?>(
        initialValue = null,
        songs,
        todaySeed
    ) {
        value = if (songs.isEmpty()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                val random = kotlin.random.Random(todaySeed)

                songs
                    .distinctBy { it.id }
                    .filter {
                        it.artist.isNotBlank() &&
                                !it.artist.equals("Unknown artist", true) &&
                                !it.artist.equals("<unknown>", true)
                    }
                    .groupBy { it.artist.trim() }
                    .toList()
                    .shuffled(random)
                    .mapNotNull { (_, artistSongs) ->
                        artistSongs.shuffled(random).firstOrNull()
                    }
                    .shuffled(random)
                    .take(100)
                    .chunked(25)
                    .take(4)
                    .mapIndexed { index, group ->
                        DailyMix(number = index + 1, songs = group)
                    }
            }
        }
    }

    val readyMixes = mixes

    if (readyMixes == null) {
        SkeletonCardRow()
        return
    }

    if (readyMixes.isEmpty()) {
        Text(
            text = "Add music from different artists to create Daily Mixes",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = com.teja.ogplayer.ui.theme.OGColors.secondaryText
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = readyMixes,
                key = { it.number },
                contentType = { "mix_card" }
            ) { mix ->
                DailyMixCard(
                    mix = mix,
                    onClick = { onMixClick(mix) }
                )
            }
        }
    }
}

@Composable
private fun DailyMixCard(
    mix: DailyMix,
    onClick: () -> Unit
) {

    val context = LocalContext.current
    val coverSong = mix.songs.firstOrNull()

    val metadata = rememberSongMetadata(coverSong)
    val artwork = metadata.artwork


    val cardShape = RoundedCornerShape(20.dp)

    NeomorphicSurface(
        modifier = Modifier
            .width(145.dp)
            .clickable(onClick = onClick),
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            // Artwork with MIX label overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(129.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(com.teja.ogplayer.ui.theme.OGColors.deep),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = artwork

                if (bitmap != null && !bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Daily Mix ${mix.number} cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Default music artwork",
                        tint = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // MIX 1 overlay at the bottom of artwork
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(
                                bottomStart = 15.dp,
                                bottomEnd = 15.dp
                            )
                        )
                        .padding(
                            horizontal = 8.dp,
                            vertical = 7.dp
                        )
                ) {
                    Text(
                        text = "MIX ${mix.number}",
                        fontFamily = HeadingFont,
                        fontSize = 12.sp,
                        color = OGColors.primaryText,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            // Artist name below artwork
            Text(
                text = coverSong?.artist
                    ?.takeIf { it.isNotBlank() }
                    ?: "Unknown Artist",
                fontFamily = SongFont,
                fontSize = 13.sp,
                color = com.teja.ogplayer.ui.theme.OGColors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            // Total songs in this mix
            Text(
                text = "${mix.songs.size} tracks",
                fontFamily = SongFont,
                fontSize = 12.sp,
                color = OGRed,
                maxLines = 1
            )
        }
    }
}



// =============================================================
// HORIZONTAL CARDS
// Proper left/right breathing room.
// =============================================================

@Composable
private fun HorizontalCards(
    count: Int,
    circular: Boolean = false
) {
    val labels = listOf(
        "Album",
        "Mix",
        "Playlist",
        "Collection"
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .requiredWidth(maxWidth + 40.dp)   // parent padding 20dp+20dp cancel
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 8dp padding + 12dp spacing = 20dp, keeping the cards aligned with the section heading.
            Spacer(Modifier.width(14.dp))

            repeat(count) { index ->
                Column(
                    modifier = Modifier.width(145.dp)
                ) {
                    NeomorphicSurface(
                        modifier = Modifier.size(145.dp),
                        shape = if (circular) {
                            RoundedCornerShape(73.dp)
                        } else {
                            RoundedCornerShape(20.dp)
                        },
                        circular = circular
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (circular) {
                                    Icons.Default.People
                                } else {
                                    Icons.Default.Album
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(9.dp))

                    Text(
                        text = if (circular) "Artist"
                        else labels[index % labels.size],
                        fontFamily = SongFont,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )

                    if (!circular) {
                        Text(
                            text = "2026",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // last card right side space
            Spacer(Modifier.width(8.dp))
        }
    }
}


private data class AlbumItem(
    val albumId: Long,
    val name: String,
    val artist: String,
    val songs: List<Song>
)

@Composable
private fun AlbumsSection(
    songs: List<Song>,
    onAlbumClick: (Long) -> Unit,
    rowState: LazyListState
) {
    val albums = rememberAlbums(songs)

    if (albums == null) {
        SkeletonCardRow()
        return
    }

    if (albums.isEmpty()) {
        Text(
            text = "Your albums will appear here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = com.teja.ogplayer.ui.theme.OGColors.secondaryText
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            state = rowState,
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = albums,
                key = { it.albumId },
                contentType = { "album" }
            ) { album ->
                AlbumCard(album = album, onClick = { onAlbumClick(album.albumId) })
            }
        }
    }
}

@Composable
private fun AlbumCard(album: AlbumItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val firstSong = album.songs.firstOrNull()

    // Start from memory cache instantly (no flicker / no IO hop).
    val metadata = rememberSongMetadata(firstSong)

    val artworkImage = remember(metadata.artwork) {
        metadata.artwork
            ?.takeIf { !it.isRecycled }
            ?.asImageBitmap()
    }

    NeomorphicSurface(
        modifier = Modifier
            .width(145.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(com.teja.ogplayer.ui.theme.OGColors.deep),
                contentAlignment = Alignment.Center
            ) {
                if (artworkImage != null) {
                    Image(
                        bitmap = artworkImage,
                        contentDescription = "${album.name} album cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = "Album artwork",
                        tint = OGRed,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = "Album",
                    tint = OGRed,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .size(25.dp)
                        .background(
                            com.teja.ogplayer.ui.theme.OGColors.background.copy(alpha = 0.85f),
                            CircleShape
                        )
                        .padding(4.dp)
                )
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = album.name,
                fontFamily = SongFont,
                fontSize = 13.sp,
                color = com.teja.ogplayer.ui.theme.OGColors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = album.artist,
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = OGRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MadeForYouSection(
    songs: List<Song>,
    onAlbumClick: (Long) -> Unit,
    rowState: LazyListState
) {
    val albums = rememberAlbums(songs)

    val seed = remember {
        val calendar = Calendar.getInstance()
        calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }

    val picks = remember(albums, seed) {
        albums?.shuffled(kotlin.random.Random(seed + 13))?.take(20)
    }

    if (picks == null) {
        SkeletonCardRow()
        return
    }

    if (picks.isEmpty()) {
        Text(
            text = "Albums made for you will appear here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = com.teja.ogplayer.ui.theme.OGColors.secondaryText
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            state = rowState,
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = picks,
                key = { it.albumId },
                contentType = { "made_for_you" }
            ) { album ->
                AlbumCard(album = album, onClick = { onAlbumClick(album.albumId) })
            }
        }
    }
}

// =============================================================
// TOP TRACK LIST
// =============================================================

@Composable
private fun TrackList(
    count: Int,
    songs: List<Song>,
    playCounts: Map<Long, Int>,
    musicPlayerManager: MusicPlayerManager
) {
    val topTracks by produceState<List<Song>?>(
        initialValue = null,
        songs,
        playCounts,
        count
    ) {
        value = if (songs.isEmpty()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                val ranked = songs
                    .filter { (playCounts[it.id] ?: 0) > 0 }
                    .sortedWith(
                        compareByDescending<Song> { playCounts[it.id] ?: 0 }
                            .thenBy { it.title.lowercase() }
                    )
                    .take(count)

                if (ranked.size >= count) {
                    ranked
                } else {
                    val rankedIds = ranked.mapTo(HashSet()) { it.id }
                    ranked + songs
                        .filter { it.id !in rankedIds }
                        .shuffled()
                        .take(count - ranked.size)
                }
            }
        }
    }

    val tracks = topTracks

    if (tracks == null) {
        SkeletonList(rows = 3, height = 68.dp)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        tracks.forEach { song ->
            key(song.id) {
                TopTrackItem(
                    song = song,
                    onClick = { musicPlayerManager.playJumpBackInSong(song) }
                )
            }
        }
    }
}

@Composable
private fun TopTrackItem(
    song: Song,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val metadata = rememberSongMetadata(song)

    val artwork = metadata.artwork

    val qualityText = remember(
        metadata.bitDepth,
        metadata.sampleRate
    ) {
        buildList {
            metadata.bitDepth?.takeIf { it > 0 }
                ?.let { add("$it-BIT") }

            metadata.sampleRate?.takeIf { it > 0 }
                ?.let {
                    val rate = it / 1000f
                    val formatted = if (rate % 1f == 0f) {
                        rate.toInt().toString()
                    } else {
                        String.format(java.util.Locale.US, "%.1f", rate)
                    }
                    add("$formatted KHZ")
                }
        }.joinToString(" · ")
    }

    NeomorphicSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 0.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Automatic artwork without an extra shadowed surface.
            // Raised neomorphic artwork tile
            NeomorphicSurface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = artwork

                    if (bitmap != null && !bitmap.isRecycled) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "${song.title} artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        // No separate black background; use the card's surface.
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    fontFamily = SongFont,
                    fontSize = 15.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = song.artist.ifBlank { "Unknown Artist" },
                    fontFamily = SongFont,
                    fontSize = 12.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))


            if (qualityText.isNotBlank()) {
                Box(
                    modifier = Modifier.widthIn(max = 115.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = qualityText,
                        fontFamily = HeadingFont,
                        fontSize = 10.sp,
                        color = OGRed,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}


// =============================================================
// FIXED BOTTOM NAVIGATION
// Search is intentionally NOT here.
// =============================================================

@Composable
private fun BottomNavigationBar() {
    NeomorphicSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(27.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(Icons.Default.Home, "Home", selected = true)
            BottomNavItem(
                icon = Icons.Default.MusicNote,
                label = "Playing",
                onClick = { PlayerNav.open() }
            )
            BottomNavItem(Icons.Default.Equalizer, "Equalizer", onClick = { PlayerNav.openEqualizer() })
            BottomNavItem(Icons.Default.Settings, "Settings", onClick = { PlayerNav.openSettings() })
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) OGRed
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(23.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            fontSize = 11.sp,
            color = if (selected) OGRed
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// =============================================================
// NEOMORPHIC SURFACE
// Exact reference: #1E2025 + 5px 5px 15px #13151A,
// -5px -5px 15px #292D36.
// =============================================================

@Composable
private fun NeomorphicSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    circular: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .neoShadow(OGShadowDark, OGShadowLight, 5.dp, 15.dp, 20.dp, circular)
            .background(
                color = OGBackground,
                shape = shape
            )
    ) {
        content()
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyMixBottomSheet(
    mix: DailyMix,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false
    )

    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OGBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(54.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(OGRed)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "MIX ${mix.number}",
                fontFamily = HeadingFont,
                fontSize = 24.sp,
                color = OGRed
            )

            Spacer(Modifier.height(5.dp))

            // Artist on the left, track count on the right.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mix.songs.firstOrNull()?.artist
                        ?.takeIf { it.isNotBlank() }
                        ?: "Unknown Artist",
                    fontFamily = SongFont,
                    fontSize = 13.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = "${mix.songs.size}",
                    fontFamily = HeadingFont,
                    fontSize = 14.sp,
                    color = OGRed
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = "TRACKS",
                    fontFamily = SongFont,
                    fontSize = 13.sp,
                    color = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                    maxLines = 1
                )
            }


            // Space above Play All button
            Spacer(Modifier.height(28.dp))

            NeomorphicSurface(
                modifier = Modifier
                    .width(150.dp)          // button width
                    .height(48.dp)          // button height

                    .clickable {
                        if (mix.songs.isNotEmpty()) {
                            musicPlayerManager.setPlaylist(
                                mix.songs,
                                PlaylistType.PLAYLIST
                            )
                            musicPlayerManager.playSong(mix.songs.first())
                        }
                    },
                shape = RoundedCornerShape(24.dp)   // height/2 = full pill
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = OGRed,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = "PLAY ALL",
                        color = OGRed,
                        fontFamily = HeadingFont,
                        fontSize = 15.sp,
                        style = TextStyle(
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = mix.songs,
                    key = { it.id }
                ) { song ->
                    SongListItem(
                        song = song,
                        musicPlayerManager = musicPlayerManager,

                        // Stay synchronized with Favorites screen.
                        isFavorite = song.id in favoriteSongIds,

                        onSongClick = {
                            musicPlayerManager.setPlaylist(
                                mix.songs,
                                PlaylistType.PLAYLIST
                            )
                            musicPlayerManager.playSong(song)
                        },

                        onFavoriteClick = {
                            val added = viewModel.toggleFavorite(song.id)

                            android.widget.Toast.makeText(
                                context,
                                if (added) {
                                    "Song added to Favorites"
                                } else {
                                    "Song removed from Favorites"
                                },
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },

                        onPlayNextClick = {
                            musicPlayerManager.addToPlayNext(song)
                        },

                        onAddToQueueClick = {
                            musicPlayerManager.addToQueue(song)

                            android.widget.Toast.makeText(
                                context,
                                "Added to Queue",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },

                        showOnlyQueueActions = true
                    )
                }
            }
        }
    }
}




@Composable
private fun SkeletonCardRow(count: Int = 3, height: Dp = 190.dp) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(400L)
        show = true
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (show) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(count) {
                    NeomorphicSurface(
                        modifier = Modifier
                            .width(145.dp)
                            .height(height),
                        shape = RoundedCornerShape(20.dp)
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun SkeletonList(rows: Int, height: Dp, columns: Int = 1) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(400L)
        show = true
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height * rows + 14.dp * (rows - 1))
    ) {
        if (show) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(columns) {
                            NeomorphicSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(height),
                                shape = RoundedCornerShape(16.dp)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentlyAddedSection(
    songs: List<Song>,
    musicPlayerManager: MusicPlayerManager,
    emptyText: String = "Newly added tracks will appear here"
) {
    if (songs.isEmpty()) {
        Text(
            text = emptyText,
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = Color(0xFF9A9CA5),
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    val visibleSongs = remember(songs) { songs.take(18) }
    val currentId = musicPlayerManager.currentSong.value?.id

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = visibleSongs,
                key = { it.id },
                contentType = { "recent_added_card" }
            ) { song ->
                JumpBackInCard(
                    song = song,
                    isCurrentlyPlaying = currentId == song.id,
                    artistColor = OGRed,
                    onClick = {
                        musicPlayerManager.playQueue(
                            visibleSongs,
                            song,
                            false
                        )
                    }
                )
            }
        }
    }
}

private data class ArtistItem(
    val name: String,
    val songs: List<Song>
)

@Composable
private fun ArtistsSection(
    songs: List<Song>,
    onArtistClick: (String) -> Unit,
    rowState: LazyListState
) {
    val artists = rememberArtists(songs)

    if (artists == null) {
        SkeletonCardRow()
        return
    }

    if (artists.isEmpty()) {
        Text(
            text = "Your artists will appear here",
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = com.teja.ogplayer.ui.theme.OGColors.secondaryText
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            state = rowState,
            modifier = Modifier.requiredWidth(maxWidth + 40.dp),
            contentPadding = PaddingValues(start = 26.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = artists,
                key = { it.name },
                contentType = { "artist" }
            ) { artist ->
                ArtistCard(
                    artist = artist,
                    onClick = { onArtistClick(artist.name) }
                )
            }
        }
    }
}

@Composable
private fun ArtistCard(
    artist: ArtistItem,
    onClick: () -> Unit
) {
    val metadata = rememberSongMetadata(artist.songs.firstOrNull())

    val image = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Column(
        modifier = Modifier
            .width(145.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeomorphicSurface(
            modifier = Modifier.size(145.dp),
            shape = CircleShape,
            circular = true
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(com.teja.ogplayer.ui.theme.OGColors.deep),
                contentAlignment = Alignment.Center
            ) {
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = "${artist.name} artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.People,
                        contentDescription = null,
                        tint = com.teja.ogplayer.ui.theme.OGColors.secondaryText,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = artist.name,
            fontFamily = SongFont,
            fontSize = 13.sp,
            color = OGColors.primaryText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private object HomeCache {
    var albumsSource: List<Song>? = null
    var albums: List<AlbumItem>? = null
    var artistsSource: List<Song>? = null
    var artists: List<ArtistItem>? = null
}

private fun computeAlbums(songs: List<Song>): List<AlbumItem> =
    songs
        .filter { it.album.isNotBlank() }
        .groupBy { it.albumId }
        .mapNotNull { (albumId, albumSongs) ->
            val firstSong = albumSongs.firstOrNull() ?: return@mapNotNull null
            AlbumItem(
                albumId = albumId,
                name = firstSong.album.trim(),
                artist = firstSong.artist.takeIf { it.isNotBlank() } ?: "Unknown Artist",
                songs = albumSongs
            )
        }
        .distinctBy { it.albumId }
        .sortedWith(
            compareBy<AlbumItem> {
                when {
                    it.name.firstOrNull()?.isDigit() == true -> 0
                    it.name.firstOrNull()?.isLetter() == true -> 1
                    else -> 2
                }
            }.thenBy { it.name.lowercase() }
        )

private fun computeArtists(songs: List<Song>): List<ArtistItem> =
    songs
        .filter {
            it.artist.isNotBlank() &&
                    !it.artist.equals("<unknown>", true) &&
                    !it.artist.equals("Unknown artist", true)
        }
        .groupBy { it.artist.trim() }
        .map { (name, list) -> ArtistItem(name, list) }
        .sortedWith(
            compareBy<ArtistItem> {
                when {
                    it.name.firstOrNull()?.isDigit() == true -> 0
                    it.name.firstOrNull()?.isLetter() == true -> 1
                    else -> 2
                }
            }.thenBy { it.name.lowercase() }
        )

@Composable
private fun rememberAlbums(songs: List<Song>): List<AlbumItem>? {
    val cached = HomeCache.albums?.takeIf { HomeCache.albumsSource === songs }

    val state by produceState<List<AlbumItem>?>(cached, songs) {
        if (songs.isEmpty()) {
            value = null
            return@produceState
        }
        val hit = HomeCache.albums?.takeIf { HomeCache.albumsSource === songs }
        if (hit != null) {
            value = hit
            return@produceState
        }
        val result = withContext(Dispatchers.Default) { computeAlbums(songs) }
        HomeCache.albumsSource = songs
        HomeCache.albums = result
        value = result
    }
    return state
}

@Composable
private fun rememberArtists(songs: List<Song>): List<ArtistItem>? {
    val cached = HomeCache.artists?.takeIf { HomeCache.artistsSource === songs }

    val state by produceState<List<ArtistItem>?>(cached, songs) {
        if (songs.isEmpty()) {
            value = null
            return@produceState
        }
        val hit = HomeCache.artists?.takeIf { HomeCache.artistsSource === songs }
        if (hit != null) {
            value = hit
            return@produceState
        }
        val result = withContext(Dispatchers.Default) { computeArtists(songs) }
        HomeCache.artistsSource = songs
        HomeCache.artists = result
        value = result
    }
    return state
}
