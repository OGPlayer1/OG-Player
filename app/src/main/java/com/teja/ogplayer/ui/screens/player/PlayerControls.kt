package com.teja.ogplayer.ui.screens.player

import android.media.AudioManager
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.albums.NeoCircleButton
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.material.icons.filled.Shuffle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import kotlin.math.abs

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

internal data class FormatInfo(val label: String, val lossless: Boolean)

internal fun formatOf(song: Song): FormatInfo {
    val ext = song.fileName.substringAfterLast('.', "").lowercase()
    val mime = song.mimeType?.lowercase().orEmpty()

    return when {
        ext == "flac" || mime.contains("flac") -> FormatInfo("FLAC", true)
        ext == "wav" || mime.contains("wav") -> FormatInfo("WAV", true)
        ext == "alac" -> FormatInfo("ALAC", true)
        ext == "opus" || mime.contains("opus") -> FormatInfo("OPUS", false)
        ext == "ogg" || mime.contains("ogg") -> FormatInfo("OGG", false)
        ext == "aac" || mime.contains("aac") -> FormatInfo("AAC", false)
        ext == "m4a" || mime.contains("mp4") -> FormatInfo("M4A", false)
        ext == "mp3" || mime.contains("mpeg") -> FormatInfo("MP3", false)
        else -> FormatInfo(ext.uppercase().ifBlank { "AUDIO" }, false)
    }
}

internal fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun PlayerControlsBlock(
    manager: MusicPlayerManager,
    modifier: Modifier = Modifier
) {
    val appContext = LocalContext.current.applicationContext

    val song by manager.currentSong
    val isPlaying by manager.isPlaying
    val position by manager.currentPosition
    val duration by manager.duration

    val metadata = rememberSongMetadata(song)

    val total = if (duration > 0L) duration else (song?.duration ?: 0L)
    val progress = if (total > 0L) (position.toFloat() / total).coerceIn(0f, 1f) else 0f

    val version = manager.queueVersion.value
    val canNext = remember(song?.id, isPlaying, version) { manager.canPlayNext() }

    val fmt = remember(song?.id) { song?.let { formatOf(it) } }
    val bits = metadata.bitDepth ?: song?.bitDepth
    val rate = metadata.sampleRate ?: song?.sampleRate
    val hiRes = fmt?.lossless == true && ((rate ?: 0) > 48000 || (bits ?: 0) > 16)

    // Volume
    val audio = remember { appContext.getSystemService(AudioManager::class.java) }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var lastTouch by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(600L)
            if (System.currentTimeMillis() - lastTouch > 900L) {
                volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
            }
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {

        KatanaSnakeBar(
            progress = progress,
            playing = isPlaying,
            enabled = song != null && total > 0L,
            onSeekFinished = { f -> manager.seekTo((f * total).toLong()) },
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatTime(position), fontFamily = HeadingFont, fontSize = 11.sp, color = OGRed)

            Spacer(Modifier.weight(1f))

            if (fmt?.lossless == true) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = OGRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                ShimmerText(if (hiRes) "Hi-Res Lossless" else "Lossless", isPlaying)
            }

            Spacer(Modifier.weight(1f))

            Text(formatTime(total), fontFamily = HeadingFont, fontSize = 11.sp, color = SecondaryText)
        }

        Spacer(Modifier.height(26.dp))

        val shuffleOn by manager.shuffleOn
        val repeatMode by manager.repeatMode

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoCircleButton(
                icon = Icons.Default.Shuffle,
                tint = if (shuffleOn) OGRed else SecondaryText,
                active = shuffleOn,
                size = 46.dp, iconSize = 22.dp,
                contentDescription = "Shuffle",
                onClick = { manager.toggleShuffle() }
            )
            NeoCircleButton(
                icon = Icons.Default.SkipPrevious,
                tint = PrimaryText,
                size = 58.dp, iconSize = 28.dp,
                contentDescription = "Previous",
                onClick = { manager.playPrevious() }
            )
            NeoCircleButton(
                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                tint = OGRed,
                active = true,
                size = 76.dp, iconSize = 38.dp,
                contentDescription = "Play / Pause",
                onClick = {
                    if (isPlaying) manager.pause()
                    else if (song != null) manager.resume()
                }
            )
            NeoCircleButton(
                icon = Icons.Default.SkipNext,
                tint = if (canNext) PrimaryText else Color(0xFF4A4D55),
                size = 58.dp, iconSize = 28.dp,
                contentDescription = "Next",
                onClick = { if (canNext) manager.playNext() }
            )
            NeoCircleButton(
                icon = if (repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                tint = if (repeatMode == 0) SecondaryText else OGRed,
                active = repeatMode != 0,
                size = 46.dp, iconSize = 22.dp,
                contentDescription = "Repeat",
                onClick = { manager.cycleRepeat() }
            )
        }

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.VolumeDown, null, tint = SecondaryText, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))

            VolumeSlider(
                value = volume,
                modifier = Modifier.weight(1f),
                onChange = { v ->
                    volume = v
                    lastTouch = System.currentTimeMillis()
                    audio.setStreamVolume(
                        AudioManager.STREAM_MUSIC, (v * maxVolume).roundToInt(), 0
                    )
                }
            )

            Spacer(Modifier.width(10.dp))
            Icon(Icons.Default.VolumeUp, null, tint = SecondaryText, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun VolumeSlider(
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val change = rememberUpdatedState(onChange)

    androidx.compose.foundation.Canvas(
        modifier = modifier
            .height(30.dp)
            .pointerInput(Unit) {
                detectTapGestures { change.value((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, _ ->
                    change.value((c.position.x / size.width).coerceIn(0f, 1f))
                    c.consume()
                }
            }
    ) {
        val th = 8.dp.toPx()
        val cy = size.height / 2f
        val r = CornerRadius(th / 2f)
        val top = Offset(0f, cy - th / 2f)

        drawRoundRect(com.teja.ogplayer.ui.theme.OGColors.inset, top, Size(size.width, th), r)
        drawRoundRect(com.teja.ogplayer.ui.theme.OGColors.border, top, Size(size.width, th), r, style = Stroke(1.dp.toPx()))
        drawRoundRect(OGRed, top, Size(size.width * value, th), r)

        val tx = (size.width * value).coerceIn(11.dp.toPx(), size.width - 11.dp.toPx())
        drawCircle(OGShadowDark, 12.dp.toPx(), Offset(tx + 1.5.dp.toPx(), cy + 1.5.dp.toPx()))
        drawCircle(OGBackground, 10.dp.toPx(), Offset(tx, cy))
        drawCircle(OGRed, 10.dp.toPx(), Offset(tx, cy), style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun ShimmerText(text: String, playing: Boolean) {
    val words = text.split(" ")
    val t by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_t"
    )
    val pos = t * (words.size + 1.5f) - 0.5f

    Text(
        text = buildAnnotatedString {
            words.forEachIndexed { i, w ->
                val k = if (playing) (1f - abs(pos - i)).coerceIn(0f, 1f) else 0f
                withStyle(SpanStyle(color = lerp(SecondaryText, OGRed, k))) { append(w) }
                if (i < words.lastIndex) append(" ")
            }
        },
        fontFamily = SongFont,
        fontSize = 11.sp
    )
}