package com.teja.ogplayer.ui.screens.songs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.teja.ogplayer.data.music.MusicRepository
import com.teja.ogplayer.data.music.Song
import com.teja.ogplayer.data.music.Playlist
import com.teja.ogplayer.data.music.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.teja.ogplayer.data.music.SongCache
import com.teja.ogplayer.data.music.SongMetadataLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.teja.ogplayer.data.music.LibraryStore

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class AllSongsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository =
        MusicRepository(
            context = application
        )

    private val playlistRepository =
        PlaylistRepository(
            context = application
        )

    private val preferences =
        application.getSharedPreferences(
            "og_player_preferences",
            Application.MODE_PRIVATE
        )

    private val _songs =
        MutableStateFlow<List<Song>>(LibraryStore.songs.value)

    val songs: StateFlow<List<Song>> =
        _songs.asStateFlow()

    private val _recentIds = MutableStateFlow(
        preferences.getString("recently_added_ids", "").orEmpty()
            .split(",")
            .mapNotNull { it.toLongOrNull() }
    )

    val recentlyAdded: StateFlow<List<Song>> =
        combine(_songs, _recentIds) { songs, ids ->
            if (songs.isEmpty() || ids.isEmpty()) {
                emptyList()
            } else {
                val byId = songs.associateBy { it.id }
                ids.mapNotNull { byId[it] }.take(18)
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _isLoading =
        MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    private val _error =
        MutableStateFlow<String?>(null)

    val error: StateFlow<String?> =
        _error.asStateFlow()

    private val _favoriteSongIds =
        MutableStateFlow<Set<Long>>(emptySet())

    val favoriteSongIds: StateFlow<Set<Long>> =
        _favoriteSongIds.asStateFlow()
    private val _playlists =
        MutableStateFlow<List<Playlist>>(emptyList())

    val playlists: StateFlow<List<Playlist>> =
        _playlists.asStateFlow()

    init {
        loadFavorites()
        loadPlaylists()

        viewModelScope.launch {
            LibraryStore.songs.collect { cached ->
                if (_songs.value.isEmpty() && cached.isNotEmpty()) {
                    _songs.value = cached
                }
            }
        }

        viewModelScope.launch {
            // Cache load ayyaka matrame MediaStore refresh.
            LibraryStore.awaitCache()
            loadSongs()
        }
    }


    private fun loadFavorites() {
        val savedFavorites =
            preferences
                .getStringSet(
                    "favorite_song_ids",
                    emptySet()
                )
                ?.mapNotNull {
                    it.toLongOrNull()
                }
                ?.toSet()
                ?: emptySet()

        _favoriteSongIds.value = savedFavorites
    }

    private fun loadPlaylists() {

        _playlists.value =
            playlistRepository.getPlaylists()
    }

    fun toggleFavorite(songId: Long): Boolean {

        val currentFavorites =
            _favoriteSongIds.value

        val isCurrentlyFavorite =
            songId in currentFavorites

        val updatedFavorites =
            if (isCurrentlyFavorite) {
                currentFavorites - songId
            } else {
                currentFavorites + songId
            }

        _favoriteSongIds.value =
            updatedFavorites

        preferences
            .edit()
            .putStringSet(
                "favorite_song_ids",
                updatedFavorites
                    .map { it.toString() }
                    .toSet()
            )
            .apply()

        return !isCurrentlyFavorite
    }

    fun setFavorites(songIds: Collection<Long>, favorite: Boolean) {
        val updated = if (favorite) {
            _favoriteSongIds.value + songIds
        } else {
            _favoriteSongIds.value - songIds.toSet()
        }

        _favoriteSongIds.value = updated

        preferences.edit()
            .putStringSet("favorite_song_ids", updated.map { it.toString() }.toSet())
            .apply()
    }

    fun createPlaylist(
        name: String
    ): Playlist {

        val playlist =
            playlistRepository.createPlaylist(
                name = name
            )

        loadPlaylists()

        return playlist
    }

    fun addSongToPlaylist(
        playlistId: Long,
        songId: Long
    ) {

        playlistRepository.addSongToPlaylist(
            playlistId = playlistId,
            songId = songId
        )

        loadPlaylists()
    }

    fun removeSongFromPlaylist(
        playlistId: Long,
        songId: Long
    ) {

        playlistRepository.removeSongFromPlaylist(
            playlistId = playlistId,
            songId = songId
        )

        loadPlaylists()
    }
    fun renamePlaylist(
        playlistId: Long,
        newName: String
    ) {

        playlistRepository.renamePlaylist(
            playlistId = playlistId,
            newName = newName.trim()
        )

        loadPlaylists()
    }

    fun deletePlaylist(
        playlistId: Long
    ) {

        playlistRepository.deletePlaylist(
            playlistId = playlistId
        )

        loadPlaylists()
    }


    private var songsLoadJob: Job? = null
    private var prefetchJob: Job? = null

    fun loadSongs() {
        if (songsLoadJob?.isActive == true) return

        songsLoadJob = viewModelScope.launch {
            _error.value = null
            // "Scanning music..." only when there is nothing to show yet.
            _isLoading.value = _songs.value.isEmpty()

            try {
                val fresh = withContext(Dispatchers.IO) {
                    repository.getAllSongs()
                }

                if (fresh != _songs.value) {
                    _songs.value = fresh
                }

                withContext(Dispatchers.IO) {
                    LibraryStore.publish(fresh)
                    SongCache.write(getApplication<Application>(), fresh)
                }

                val ids = withContext(Dispatchers.IO) {
                    repository.getRecentlyAddedIds(80)
                }
                if (ids != _recentIds.value) {
                    _recentIds.value = ids
                    preferences.edit()
                        .putString("recently_added_ids", ids.joinToString(","))
                        .apply()
                }

                prefetchJob?.cancel()
                prefetchJob = viewModelScope.launch {
                    delay(1500L)
                    SongMetadataLoader.prefetch(getApplication<Application>(), fresh)
                }
            } catch (e: Exception) {
                if (_songs.value.isEmpty()) {
                    _error.value = e.message ?: "Unable to load songs"
                }
            } finally {
                _isLoading.value = false
                songsLoadJob = null
            }
        }
    }
}