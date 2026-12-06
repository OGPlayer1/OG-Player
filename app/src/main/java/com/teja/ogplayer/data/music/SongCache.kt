package com.teja.ogplayer.data.music

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SongCache {

    private const val FILE_NAME = "songs_cache.json"

    fun read(context: Context): List<Song> {
        return runCatching {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (!file.isFile) return emptyList()

            val array = JSONArray(file.readText())

            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)

                    add(
                        Song(
                            id = o.getLong("id"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            album = o.optString("album"),
                            fileName = o.optString("fileName"),
                            albumId = o.optLong("albumId", -1L),
                            duration = o.optLong("duration", 0L),
                            contentUri = Uri.parse(o.getString("uri")),
                            mimeType = if (o.isNull("mime")) null else o.getString("mime"),
                            bitDepth = o.optInt("bitDepth", -1).takeIf { it > 0 },
                            sampleRate = o.optInt("sampleRate", -1).takeIf { it > 0 }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun write(context: Context, songs: List<Song>) {
        runCatching {
            val dir = context.applicationContext.filesDir
            val file = File(dir, FILE_NAME)
            val temp = File(dir, "$FILE_NAME.tmp")

            val array = JSONArray()
            songs.forEach { song ->
                array.put(
                    JSONObject().apply {
                        put("id", song.id)
                        put("title", song.title)
                        put("artist", song.artist)
                        put("album", song.album)
                        put("fileName", song.fileName)
                        put("albumId", song.albumId)
                        put("duration", song.duration)
                        put("uri", song.contentUri.toString())
                        put("mime", song.mimeType ?: JSONObject.NULL)
                        put("bitDepth", song.bitDepth ?: -1)
                        put("sampleRate", song.sampleRate ?: -1)
                    }
                )
            }

            temp.writeText(array.toString())
            temp.renameTo(file)
        }
    }
}