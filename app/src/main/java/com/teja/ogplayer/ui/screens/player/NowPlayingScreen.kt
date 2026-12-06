package com.teja.ogplayer.ui.screens.player

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.teja.ogplayer.data.music.AlbumArtLoader
import com.teja.ogplayer.data.music.FolderIndex
import com.teja.ogplayer.data.music.LyricsLoader
import com.teja.ogplayer.data.music.Lyrics
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.data.settings.AppSettings
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.songs.AllSongsViewModel
import com.teja.ogplayer.ui.screens.songs.CreatePlaylistDialog
import com.teja.ogplayer.ui.screens.songs.MoreMenuItem
import com.teja.ogplayer.ui.screens.songs.PlaylistSelectionDialog
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.launch
import kotlin.math.acos

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun NowPlayingScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    viewModel: AllSongsViewModel = viewModel(),
    onBack: () -> Unit = {},
    onHomeClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val song by musicPlayerManager.currentSong
    val isPlaying by musicPlayerManager.isPlaying
    val position by musicPlayerManager.currentPosition

    val songs by viewModel.songs.collectAsState()
    val favoriteSongIds by viewModel.favoriteSongIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    val metadata = rememberSongMetadata(song)
    val artImage = rememberLargeArt(song)

    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showPipeline by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    // Close the topmost overlay first when the Back gesture is triggered.
    BackHandler(enabled = showLyrics) { showLyrics = false }
    BackHandler(enabled = showQueue) { showQueue = false }
    BackHandler(enabled = showMenu) { showMenu = false }

    val path by produceState<String?>(null, song?.id, songs) {
        val s = song
        value = if (s == null || songs.isEmpty()) null
        else FolderIndex.paths(appContext, songs)[s.id]
    }

    val lyrics by produceState(Lyrics.EMPTY, song?.id, path, AppSettings.lyricsVersion) {
        value = Lyrics.EMPTY
        val s = song
        if (s != null) value = LyricsLoader.load(appContext, s, path)
    }

    val isFavorite = song?.id?.let { it in favoriteSongIds } == true

    fun toggleFavorite() {
        song?.let {
            val added = viewModel.toggleFavorite(it.id)
            Toast.makeText(
                context,
                if (added) "Song added to Favorites" else "Song removed from Favorites",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Preview line (current lyric)
    val currentIdx = if (lyrics.synced) lyrics.lines.indexOfLast { it.timeMs <= position + AppSettings.lyricsOffsetMs } else -1
    val previewText: String? = when {
        lyrics.isEmpty -> null
        lyrics.synced -> lyrics.lines.getOrNull(currentIdx)?.text?.ifBlank { "♪" } ?: "♪"
        else -> lyrics.lines.first().text
    }

    // ───── Disc ─────
    val discSize = minOf(LocalConfiguration.current.screenWidthDp * 0.74f, 310f).dp
    val discPx = with(density) { discSize.toPx() }

    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                rotation.animateTo(rotation.value + 360f, tween(14000, easing = LinearEasing))
                rotation.snapTo(rotation.value % 360f)
            }
        }
    }

    val armLen = discPx * 0.55f
    val pivotYpx = with(density) { 26.dp.toPx() }
    val centerYpx = with(density) { 72.dp.toPx() } + discPx / 2f
    val pivotToCenter = centerYpx - pivotYpx

    fun swingTo(radius: Float): Float {
        val c = ((armLen * armLen + pivotToCenter * pivotToCenter - radius * radius) /
                (2f * armLen * pivotToCenter)).coerceIn(-1f, 1f)
        return -Math.toDegrees(acos(c.toDouble())).toFloat()
    }

    val playAngle = remember(discPx) { swingTo(discPx / 2f * 0.82f) }   // vinyl ring
    val pauseAngle = remember(discPx) { swingTo(discPx / 2f * 1.22f) }  // outside disc

    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) playAngle else pauseAngle,
        animationSpec = tween(700),
        label = "tonearm"
    )

    // ───── Swipe ─────
    val swipeOffset = remember { Animatable(0f) }
    val onNext = rememberUpdatedState { musicPlayerManager.playNext() }
    val onPrev = rememberUpdatedState { musicPlayerManager.playPrevious() }
    val canNext = remember(song?.id, isPlaying, musicPlayerManager.queueVersion.value) {
        musicPlayerManager.canPlayNext()
    }
    val canNextState = rememberUpdatedState(canNext)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OGBackground)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 130.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Top bar
            Box(
                modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown, "Close", tint = OGRed,
                    modifier = Modifier.align(Alignment.CenterStart).size(34.dp).clickable { onBack() }
                )
                Text("NOW PLAYING", fontFamily = HeadingFont, fontSize = 13.sp, color = SecondaryText)
            }

            // CD + tonearm
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(discSize + 72.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                scope.launch { swipeOffset.snapTo(swipeOffset.value + dx) }
                            },
                            onDragEnd = {
                                val o = swipeOffset.value
                                val threshold = discPx * 0.2f
                                scope.launch {
                                    when {
                                        o < -threshold && canNextState.value -> {
                                            swipeOffset.animateTo(-discPx, tween(150))
                                            onNext.value()
                                            swipeOffset.snapTo(discPx)
                                            swipeOffset.animateTo(0f, tween(220))
                                        }

                                        o > threshold -> {
                                            swipeOffset.animateTo(discPx, tween(150))
                                            onPrev.value()
                                            swipeOffset.snapTo(-discPx)
                                            swipeOffset.animateTo(0f, tween(220))
                                        }

                                        else -> swipeOffset.animateTo(0f, spring())
                                    }
                                }
                            },
                            onDragCancel = { scope.launch { swipeOffset.animateTo(0f) } }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(discSize)
                        .graphicsLayer { translationX = swipeOffset.value }
                        .neoShadow(OGShadowDark, OGShadowLight, 6.dp, 18.dp, 20.dp, circular = true),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = rotation.value },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            drawCircle(Color(0xFF0B0C0F), r)
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0x00FFFFFF), Color(0x22FFFFFF),
                                        Color(0x00FFFFFF), Color(0x22FFFFFF), Color(0x00FFFFFF)
                                    )
                                ),
                                radius = r
                            )
                            for (i in 0..9) {
                                drawCircle(
                                    Color(0x14FFFFFF), r * (0.66f + i * 0.033f),
                                    style = Stroke(1.dp.toPx())
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.62f)
                                .clip(CircleShape)
                                .background(com.teja.ogplayer.ui.theme.OGColors.deep),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artImage != null) {
                                Image(
                                    bitmap = artImage,
                                    contentDescription = "Album art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(OGBackground)
                                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, CircleShape)
                        )
                    }
                }

                // Bent tonearm
                Canvas(Modifier.fillMaxSize()) {
                    val px = size.width / 2f
                    val py = 26.dp.toPx()

                    rotate(degrees = armAngle, pivot = Offset(px, py)) {
                        drawLine(Color.White, Offset(px, py), Offset(px, py + armLen), 5.dp.toPx(), StrokeCap.Round)
                        drawRoundRect(
                            Color.White,
                            Offset(px - 8.dp.toPx(), py + armLen - 4.dp.toPx()),
                            Size(16.dp.toPx(), 26.dp.toPx()),
                            CornerRadius(4.dp.toPx())
                        )
                        drawLine(
                            Color(0xFFCFCFD4),
                            Offset(px - 4.dp.toPx(), py + armLen + 9.dp.toPx()),
                            Offset(px + 4.dp.toPx(), py + armLen + 9.dp.toPx()),
                            2.dp.toPx(), StrokeCap.Round
                        )
                    }

                    drawCircle(com.teja.ogplayer.ui.theme.OGColors.shadowDark, 17.dp.toPx(), Offset(px, py))
                    drawCircle(Color.White, 11.dp.toPx(), Offset(px, py))
                    drawCircle(Color(0xFFCFCFD4), 5.dp.toPx(), Offset(px, py))
                }
            }

            Spacer(Modifier.height(44.dp))

            // Title + artist | favorite + 3 dots
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "Nothing playing",
                        fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song?.artist?.ifBlank { "Unknown Artist" } ?: "Choose a track",
                        fontFamily = SongFont, fontSize = 13.sp, color = SecondaryText,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    "Favorite",
                    tint = if (isFavorite) OGRed else SecondaryText,
                    modifier = Modifier.size(26.dp).clickable { toggleFavorite() }
                )
                Spacer(Modifier.width(16.dp))
                Icon(
                    Icons.Default.MoreVert, "More", tint = OGRed,
                    modifier = Modifier.size(26.dp).clickable { if (song != null) showMenu = true }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Current lyric line (smooth change) -> tap opens lyrics
            if (previewText != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showLyrics = true }
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = previewText,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            (slideInVertically(tween(350)) { it / 2 } + fadeIn(tween(350))) togetherWith
                                    (slideOutVertically(tween(250)) { -it / 2 } + fadeOut(tween(250)))
                        },
                        label = "lyric_preview"
                    ) { text ->
                        Text(
                            text = text, color = PrimaryText, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowRight, "Open lyrics", tint = SecondaryText)
                }
            } else {
                Spacer(Modifier.height(30.dp))
            }

            Spacer(Modifier.height(30.dp))

            PlayerControlsBlock(musicPlayerManager)

            BottomActionRow(
                lyricsActive = false,
                hasLyrics = !lyrics.isEmpty,
                onLyrics = {
                    if (lyrics.isEmpty) {
                        Toast.makeText(context, "No lyrics found", Toast.LENGTH_SHORT).show()
                    } else showLyrics = true
                },
                onPipeline = { showPipeline = true },
                onQueue = { showQueue = true }
            )
        }

        OGBottomPlayer(
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f),
            selectedItem = OGBottomNavItem.Playing,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick,
            onPlayingClick = {},
            showMiniPlayer = false
        )

        // ───── Lyrics overlay ─────
        AnimatedVisibility(
            visible = showLyrics,
            modifier = Modifier.zIndex(6f),
            enter = slideInVertically(tween(380)) { it / 3 } + fadeIn(tween(380)),
            exit = slideOutVertically(tween(300)) { it / 3 } + fadeOut(tween(300))
        ) {
            LyricsView(
                manager = musicPlayerManager,
                lyrics = lyrics,
                isFavorite = isFavorite,
                onFavorite = { toggleFavorite() },
                onMenu = { if (song != null) showMenu = true },
                onClose = { showLyrics = false },
                onPipeline = { showPipeline = true },
                onQueue = { showQueue = true }
            )
        }

        // ───── Queue overlay ─────
        AnimatedVisibility(
            visible = showQueue,
            modifier = Modifier.zIndex(7f),
            enter = slideInVertically(tween(350)) { it } + fadeIn(),
            exit = slideOutVertically(tween(280)) { it } + fadeOut()
        ) {
            QueueSheet(
                manager = musicPlayerManager,
                allSongs = songs,
                onClose = { showQueue = false }
            )
        }

        // ───── Song menu (tap anywhere outside to close) ─────
        if (showMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(8f)
                    .background(Color(0x99000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showMenu = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.width(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoreMenuItem(Icons.Default.PlaylistPlay, "Play next") {
                        song?.let { musicPlayerManager.addToPlayNext(it) }
                        Toast.makeText(context, "Playing next", Toast.LENGTH_SHORT).show()
                        showMenu = false
                    }
                    MoreMenuItem(Icons.Default.QueueMusic, "Add to queue") {
                        song?.let { musicPlayerManager.addToQueue(it) }
                        Toast.makeText(context, "Added to Queue", Toast.LENGTH_SHORT).show()
                        showMenu = false
                    }
                    MoreMenuItem(Icons.Default.PlaylistAdd, "Add to playlist") {
                        showMenu = false
                        showPlaylistDialog = true
                    }
                    MoreMenuItem(Icons.Default.Info, "Song info") {
                        showMenu = false
                        showInfo = true
                    }
                }
            }
        }

        // ───── Dialogs ─────
        if (showInfo && song != null) {
            SongInfoDialog(song!!, path) { showInfo = false }
        }

        if (showPipeline) {
            PipelineDialog(
                song = song,
                bits = metadata.bitDepth ?: song?.bitDepth,
                rate = metadata.sampleRate ?: song?.sampleRate,
                info = musicPlayerManager.audioInfo()
            ) { showPipeline = false }
        }

        if (showPlaylistDialog) {
            PlaylistSelectionDialog(
                playlists = playlists,
                onPlaylistSelected = { playlistId ->
                    val s = song
                    val playlist = playlists.firstOrNull { it.id == playlistId }
                    if (s != null && playlist != null) {
                        if (s.id in playlist.songIds) {
                            Toast.makeText(context, "Already in playlist", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.addSongToPlaylist(playlistId, s.id)
                            Toast.makeText(context, "Added to playlist", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showPlaylistDialog = false
                },
                onCreatePlaylist = {
                    showPlaylistDialog = false
                    showCreatePlaylist = true
                },
                onDismiss = { showPlaylistDialog = false }
            )
        }

        if (showCreatePlaylist) {
            CreatePlaylistDialog(
                onCreate = { name ->
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val s = song
                        val created = viewModel.createPlaylist(trimmed)
                        if (s != null) {
                            viewModel.addSongToPlaylist(created.id, s.id)
                            Toast.makeText(context, "Playlist created and song added", Toast.LENGTH_SHORT).show()
                        }
                        showCreatePlaylist = false
                    } else {
                        Toast.makeText(context, "Enter playlist name", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { showCreatePlaylist = false }
            )
        }
    }
}

@Composable
private fun rememberLargeArt(song: Song?): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val thumb = rememberSongMetadata(song).artwork

    var large by remember(song?.id) {
        mutableStateOf(song?.let { AlbumArtLoader.peek(it) })
    }

    LaunchedEffect(song?.id) {
        if (song != null && large == null) large = AlbumArtLoader.load(context, song)
    }

    val bitmap = large ?: thumb
    return remember(bitmap) { bitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }
}