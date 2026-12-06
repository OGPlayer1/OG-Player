package com.teja.ogplayer.data.music

data class DuplicateFile(
    val song: Song,
    val sizeBytes: Long
)

data class DuplicateGroup(
    val fileName: String,
    val files: List<DuplicateFile>
)