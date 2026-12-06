package com.teja.ogplayer.data.music

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PlaylistRepository(
    context: Context
) {

    private val preferences =
        context.getSharedPreferences(
            "og_player_playlists",
            Context.MODE_PRIVATE
        )

    companion object {
        private const val PLAYLISTS_KEY = "playlists"
    }

    fun getPlaylists(): List<Playlist> {

        val json =
            preferences.getString(
                PLAYLISTS_KEY,
                null
            ) ?: return emptyList()

        return try {

            val jsonArray =
                JSONArray(json)

            buildList {

                for (i in 0 until jsonArray.length()) {

                    val playlistObject =
                        jsonArray.getJSONObject(i)

                    val songIdsArray =
                        playlistObject.getJSONArray("songIds")

                    val songIds =
                        buildList {

                            for (j in 0 until songIdsArray.length()) {
                                add(
                                    songIdsArray.getLong(j)
                                )
                            }
                        }

                    add(
                        Playlist(
                            id =
                                playlistObject.getLong("id"),
                            name =
                                playlistObject.getString("name"),
                            songIds =
                                songIds
                        )
                    )
                }
            }

        } catch (e: Exception) {
            emptyList()
        }
    }

    fun createPlaylist(
        name: String
    ): Playlist {

        val playlists =
            getPlaylists().toMutableList()

        val playlist =
            Playlist(
                id = System.currentTimeMillis(),
                name = name,
                songIds = emptyList()
            )

        playlists.add(playlist)

        savePlaylists(playlists)

        return playlist
    }

    fun addSongToPlaylist(
        playlistId: Long,
        songId: Long
    ) {

        val playlists =
            getPlaylists().toMutableList()

        val index =
            playlists.indexOfFirst {
                it.id == playlistId
            }

        if (index == -1) return

        val playlist =
            playlists[index]

        if (songId in playlist.songIds) return

        playlists[index] =
            playlist.copy(
                songIds =
                    playlist.songIds + songId
            )

        savePlaylists(playlists)
    }

    fun removeSongFromPlaylist(
        playlistId: Long,
        songId: Long
    ) {

        val playlists =
            getPlaylists().toMutableList()

        val index =
            playlists.indexOfFirst {
                it.id == playlistId
            }

        if (index == -1) return

        val playlist =
            playlists[index]

        playlists[index] =
            playlist.copy(
                songIds =
                    playlist.songIds.filter {
                        it != songId
                    }
            )

        savePlaylists(playlists)
    }

    fun renamePlaylist(
        playlistId: Long,
        newName: String
    ) {

        val playlists =
            getPlaylists().toMutableList()

        val index =
            playlists.indexOfFirst {
                it.id == playlistId
            }

        if (index == -1) return

        val playlist =
            playlists[index]

        playlists[index] =
            playlist.copy(
                name = newName
            )

        savePlaylists(playlists)
    }

    fun deletePlaylist(
        playlistId: Long
    ) {

        val playlists =
            getPlaylists()
                .filter {
                    it.id != playlistId
                }

        savePlaylists(playlists)
    }

    private fun savePlaylists(
        playlists: List<Playlist>
    ) {

        val jsonArray =
            JSONArray()

        playlists.forEach { playlist ->

            val songIdsArray =
                JSONArray()

            playlist.songIds.forEach { songId ->
                songIdsArray.put(songId)
            }

            val playlistObject =
                JSONObject().apply {

                    put(
                        "id",
                        playlist.id
                    )

                    put(
                        "name",
                        playlist.name
                    )

                    put(
                        "songIds",
                        songIdsArray
                    )
                }

            jsonArray.put(
                playlistObject
            )
        }

        preferences
            .edit()
            .putString(
                PLAYLISTS_KEY,
                jsonArray.toString()
            )
            .apply()
    }
}