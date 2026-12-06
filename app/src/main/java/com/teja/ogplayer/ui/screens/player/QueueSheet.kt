package com.teja.ogplayer.ui.screens.player

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.components.rememberSongMetadata
import com.teja.ogplayer.ui.screens.songs.SearchField
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

@Composable
fun SongArt(song: Song?, modifier: Modifier, corner: Dp = 10.dp) {
    val metadata = rememberSongMetadata(song)
    val image = remember(metadata.artwork) {
        metadata.artwork?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier.clip(RoundedCornerShape(corner)).background(com.teja.ogplayer.ui.theme.OGColors.deep),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Default.MusicNote, null, tint = SecondaryText, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun QueueSheet(
    manager: MusicPlayerManager,
    allSongs: List<Song>,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    val version = manager.queueVersion.value
    val current = manager.currentSong.value
    val nextQ = remember(version) { manager.upNextQueue() }
    val upcoming = remember(version, current?.id) { manager.upcomingFromList() }

    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var showPicker by remember { mutableStateOf(false) }

    BackHandler(enabled = selectMode) {
        selectMode = false
        selected = emptySet()
    }
    BackHandler(enabled = showPicker) { showPicker = false }

    fun toggle(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun removeKeys(keys: Set<String>) {
        val idx = keys.filter { it.startsWith("n") }.map { it.substring(1).toInt() }.toSet()
        val ids = keys.filter { it.startsWith("u") }.map { it.substring(1).toLong() }.toSet()
        manager.removeUpNextAt(idx)
        manager.removeFromActiveList(ids)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OGBackground)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 18.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown, "Close", tint = OGRed,
                    modifier = Modifier.size(34.dp).clickable { onClose() }
                )
                Spacer(Modifier.width(8.dp))
                Text("Queue", fontFamily = HeadingFont, fontSize = 22.sp, color = OGRed)
                Spacer(Modifier.weight(1f))

                Icon(
                    Icons.Default.PlaylistAdd, "Add songs", tint = OGRed,
                    modifier = Modifier.size(28.dp).clickable { showPicker = true }
                )
                Spacer(Modifier.width(18.dp))
                Text(
                    text = if (selectMode) "Done" else "Select",
                    fontFamily = SongFont, fontSize = 14.sp, color = OGRed,
                    modifier = Modifier.clickable {
                        selectMode = !selectMode
                        selected = emptySet()
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 120.dp)
            ) {
                if (current != null) {
                    item(key = "now_h") { Label("Playing now") }
                    item(key = "now") {
                        QueueRow(current, false, false, true, {}, {})
                    }
                }

                item(key = "n_h") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Label("Next in queue") }
                        if (nextQ.isNotEmpty()) {
                            Text(
                                "Clear", fontFamily = SongFont, fontSize = 13.sp, color = OGRed,
                                modifier = Modifier.clickable {
                                    manager.removeUpNextAt(nextQ.indices.toSet())
                                }
                            )
                        }
                    }
                }

                if (nextQ.isEmpty()) {
                    item(key = "n_empty") {
                        Text(
                            "Nothing queued", fontFamily = SongFont, fontSize = 12.sp,
                            color = SecondaryText, modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                itemsIndexed(nextQ, key = { i, _ -> "n$i" }) { i, song ->
                    val key = "n$i"
                    QueueRow(
                        song, selectMode, key in selected, false,
                        onClick = {
                            if (selectMode) toggle(key)
                            else {
                                manager.removeUpNextAt(setOf(i))
                                manager.playSong(song)
                            }
                        },
                        onRemove = { removeKeys(setOf(key)) }
                    )
                }

                item(key = "u_h") { Label("Playing next from list") }

                items(upcoming, key = { "u${it.id}" }) { song ->
                    val key = "u${song.id}"
                    QueueRow(
                        song, selectMode, key in selected, false,
                        onClick = {
                            if (selectMode) toggle(key) else manager.playSong(song)
                        },
                        onRemove = { removeKeys(setOf(key)) }
                    )
                }
            }

            if (selectMode) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .width(220.dp)
                            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 10.dp, 24.dp)
                            .background(OGBackground, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(enabled = selected.isNotEmpty()) {
                                removeKeys(selected)
                                selected = emptySet()
                                selectMode = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Remove (${selected.size})",
                            fontFamily = HeadingFont, fontSize = 14.sp,
                            color = if (selected.isEmpty()) SecondaryText else OGRed
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPicker,
            modifier = Modifier.zIndex(2f),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            SongPicker(
                allSongs = allSongs,
                onClose = { showPicker = false },
                onAdd = { songs ->
                    manager.addSongsToQueue(songs)
                    Toast.makeText(context, "+${songs.size} added to queue", Toast.LENGTH_SHORT).show()
                    showPicker = false
                }
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text, fontFamily = HeadingFont, fontSize = 14.sp, color = SecondaryText,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
    )
}

@Composable
private fun QueueRow(
    song: Song,
    selectMode: Boolean,
    checked: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
            .neoShadow(
                if (active) OGRed else OGShadowDark,
                if (active) Color.Transparent else OGShadowLight,
                if (active) 0.dp else 4.dp,
                if (active) 5.dp else 10.dp,
                14.dp
            )
            .background(OGBackground, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectMode) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onClick() },
                colors = CheckboxDefaults.colors(
                    checkedColor = OGRed, uncheckedColor = SecondaryText, checkmarkColor = Color.Black
                )
            )
        }

        SongArt(song, Modifier.size(44.dp), 10.dp)
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title, fontFamily = SongFont, fontSize = 14.sp,
                color = if (active) OGRed else PrimaryText,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist.ifBlank { "Unknown Artist" }, fontFamily = HeadingFont, fontSize = 11.sp,
                color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }

        if (!selectMode && !active) {
            Icon(
                Icons.Default.RemoveCircleOutline, "Remove", tint = OGRed,
                modifier = Modifier.size(24.dp).clickable { onRemove() }
            )
        }
    }
}

@Composable
private fun SongPicker(
    allSongs: List<Song>,
    onClose: () -> Unit,
    onAdd: (List<Song>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(setOf<Long>()) }

    val filtered = remember(allSongs, query) {
        if (query.isBlank()) allSongs
        else allSongs.filter {
            it.title.contains(query, true) || it.artist.contains(query, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OGBackground)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.KeyboardArrowDown, "Close", tint = OGRed,
                modifier = Modifier.size(34.dp).clickable { onClose() }
            )
            Spacer(Modifier.width(6.dp))
            SearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = "Search Songs"
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Add (${picked.size})", fontFamily = HeadingFont, fontSize = 14.sp,
                color = if (picked.isEmpty()) SecondaryText else OGRed,
                modifier = Modifier.clickable(enabled = picked.isNotEmpty()) {
                    val byId = allSongs.associateBy { it.id }
                    onAdd(picked.mapNotNull { byId[it] })
                }
            )
        }

        LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 40.dp)) {
            items(filtered, key = { it.id }) { song ->
                val on = song.id in picked
                val toggle = { picked = if (on) picked - song.id else picked + song.id }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable { toggle() }
                        .background(OGBackground, RoundedCornerShape(14.dp))
                        .border(1.dp, if (on) OGRed else com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = on,
                        onCheckedChange = { toggle() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = OGRed, uncheckedColor = SecondaryText, checkmarkColor = Color.Black
                        )
                    )
                    SongArt(song, Modifier.size(40.dp), 9.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, fontFamily = SongFont, fontSize = 14.sp, color = PrimaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist.ifBlank { "Unknown Artist" }, fontFamily = HeadingFont, fontSize = 11.sp, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}