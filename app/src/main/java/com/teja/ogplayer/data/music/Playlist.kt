package com.teja.ogplayer.data.music

data class Playlist(
    val id: Long,
    val name: String,
    val songIds: List<Long>
)