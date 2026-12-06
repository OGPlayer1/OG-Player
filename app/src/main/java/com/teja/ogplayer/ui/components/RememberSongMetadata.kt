package com.teja.ogplayer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.data.music.SongMetadata
import com.teja.ogplayer.data.music.SongMetadataLoader

@Composable
fun rememberSongMetadata(song: Song?): SongMetadata {
    val context = LocalContext.current.applicationContext

    // Memory cache hit => artwork is there on the very first frame.
    var metadata by remember(song?.id) {
        mutableStateOf(
            song?.let { SongMetadataLoader.peek(it) } ?: SongMetadata()
        )
    }

    LaunchedEffect(song?.id) {
        if (song != null && metadata.artwork == null) {
            metadata = SongMetadataLoader.load(context, song)
        }
    }

    return metadata
}