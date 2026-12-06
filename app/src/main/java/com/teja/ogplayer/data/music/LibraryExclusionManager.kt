package com.teja.ogplayer.data.music

import android.content.Context

class LibraryExclusionManager(
    context: Context
) {

    private val preferences =
        context.getSharedPreferences(
            "og_player_library_preferences",
            Context.MODE_PRIVATE
        )

    fun getExcludedSongIds(): Set<Long> {
        return preferences
            .getStringSet(
                "excluded_song_ids",
                emptySet()
            )
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun excludeSongs(songIds: Set<Long>) {

        if (songIds.isEmpty()) return

        val currentIds =
            getExcludedSongIds()
                .toMutableSet()

        currentIds.addAll(songIds)

        preferences.edit()
            .putStringSet(
                "excluded_song_ids",
                currentIds.map { it.toString() }.toSet()
            )
            .apply()
    }

    fun restoreSong(songId: Long) {

        val currentIds =
            getExcludedSongIds()
                .toMutableSet()

        currentIds.remove(songId)

        preferences.edit()
            .putStringSet(
                "excluded_song_ids",
                currentIds.map { it.toString() }.toSet()
            )
            .apply()
    }

    fun isExcluded(songId: Long): Boolean {
        return songId in getExcludedSongIds()
    }
}