package com.teja.ogplayer.data.music

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object LibraryStore {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val cacheLoaded = CompletableDeferred<Unit>()

    suspend fun awaitCache() = cacheLoaded.await()

    fun publish(list: List<Song>) {
        _songs.value = list
    }

    fun start(
        context: Context,
        scope: CoroutineScope,
        onLoaded: suspend (List<Song>) -> Unit
    ) {
        scope.launch(Dispatchers.IO) {
            val songs = _songs.value.ifEmpty { SongCache.read(context) }

            if (songs.isNotEmpty()) {
                _songs.value = songs
                onLoaded(songs)
            }
            cacheLoaded.complete(Unit)
        }
    }
}