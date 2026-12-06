package com.teja.ogplayer.data.music

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val fileName: String,
    val albumId: Long,
    val duration: Long,
    val contentUri: Uri,
    val mimeType: String?,
    val bitDepth: Int?,
    val sampleRate: Int?
)