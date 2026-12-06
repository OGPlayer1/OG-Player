package com.teja.ogplayer.ui.screens.player

import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.teja.ogplayer.data.music.LyricLine
import com.teja.ogplayer.data.music.Lyrics
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.delay

import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory


import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.produceState
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalConfiguration
import com.teja.ogplayer.data.settings.AppSettings
import com.teja.ogplayer.ui.theme.OGColors

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

// ───────── Bottom action row (lyrics | pipeline | queue) ─────────

@Composable
fun BottomActionRow(

    lyricsActive: Boolean,
    hasLyrics: Boolean,
    onLyrics: () -> Unit,
    onPipeline: () -> Unit,
    onQueue: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionIcon(
            icon = Icons.Default.FormatQuote,
            tint = when {
                lyricsActive -> OGRed
                hasLyrics -> PrimaryText
                else -> Color(0xFF4A4D55)
            },
            onClick = onLyrics
        )

        Box(
            modifier = Modifier
                .width(110.dp)
                .height(46.dp)
                .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 10.dp, 23.dp)
                .background(OGBackground, RoundedCornerShape(23.dp))
                .clip(RoundedCornerShape(23.dp))
                .clickable(onClick = onPipeline),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.GraphicEq, "Audio pipeline", tint = PrimaryText, modifier = Modifier.size(22.dp))
        }

        ActionIcon(icon = Icons.Default.QueueMusic, tint = PrimaryText, onClick = onQueue)
    }
}

@Composable
private fun ActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 10.dp, 14.dp)
            .background(OGBackground, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

// ───────── Song info ─────────

@Composable
fun PipelineDialog(
    song: Song?,
    bits: Int?,
    rate: Int?,
    info: MusicPlayerManager.AudioInfo,
    onDismiss: () -> Unit
) {


    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val outRate = remember {
        audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
    }

    fun khz(v: Int) = (v / 1000f).toString().removeSuffix(".0") + " kHz"

    val pcm = if ((bits ?: 16) > 16) "Float32" else "16-bit PCM"
    val resampled = rate != null && outRate != null && rate != outRate
    val channels = when (info.channels) {
        1 -> "Mono"; 2 -> "Stereo"; null -> "-"; else -> "${info.channels} ch"
    }

    val bitrateKbps by produceState<Int?>(null, song?.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val r = MediaMetadataRetriever()
                r.setDataSource(context, song!!.contentUri)
                val b = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                r.release()
                b?.div(1000)
            }.getOrNull()
        }
    }

    val pcmRate = if (rate != null && bits != null && info.channels != null)
        rate * bits * info.channels / 1000 else null

    val out = remember {
        val devs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        devs.firstOrNull { it.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE &&
                it.type != AudioDeviceInfo.TYPE_TELEPHONY &&
                it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER } ?: devs.firstOrNull()
    }
    val route = when (out?.type) {
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "WIRED"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BLUETOOTH"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB"
        else -> "PHONE"
    }

    val framesPerBuffer = remember {
        audio.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()
    }
    val bufferMs = if (framesPerBuffer != null && outRate != null && outRate > 0)
        (framesPerBuffer * 1000f / outRate).toInt() else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.8f).dp)
                .background(OGBackground, RoundedCornerShape(24.dp))
                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(24.dp))
                .padding(vertical = 20.dp)
        ) {
            Text(
                "Audio Pipeline", fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                "Live signal path, decoder to output", fontFamily = SongFont,
                fontSize = 12.sp, color = SecondaryText,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .drawBehind {
                        drawLine(
                            com.teja.ogplayer.ui.theme.OGColors.border,
                            androidx.compose.ui.geometry.Offset(18.dp.toPx(), 0f),
                            androidx.compose.ui.geometry.Offset(18.dp.toPx(), size.height),
                            1.dp.toPx()
                        )
                    }
            ) {


                PipeSection(
                    icon = Icons.Default.InsertDriveFile, title = "TRACK INFO",
                    rows = listOf(
                        "Source" to "Local Storage",
                        "Format" to (song?.let { formatOf(it).label } ?: "-"),
                        "Bit Depth" to (bits?.let { "$it-bit" } ?: "-"),
                        "Sample Rate" to (rate?.let { khz(it) } ?: "-"),
                        "Bitrate" to (bitrateKbps?.let { "$it kbps" } ?: "-"),
                        "PCM Data Rate" to (pcmRate?.let { "$it kbps" } ?: "-"),
                        "Channels" to channels
                    )
                )

                PipeSection(
                    icon = Icons.Default.Memory, title = "DECODER",
                    rows = listOf("Decoder Name" to (info.decoder ?: "-"), "Format" to pcm)
                )

                PipeSection(
                    icon = Icons.Default.Tune, title = "RESAMPLER",
                    rows = listOf(
                        "I/O Rate" to "${rate?.let { khz(it) } ?: "-"} → ${outRate?.let { khz(it) } ?: "-"}",
                        "Type" to if (resampled) "System resampler" else "None",
                        "Quality" to if (resampled) "System default" else "Passthrough"
                    )
                )

                PipeSection(
                    icon = Icons.Default.GraphicEq, title = "DSP",
                    rows = listOf(
                        "PCM Format" to pcm,
                        "Sample Rate" to (outRate?.let { khz(it) } ?: "-"),
                        "Gain" to "Off",
                        "EQ Preset" to "Flat",
                        "Buffer" to (framesPerBuffer?.let { "$it frames" + (bufferMs?.let { ms -> " (${ms}ms)" } ?: "") } ?: "-"),
                        "Output API" to "AudioTrack",
                        "Bit-exact" to if (resampled) "No: resampled" else "Yes"
                    )
                )

                PipeSection(
                    icon = Icons.Default.VolumeUp, title = "OUTPUT DEVICE",
                    rows = listOf(
                        "Device Name" to (out?.productName?.toString() ?: android.os.Build.MODEL),
                        "Route" to route,
                        "Transport" to "AudioTrack",
                        "AudioTrack" to "$pcm / ${rate?.let { khz(it) } ?: "-"}",
                        "System" to "AudioFlinger Mixer ${outRate?.let { khz(it) } ?: "-"}"
                    )
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Done", fontFamily = HeadingFont, fontSize = 16.sp, color = OGRed,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable { onDismiss() }
                    .padding(horizontal = 30.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PipeSection(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    title: String = "",
    rows: List<Pair<String, String>>
) {
    Row(modifier = Modifier.padding(vertical = 10.dp)) {
        Box(modifier = Modifier.width(36.dp), contentAlignment = Alignment.TopCenter) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(OGBackground, CircleShape)
                        .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = OGRed, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        Column {
            if (title.isNotEmpty()) {
                Text(title, fontFamily = HeadingFont, fontSize = 11.sp, color = SecondaryText)
                Spacer(Modifier.height(6.dp))
            }
            rows.forEach { (label, value) ->
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = PrimaryText, fontFamily = SongFont)) {
                            append("$label: ")
                        }
                        withStyle(SpanStyle(color = SecondaryText, fontFamily = HeadingFont)) {
                            append(value)
                        }
                    },
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

// ───────── Lyrics screen ─────────

@Composable
fun LyricsView(
    manager: MusicPlayerManager,
    lyrics: Lyrics,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onMenu: () -> Unit,
    onClose: () -> Unit,
    onPipeline: () -> Unit,
    onQueue: () -> Unit
) {
    val song by manager.currentSong
    val position by manager.currentPosition

    val currentIdx = if (lyrics.synced) lyrics.lines.indexOfLast { it.timeMs <= position + AppSettings.lyricsOffsetMs } else -1

    val listState = rememberLazyListState()
    var controlsVisible by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(controlsVisible, tick) {
        if (controlsVisible) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Hide when scrolling down and show when scrolling up.
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): Offset {
                if (available.y < -6f) controlsVisible = false
                else if (available.y > 6f) {
                    controlsVisible = true
                    tick++
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(currentIdx) {
        if (lyrics.synced && currentIdx >= 0 && !listState.isScrollInProgress) {
            val h = listState.layoutInfo.viewportSize.height
            listState.animateScrollToItem(currentIdx, -(h / 3))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(OGBackground)) {

        // Full-screen lyrics list
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                    tick++
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().nestedScroll(connection),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 110.dp, bottom = 300.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(lyrics.lines) { i, line ->
                    LyricRow(
                        line = line,
                        synced = lyrics.synced,
                        current = i == currentIdx,
                        onClick = {
                            if (lyrics.synced) manager.seekTo(line.timeMs)
                            controlsVisible = true
                            tick++
                        }
                    )
                }
            }
        }

        // Header
        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OGBackground)
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
                    .padding(start = 14.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown, "Close", tint = OGRed,
                    modifier = Modifier.size(34.dp).clickable { onClose() }
                )
                Spacer(Modifier.width(8.dp))
                SongArt(song, Modifier.size(48.dp), 10.dp)
                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song?.title ?: "", fontFamily = HeadingFont, fontSize = 15.sp,
                        color = OGRed, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song?.artist.orEmpty(), fontFamily = SongFont, fontSize = 12.sp,
                        color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    "Favorite", tint = if (isFavorite) OGRed else SecondaryText,
                    modifier = Modifier.size(24.dp).clickable { onFavorite() }
                )
                Spacer(Modifier.width(14.dp))
                Icon(
                    Icons.Default.MoreVert, "More", tint = OGRed,
                    modifier = Modifier.size(24.dp).clickable { onMenu() }
                )
            }
        }

        // Bottom controls
        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .background(OGBackground)
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}
            ) {

                PlayerControlsBlock(manager)
                BottomActionRow(
                    lyricsActive = true,
                    hasLyrics = true,
                    onLyrics = onClose,
                    onPipeline = onPipeline,
                    onQueue = onQueue
                )
            }
        }
    }
}

@Composable
fun SongInfoDialog(song: Song, path: String?, onDismiss: () -> Unit) {
    val fmt = remember(song.id) { formatOf(song) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(OGBackground, RoundedCornerShape(24.dp))
                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Text("Song info", fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed)
            Spacer(Modifier.height(14.dp))

            InfoLine("Title", song.title)
            InfoLine("Artist", song.artist.ifBlank { "Unknown" })
            InfoLine("Album", song.album.ifBlank { "Unknown" })
            InfoLine("Format", fmt.label + if (fmt.lossless) " (lossless)" else " (lossy)")
            InfoLine("Bit depth", song.bitDepth?.takeIf { it > 0 }?.let { "$it-bit" } ?: "-")
            InfoLine("Sample rate", song.sampleRate?.takeIf { it > 0 }?.let { "${it / 1000f} kHz" } ?: "-")
            InfoLine("Duration", formatTime(song.duration))
            InfoLine("File", song.fileName)
            if (path != null) InfoLine("Path", path)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, fontFamily = HeadingFont, fontSize = 10.sp, color = SecondaryText)
        Text(value, fontFamily = SongFont, fontSize = 13.sp, color = PrimaryText, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LyricRow(line: LyricLine, synced: Boolean, current: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = when {
            !synced -> OGColors.primaryText
            current -> if (OGColors.dark) Color.White else Color(0xFFFF0000)
            else -> if (OGColors.dark) Color(0xFF6B6E76) else Color(0xFF9AA0AC)
        },
        label = "lyric"
    )

    Text(
        text = line.text.ifBlank { "♪" },
        color = color,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    )
}

