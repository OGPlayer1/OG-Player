package com.teja.ogplayer.data.music

import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Maps each song ID to its full file path. The query is repeated only when the song list changes.
object FolderIndex {

    private var source: List<Song>? = null
    private var cached: Map<Long, String>? = null

    suspend fun paths(context: Context, songs: List<Song>): Map<Long, String> =
        withContext(Dispatchers.IO) {
            val hit = cached
            if (source === songs && hit != null) return@withContext hit

            val map = HashMap<Long, String>()

            runCatching {
                context.applicationContext.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.DATA
                    ),
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                    null,
                    null
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    while (cursor.moveToNext()) {
                        val path = cursor.getString(dataCol) ?: continue
                        map[cursor.getLong(idCol)] = path
                    }
                }
            }

            source = songs
            cached = map
            map
        }
}