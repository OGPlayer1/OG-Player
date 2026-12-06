package com.teja.ogplayer.data.music

import org.json.JSONArray
import org.json.JSONObject
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.Player

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener

import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.teja.ogplayer.data.audio.OGAudioProcessor

import androidx.annotation.OptIn
import com.teja.ogplayer.data.audio.DspEngine
import androidx.media3.common.PlaybackParameters
import android.media.AudioManager

import android.media.AudioFocusRequest
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaSession
import com.teja.ogplayer.data.settings.AppSettings

import android.app.PendingIntent
import android.content.Intent

@OptIn(UnstableApi::class)
class MusicPlayerManager(context: Context) {

    fun mediaSession(): MediaSession? = session

    private fun startPlaybackService() {
        runCatching { appContext.startService(Intent(appContext, PlaybackService::class.java)) }
    }

    private var focusReq: AudioFocusRequest? = null
    private var wasPlayingBeforeLoss = false
    private var session: MediaSession? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Another app (such as YouTube) has permanently taken audio focus. Pause playback and wait for the user to resume.
                wasPlayingBeforeLoss = false
                if (isPlaying.value) pauseInternal(abandon = true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ->
                if (AppSettings.pauseOnInterruption && isPlaying.value) {
                    wasPlayingBeforeLoss = true
                    pauseInternal(abandon = false)
                }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> when (AppSettings.duckMode) {
                0 -> player.volume = 0.25f
                1 -> if (isPlaying.value) { wasPlayingBeforeLoss = true; pauseInternal(abandon = false) }
                else -> player.volume = 1f   // Ignore: volume
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                player.volume = 1f
                if (wasPlayingBeforeLoss && AppSettings.resumeAfterInterruption) resume()
                wasPlayingBeforeLoss = false
            }
        }
    }

    private fun requestFocus(): Boolean {
        player.volume = 1f
        return if (Build.VERSION.SDK_INT >= 26) {
            val req = focusReq ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()

                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build()
                )
                .setWillPauseWhenDucked(true)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusListener).build().also { focusReq = it }
            audioMgr.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioMgr.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= 26) focusReq?.let { audioMgr.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") audioMgr.abandonAudioFocus(focusListener)
    }

    private fun mediaItem(song: Song) = MediaItem.Builder()
        .setUri(song.contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist).setAlbumTitle(song.album).build()
        ).build()

    // Route headset and media button events through the player manager.
    private val controlPlayer: Player by lazy {
        object : ForwardingPlayer(player) {
            override fun play() { this@MusicPlayerManager.resume() }
            override fun pause() { this@MusicPlayerManager.pause() }
            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady) play() else pause()
            }
            override fun seekToNext() { this@MusicPlayerManager.playNext() }
            override fun seekToPrevious() { this@MusicPlayerManager.playPrevious() }
            override fun seekToNextMediaItem() { this@MusicPlayerManager.playNext() }
            override fun seekToPreviousMediaItem() { this@MusicPlayerManager.playPrevious() }
            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon().addAll(
                    Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                ).build()
            override fun isCommandAvailable(command: Int): Boolean =
                command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_PREVIOUS ||
                        command == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ||
                        command == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ||
                        super.isCommandAvailable(command)
        }
    }

    fun applyPlaybackSettings() {
        if (Build.VERSION.SDK_INT >= 26) { focusReq?.let { audioMgr.abandonAudioFocusRequest(it) }; focusReq = null }
        if (isPlaying.value) requestFocus()
        player.setHandleAudioBecomingNoisy(AppSettings.pauseOnUnplug)
        if (AppSettings.mediaControls) {
            if (session == null) {
                val open = PendingIntent.getActivity(
                    appContext, 0,
                    Intent(appContext, com.teja.ogplayer.MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                session = MediaSession.Builder(appContext, controlPlayer)
                    .setId("og_player").setSessionActivity(open).build()
            }
        } else {
            session?.release(); session = null
        }
    }

    private val appContext = context.applicationContext
    private val dspReady = DspEngine.init(appContext)

    val audioProcessor = OGAudioProcessor()
    private val player = ExoPlayer.Builder(
        appContext,
        object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink =
                DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setAudioProcessors(arrayOf(audioProcessor))
                    .build()
        }
    ).build()

    private val progressHandler = Handler(Looper.getMainLooper())
    private val audioMgr = appContext.getSystemService(AudioManager::class.java)
    private fun syncSysVolume() {
        val max = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        DspEngine.setSystemVolume(audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max)
    }

    private val preferences =
        appContext.getSharedPreferences(
            "og_player_preferences",
            Context.MODE_PRIVATE
        )

    // =============================================================
    // PLAYBACK QUEUE
    // =============================================================

    private var playlist: List<Song> = emptyList()
    private var libraryPlaylist: List<Song> = emptyList()

    private var librarySongsById: Map<Long, Song> = emptyMap()

    enum class PlaylistType {
        ALL_SONGS,
        PLAYLIST
    }

    enum class PlaybackMode {
        NORMAL,
        REPEAT_ONE,
        REPEAT_PLAYLIST,
        SHUFFLE
    }

    var playbackMode =
        mutableStateOf(PlaybackMode.NORMAL)
        private set

    private var activePlaylistType =
        PlaylistType.ALL_SONGS

    private var activePlaylistId: Long? = null

    private var activeFavoritesQueue = false
    private var restoredPlaylistId: Long? = null

    private val playNextQueue = mutableListOf<Song>()

    // =============================================================
    // RESTORED PLAYBACK QUEUE
    // =============================================================

    private var restoredPlaylistSongIds =
        emptyList<Long>()

    private var restoredPlaylistType =
        PlaylistType.ALL_SONGS

    private var restoredPlaylistPending =
        false

    // =============================================================
    // RESTORED POSITION
    // =============================================================

    private var restoredPositionPending = false

    // =============================================================
    // PROGRESS TRACKING
    // =============================================================

    private val progressRunnable = object : Runnable {

        override fun run() {
            syncSysVolume()

            currentPosition.value = player.currentPosition

            duration.value =
                player.duration.coerceAtLeast(0L)

            /*
             * Keep the latest playback position saved while
             * the song is playing.
             *
             * This makes the position survive app closing
             * even if pause() is not called first.
             */
            if (isPlaying.value) {
                saveCurrentPlaybackPosition()

                progressHandler.postDelayed(
                    this,
                    if (AppSettings.lowPower) 1000L else 500L
                )
            }
        }
    }

    // =============================================================
    // STATE
    // =============================================================

    private val recentSongIds = mutableListOf<Long>()

    var recentlyPlayed = mutableStateOf<List<Song>>(emptyList())
        private set

    var songPlayCounts = mutableStateOf<Map<Long, Int>>(
        run {
            val saved = preferences.getString("song_play_counts", null)
            val json = runCatching {
                saved?.let { JSONObject(it) }
            }.getOrNull()

            buildMap {
                if (json != null) {
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = json.optInt(key, 0)
                        val id = key.toLongOrNull()

                        if (id != null && value > 0) {
                            put(id, value)
                        }
                    }
                }
            }
        }
    )
        private set

    private val jumpBackInPositions =
        mutableMapOf<Long, Long>()

    private val jumpBackInTimestamps =
        mutableMapOf<Long, Long>()

    var jumpBackInSongs = mutableStateOf<List<Song>>(emptyList())
        private set

    private fun recordRecentlyPlayed(song: Song) {
        recentSongIds.remove(song.id)
        recentSongIds.add(0, song.id)

        // Keep the latest 20 unique songs.
        while (recentSongIds.size > 20) {
            recentSongIds.removeAt(recentSongIds.lastIndex)
        }

        recentlyPlayed.value = recentSongIds.mapNotNull { id ->
            when {
                id == song.id -> song
                else -> librarySongsById[id]
                    ?: currentSong.value?.takeIf { it.id == id }
            }
        }

        preferences.edit()
            .putString(
                "recently_played_song_ids",
                JSONArray(recentSongIds).toString()
            )
            .apply()
    }

    private fun recordSongPlay(song: Song) {
        val updatedCounts = songPlayCounts.value.toMutableMap()
        updatedCounts[song.id] = (updatedCounts[song.id] ?: 0) + 1

        songPlayCounts.value = updatedCounts

        val json = JSONObject()
        updatedCounts.forEach { (songId, count) ->
            json.put(songId.toString(), count)
        }

        preferences.edit()
            .putString("song_play_counts", json.toString())
            .apply()
    }


    private fun restoreRecentlyPlayed(songs: List<Song>) {
        val savedIds = preferences.getString(
            "recently_played_song_ids",
            null
        ) ?: return

        val ids = try {
            val jsonArray = JSONArray(savedIds)

            buildList {
                for (i in 0 until jsonArray.length()) {
                    add(jsonArray.getLong(i))
                }
            }
        } catch (e: Exception) {
            emptyList()
        }

        recentSongIds.clear()

        val restoredSongs = ids
            .distinct()
            .mapNotNull { id -> librarySongsById[id] }
            .take(20)

        recentSongIds.addAll(restoredSongs.map { it.id })
        recentlyPlayed.value = restoredSongs

        // Remove IDs for songs that no longer exist in the library.
        preferences.edit()
            .putString(
                "recently_played_song_ids",
                JSONArray(recentSongIds).toString()
            )
            .apply()
    }


    var currentSong = mutableStateOf<Song?>(null)
        private set

    var isPlaying = mutableStateOf(false)
        private set

    var currentPosition = mutableStateOf(0L)
        private set

    var duration = mutableStateOf(0L)
        private set

    var queueVersion = mutableStateOf(0)
        private set

    data class AudioInfo(val decoder: String?, val channels: Int?)

    private var audioDecoderName: String? = null

    var shuffleOn = mutableStateOf(false)
        private set
    private var originalPlaylist: List<Song>? = null

    var repeatMode = mutableStateOf(0)   // 0 normal, 1 repeat all, 2 repeat one
        private set

    fun cycleRepeat() {
        repeatMode.value = (repeatMode.value + 1) % 3
        queueVersion.value++
    }

    // =============================================================
    // INITIALIZATION
    // =============================================================

    init {

        player.setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            false   // Audio focus is handled manually according to the app settings.
        )
        applyPlaybackSettings()

        syncSysVolume()
        player.playbackParameters = PlaybackParameters(DspEngine.params.tempo, 1f)

        restorePlaybackState()
        restoreLastSong()

        player.addListener(
            object : Player.Listener {

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY && isPlaying.value) {
                        pauseInternal(abandon = true)
                    }
                }


                override fun onPlaybackStateChanged(
                    playbackState: Int
                ) {
                    if (playbackState == Player.STATE_ENDED) {
                        currentSong.value?.let { song ->
                            removeJumpBackIn(song.id)
                        }

                        playNextOnCompletion()
                    }
                }

            }
        )

        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                audioDecoderName = decoderName
            }
        })
    }

    // =============================================================
    // PLAYLIST
    // =============================================================
    fun setTempo(speed: Float) {
        player.playbackParameters = PlaybackParameters(speed.coerceIn(0.5f, 2f), 1f)
    }

    fun setPlaylist(
        songs: List<Song>,
        type: PlaylistType,
        playlistId: Long? = null,
        isFavorites: Boolean = false
    ) {
        playlist = songs
        shuffleOn.value = false
        originalPlaylist = null
        activePlaylistType = type
        activePlaylistId = if (type == PlaylistType.PLAYLIST) playlistId else null
        activeFavoritesQueue = isFavorites
        savePlaybackState()
    }

    fun updateActivePlaylist(
        songs: List<Song>
    ) {

        if (
            activePlaylistType !=
            PlaylistType.PLAYLIST
        ) {
            return
        }

        val current =
            currentSong.value
                ?: return

        // Only update the active playlist queue
        // if the currently playing song belongs
        // to the existing playlist queue.
        if (
            playlist.any {
                it.id == current.id
            }
        ) {
            playlist = songs
            savePlaybackState()
        }
    }

    fun setPlaybackMode(
        mode: PlaybackMode
    ) {
        if (activePlaylistType != PlaylistType.PLAYLIST) {
            return
        }

        playbackMode.value = mode

        savePlaybackState()
    }



    fun setLibraryPlaylist(songs: List<Song>) {
        libraryPlaylist = songs
        librarySongsById = songs.associateBy { it.id }

        // Restore the actual library Song when a saved song exists.
        val restoredSong = currentSong.value?.let { savedSong ->
            librarySongsById[savedSong.id]
        }

        if (restoredSong != null) {
            currentSong.value = restoredSong
        } else if (songs.isNotEmpty()) {
            // Fresh install or previously saved song is unavailable.
            // Select the first song without starting playback.
            val firstSong = songs.first()

            currentSong.value = firstSong
            currentPosition.value = 0L
            duration.value = firstSong.duration

            restoredPositionPending = false

            saveLastSong(firstSong)
            savePlaybackPosition(0L)
        }

        if (songs.isNotEmpty()) {
            restoreRecentlyPlayed(songs)
            restoreJumpBackIn(songs)
        }

        if (restoredPlaylistPending) {
            val restoredPlaylist = restoredPlaylistSongIds.mapNotNull { id ->
                librarySongsById[id]
            }

            // Restore only when the complete saved queue is resolved.
            if (
                restoredPlaylist.isNotEmpty() &&
                restoredPlaylist.size == restoredPlaylistSongIds.size
            ) {
                playlist = restoredPlaylist
                activePlaylistType = restoredPlaylistType
                activePlaylistId = restoredPlaylistId

                restoredPlaylistPending = false
                savePlaybackState()
            }
        }

        // Initialize the All Songs queue when no queue was restored.
        if (
            songs.isNotEmpty() &&
            playlist.isEmpty() &&
            !restoredPlaylistPending
        ) {
            playlist = songs
            activePlaylistType = PlaylistType.ALL_SONGS
            activePlaylistId = null
            activeFavoritesQueue = false

            savePlaybackState()
        }
    }



    private fun restoreJumpBackIn(songs: List<Song>) {
        val saved = preferences.getString("jump_back_in", null)
            ?: return

        val restored = runCatching {
            val array = JSONArray(saved)

            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val id = item.getLong("id")
                    val position = item.getLong("position")
                    val timestamp = item.getLong("timestamp")
                    val song = librarySongsById[id] ?: continue

                    if (position > 0L && position < song.duration) {
                        add(Triple(song, position, timestamp))
                    }
                }
            }
        }.getOrDefault(emptyList())

        jumpBackInPositions.clear()
        jumpBackInTimestamps.clear()

        restored.forEach { (song, position, timestamp) ->
            jumpBackInPositions[song.id] = position
            jumpBackInTimestamps[song.id] = timestamp
        }

        jumpBackInSongs.value = restored
            .sortedByDescending { it.third }
            .map { it.first }
            .take(18)
    }


    private fun saveJumpBackIn(song: Song, position: Long) {
        val songDuration = song.duration

        // Only save songs that have started but are not finished.
        if (
            position <= 0L ||
            songDuration <= 0L ||
            position >= songDuration
        ) {
            return
        }

        jumpBackInPositions[song.id] = position
        jumpBackInTimestamps[song.id] = System.currentTimeMillis()

        persistJumpBackIn()
    }

    private fun removeJumpBackIn(songId: Long) {
        jumpBackInPositions.remove(songId)
        jumpBackInTimestamps.remove(songId)

        persistJumpBackIn()
    }

    private fun persistJumpBackIn() {
        val savedSongs = jumpBackInPositions.keys
            .sortedByDescending {
                jumpBackInTimestamps[it] ?: 0L
            }
            .mapNotNull { id ->
                val song = librarySongsById[id]
                    ?: currentSong.value?.takeIf { it.id == id }
                    ?: return@mapNotNull null

                val position = jumpBackInPositions[id] ?: 0L

                if (position <= 0L || position >= song.duration) {
                    return@mapNotNull null
                }

                Triple(
                    song,
                    position,
                    jumpBackInTimestamps[id] ?: 0L
                )
            }
            .take(18)

        // Keep only the latest 18 incomplete songs.
        val retainedIds = savedSongs.map { it.first.id }.toSet()
        jumpBackInPositions.keys.retainAll(retainedIds)
        jumpBackInTimestamps.keys.retainAll(retainedIds)

        val array = JSONArray()

        savedSongs.forEach { (song, position, timestamp) ->
            array.put(
                JSONObject().apply {
                    put("id", song.id)
                    put("position", position)
                    put("timestamp", timestamp)
                }
            )
        }

        preferences.edit()
            .putString("jump_back_in", array.toString())
            .apply()

        jumpBackInSongs.value = savedSongs.map { it.first }
    }


    // =============================================================
    // PLAY ALL
    // =============================================================

    fun playAll() {

        if (libraryPlaylist.isEmpty()) {
            return
        }

        playlist = libraryPlaylist
        shuffleOn.value = false
        originalPlaylist = null
        activePlaylistType = PlaylistType.ALL_SONGS
        activePlaylistId = null
        activeFavoritesQueue = false

        savePlaybackState()

        val firstSong = libraryPlaylist.first()

        playSong(firstSong)
    }

    // =============================================================
    // RANDOM ORDER
    // =============================================================

    fun playRandom() {

        if (libraryPlaylist.isEmpty()) {
            return
        }

        playlist = libraryPlaylist
        activePlaylistType = PlaylistType.ALL_SONGS
        activePlaylistId = null
        activeFavoritesQueue = false

        val randomSongs =
            if (libraryPlaylist.size == 1) {
                libraryPlaylist
            } else {
                val current = currentSong.value

                if (current != null) {
                    libraryPlaylist.filter {
                        it.id != current.id
                    }
                } else {
                    libraryPlaylist
                }
            }

        val randomSong = randomSongs.random()

        savePlaybackState()

        playSong(randomSong)
    }

    // =============================================================
    // ADD TO PLAY NEXT
    // =============================================================

    fun addToPlayNext(song: Song) {
        queueVersion.value++

        playNextQueue.add(0, song)
    }

    fun addToQueue(song: Song) {
        queueVersion.value++

        playNextQueue.add(song)
    }

    // =============================================================
    // PLAY SONG
    // =============================================================

    fun playSong(song: Song) {
        queueVersion.value++


        val mediaItem =
            mediaItem(song)


        val previousSong = currentSong.value

        // When switching songs, save the previous song only
        // if it has not finished.
        if (previousSong != null && previousSong.id != song.id) {
            val previousPosition = player.currentPosition
            val previousDuration = player.duration

            val durationToCheck =
                if (previousDuration > 0L) previousDuration
                else previousSong.duration

            if (
                previousPosition > 0L &&
                durationToCheck > 0L &&
                previousPosition < durationToCheck
            ) {
                saveJumpBackIn(previousSong, previousPosition)
            }
        }

        // This song is starting from the beginning.
        // Remove any old incomplete entry for it.
        removeJumpBackIn(song.id)


        /*
         * New song always starts from the beginning.
         *
         * This is important because a previously saved
         * position belongs only to the previous session/song.
         */
        restoredPositionPending = false

        currentSong.value = song

        recordRecentlyPlayed(song)
        recordSongPlay(song)

        currentPosition.value = 0L
        duration.value = song.duration

        saveLastSong(song)

        savePlaybackPosition(0L)

        player.setMediaItem(mediaItem)
        player.prepare()
        requestFocus()
        startPlaybackService()
        player.play()

        isPlaying.value = true

        progressHandler.removeCallbacks(
            progressRunnable
        )

        progressHandler.post(progressRunnable)
    }

    // Album/custom queue: play sequentially or shuffle once, then stop after the last song.
    fun playQueue(songs: List<Song>, startSong: Song, shuffle: Boolean) {
        if (songs.isEmpty()) return

        playlist = if (shuffle) {
            listOf(startSong) + songs.filter { it.id != startSong.id }.shuffled()
        } else {
            songs
        }
        shuffleOn.value = false
        originalPlaylist = null
        activePlaylistType = PlaylistType.PLAYLIST
        activePlaylistId = null
        activeFavoritesQueue = false
        playbackMode.value = PlaybackMode.NORMAL
        restoredPlaylistPending = false

        savePlaybackState()
        playSong(startSong)
    }

    fun canPlayNext(): Boolean {
        val current = currentSong.value ?: return false
        if (playlist.isEmpty()) return false
        if (repeatMode.value == 1) return true

        val index = playlist.indexOfFirst { it.id == current.id }

        if (activeFavoritesQueue) return index == -1 || index < playlist.lastIndex
        if (playNextQueue.isNotEmpty()) return true
        if (activePlaylistType == PlaylistType.ALL_SONGS) return true

        return when (playbackMode.value) {
            PlaybackMode.REPEAT_PLAYLIST, PlaybackMode.SHUFFLE -> true
            else -> index == -1 || index < playlist.lastIndex
        }
    }

    fun seekTo(positionMs: Long) {
        val song = currentSong.value ?: return

        if (player.currentMediaItem == null) {
            player.setMediaItem(mediaItem(song))
            player.prepare()
            restoredPositionPending = false
        }

        player.seekTo(positionMs.coerceAtLeast(0L))
        currentPosition.value = positionMs.coerceAtLeast(0L)
        saveCurrentPlaybackPosition()
    }

    fun audioInfo() = AudioInfo(audioDecoderName, player.audioFormat?.channelCount)

    fun toggleShuffle() {
        val current = currentSong.value
        if (!shuffleOn.value) {
            originalPlaylist = playlist
            playlist = if (current != null) {
                listOf(current) + playlist.filter { it.id != current.id }.shuffled()
            } else playlist.shuffled()
            shuffleOn.value = true
        } else {
            originalPlaylist?.let { playlist = it }
            originalPlaylist = null
            shuffleOn.value = false
        }
        queueVersion.value++
    }

    fun upNextQueue(): List<Song> = playNextQueue.toList()

    fun upcomingFromList(): List<Song> {
        val current = currentSong.value ?: return playlist
        val i = playlist.indexOfFirst { it.id == current.id }
        return if (i == -1) playlist else playlist.drop(i + 1)
    }

    fun addSongsToQueue(songs: List<Song>) {
        playNextQueue.addAll(songs)
        queueVersion.value++
    }

    fun removeUpNextAt(indices: Set<Int>) {
        if (indices.isEmpty()) return
        val keep = playNextQueue.filterIndexed { i, _ -> i !in indices }
        playNextQueue.clear()
        playNextQueue.addAll(keep)
        queueVersion.value++
    }

    fun removeFromActiveList(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val currentId = currentSong.value?.id
        playlist = playlist.filter { it.id !in ids || it.id == currentId }
        savePlaybackState()
        queueVersion.value++
    }

    fun playPrevious() {
        val current = currentSong.value ?: return
        val index = playlist.indexOfFirst { it.id == current.id }

        when {
            playlist.isEmpty() || index == -1 -> seekTo(0L)
            index > 0 -> playSong(playlist[index - 1])
            activePlaylistType == PlaylistType.ALL_SONGS -> playSong(playlist.last())
            else -> seekTo(0L)
        }
    }

    fun isQueueOf(songs: List<Song>): Boolean {
        if (activePlaylistType != PlaylistType.PLAYLIST || playlist.size != songs.size) return false
        val ids = songs.mapTo(HashSet()) { it.id }
        return playlist.all { it.id in ids }
    }

    // If an album is already playing, update the queue order when shuffle is toggled.
    fun reorderQueue(songs: List<Song>, shuffle: Boolean) {
        val current = currentSong.value ?: return
        if (!isQueueOf(songs) || songs.none { it.id == current.id }) return

        playlist = if (shuffle) {
            listOf(current) + songs.filter { it.id != current.id }.shuffled()
        } else {
            songs
        }
        savePlaybackState()
    }

    fun playJumpBackInSong(song: Song) {
        if (libraryPlaylist.isEmpty()) return

        // Jump Back In always uses the full All Songs library order.
        playlist = libraryPlaylist
        shuffleOn.value = false
        originalPlaylist = null
        activePlaylistType = PlaylistType.ALL_SONGS
        activePlaylistId = null
        activeFavoritesQueue = false

        savePlaybackState()

        // playSong() starts the selected song from 0:00.
        playSong(song)
    }



    // =============================================================
    // PAUSE
    // =============================================================

    fun pause() { wasPlayingBeforeLoss = false; pauseInternal(abandon = true) }

    private fun pauseInternal(abandon: Boolean) {
        player.pause()
        currentPosition.value = player.currentPosition
        isPlaying.value = false
        saveCurrentPlaybackPosition()
        saveCurrentSong()
        progressHandler.removeCallbacks(progressRunnable)
        if (abandon) abandonFocus()
    }

    // =============================================================
    // RESUME
    // =============================================================

    fun resume() {

        val song = currentSong.value
            ?: return

        /*
         * After app restart ExoPlayer has no media item.
         *
         * We restore the media item only when the user
         * explicitly presses the Play button.
         */
        if (player.currentMediaItem == null) {

            val mediaItem =
                mediaItem(song)

            player.setMediaItem(mediaItem)
            player.prepare()

            /*
             * Restore the exact position that was saved
             * before the previous app session ended.
             */
            if (restoredPositionPending) {

                player.seekTo(
                    currentPosition.value
                )

                restoredPositionPending = false
            }
        }
        requestFocus()
        startPlaybackService()
        player.play()

        isPlaying.value = true

        progressHandler.removeCallbacks(
            progressRunnable
        )

        progressHandler.post(
            progressRunnable
        )
    }

    fun playQueuedNextNow() {

        if (playNextQueue.isNotEmpty()) {

            val nextSong = playNextQueue.removeAt(0)

            playSong(nextSong)

            return
        }

        playNext()
    }


    fun playQueuedNextFromPlaylist(
        targetPlaylist: List<Song>
    ) {

        if (targetPlaylist.isEmpty()) {
            return
        }

        // ---------------------------------------------------------
        // 1. CHECK PLAY-NEXT QUEUE
        //    Only songs belonging to this playlist are valid.
        // ---------------------------------------------------------

        val queuedSongIndex =
            playNextQueue.indexOfFirst { queuedSong ->
                targetPlaylist.any { playlistSong ->
                    playlistSong.id == queuedSong.id
                }
            }

        if (queuedSongIndex != -1) {

            val nextSong =
                playNextQueue.removeAt(queuedSongIndex)

            playSong(nextSong)

            return
        }

        // ---------------------------------------------------------
        // 2. NO VALID QUEUED SONG
        //    Continue from current song in this playlist.
        // ---------------------------------------------------------

        val current =
            currentSong.value

        if (current != null) {

            val currentIndex =
                targetPlaylist.indexOfFirst {
                    it.id == current.id
                }

            if (currentIndex != -1) {

                val nextIndex =
                    (currentIndex + 1) % targetPlaylist.size

                playSong(
                    targetPlaylist[nextIndex]
                )

                return
            }
        }

        // ---------------------------------------------------------
        // 3. CURRENT SONG NOT IN THIS PLAYLIST
        //    Start from the first song of this playlist.
        // ---------------------------------------------------------

        playSong(
            targetPlaylist.first()
        )
    }

    private fun playNextOnCompletion() {

        // ---------------------------------------------------------
        // 1. PLAY-NEXT QUEUE HAS PRIORITY
        // ---------------------------------------------------------
        if (repeatMode.value == 2) {
            currentSong.value?.let { playSong(it); return }
        }

        if (
            !activeFavoritesQueue &&
            playNextQueue.isNotEmpty()
        ) {
            val nextSong = playNextQueue.removeAt(0)
            playSong(nextSong)
            return
        }

        if (repeatMode.value == 1 && playlist.isNotEmpty()) {
            val cur = currentSong.value
            if (playlist.indexOfFirst { it.id == cur?.id } == playlist.lastIndex) {
                playSong(playlist.first())
                return
            }
        }

        // ---------------------------------------------------------
        // 2. NO ACTIVE PLAYLIST
        // ---------------------------------------------------------

        if (playlist.isEmpty()) {
            stop()
            return
        }

        val current =
            currentSong.value

        if (current == null) {
            stop()
            return
        }

        // ---------------------------------------------------------
        // 3. ALL SONGS
        //    Keep existing All Songs behavior.
        // ---------------------------------------------------------

        if (activePlaylistType ==
            PlaylistType.ALL_SONGS
        ) {

            val currentIndex =
                playlist.indexOfFirst {
                    it.id == current.id
                }

            if (currentIndex == -1) {
                stop()
                return
            }

            val nextIndex =
                (currentIndex + 1) % playlist.size

            playSong(
                playlist[nextIndex]
            )

            return
        }

        // ---------------------------------------------------------
// FAVORITES QUEUE
// Favorites always follows its own queue order.
// No Play Next queue.
// No Shuffle.
// No Repeat.
// Stop at the last song.
// ---------------------------------------------------------

        if (activeFavoritesQueue) {

            val currentIndex =
                playlist.indexOfFirst {
                    it.id == current.id
                }

            if (currentIndex == -1) {
                stop()
                return
            }

            if (currentIndex < playlist.lastIndex) {

                playSong(
                    playlist[currentIndex + 1]
                )

            } else {

                stop()
            }

            return
        }

        // ---------------------------------------------------------
        // 4. PLAYLIST MODES
        // ---------------------------------------------------------

        when (playbackMode.value) {

            PlaybackMode.NORMAL -> {

                val currentIndex =
                    playlist.indexOfFirst {
                        it.id == current.id
                    }

                if (currentIndex == -1) {
                    stop()
                    return
                }

                if (currentIndex < playlist.lastIndex) {

                    playSong(
                        playlist[currentIndex + 1]
                    )

                } else {

                    stop()
                }
            }

            PlaybackMode.REPEAT_ONE -> {

                playSong(current)
            }

            PlaybackMode.REPEAT_PLAYLIST -> {

                val currentIndex =
                    playlist.indexOfFirst {
                        it.id == current.id
                    }

                if (currentIndex == -1) {
                    stop()
                    return
                }

                val nextIndex =
                    (currentIndex + 1) % playlist.size

                playSong(
                    playlist[nextIndex]
                )
            }

            PlaybackMode.SHUFFLE -> {

                if (playlist.size == 1) {

                    playSong(playlist.first())

                } else {

                    val randomSongs =
                        playlist.filter {
                            it.id != current.id
                        }

                    playSong(
                        randomSongs.random()
                    )
                }
            }
        }
    }

    // =============================================================
    // NEXT TRACK
    // =============================================================

    fun playNext() {

        // ---------------------------------------------------------
        // 1. GET CURRENT SONG
        // ---------------------------------------------------------

        if (playlist.isEmpty()) {
            return
        }

        val current =
            currentSong.value

        if (current == null) {
            playSong(playlist.first())
            return
        }

        val currentIndex =
            playlist.indexOfFirst {
                it.id == current.id
            }

        if (currentIndex == -1) {
            playSong(playlist.first())
            return
        }

        if (repeatMode.value == 1 && currentIndex == playlist.lastIndex) {
            playSong(playlist.first())
            return
        }

        // ---------------------------------------------------------
        // 2. FAVORITES QUEUE
        //    Favorites is an absolute playback boundary.
        //    Play Next queue is ignored.
        //    Shuffle / Repeat modes are ignored.
        // ---------------------------------------------------------

        if (activeFavoritesQueue) {

            if (currentIndex < playlist.lastIndex) {

                playSong(
                    playlist[currentIndex + 1]
                )

            } else {

                stop()
            }

            return
        }

        // ---------------------------------------------------------
        // 3. PLAY-NEXT QUEUE
        //    Normal All Songs / Playlists only.
        // ---------------------------------------------------------

        if (playNextQueue.isNotEmpty()) {

            val nextSong =
                playNextQueue.removeAt(0)

            playSong(nextSong)

            return
        }

        // ---------------------------------------------------------
        // 4. ALL SONGS
        // ---------------------------------------------------------

        if (activePlaylistType ==
            PlaylistType.ALL_SONGS
        ) {

            val nextIndex =
                (currentIndex + 1) % playlist.size

            playSong(
                playlist[nextIndex]
            )

            return
        }

        // ---------------------------------------------------------
        // 5. PLAYLIST
        // ---------------------------------------------------------

        when (playbackMode.value) {

            PlaybackMode.NORMAL,
            PlaybackMode.REPEAT_ONE -> {

                // Manual Next ignores Repeat One.
                // Always move to the next song.

                if (currentIndex < playlist.lastIndex) {

                    playSong(
                        playlist[currentIndex + 1]
                    )

                } else {

                    stop()
                }
            }

            PlaybackMode.REPEAT_PLAYLIST -> {

                val nextIndex =
                    (currentIndex + 1) % playlist.size

                playSong(
                    playlist[nextIndex]
                )
            }

            PlaybackMode.SHUFFLE -> {

                if (playlist.size == 1) {

                    playSong(
                        playlist.first()
                    )

                } else {

                    val randomSongs =
                        playlist.filter {
                            it.id != current.id
                        }

                    playSong(
                        randomSongs.random()
                    )
                }
            }
        }
    }

    // =============================================================
    // STOP
    // =============================================================

    fun stop() {

        player.stop()

        isPlaying.value = false

        progressHandler.removeCallbacks(
            progressRunnable
        )

        currentPosition.value = 0L
        duration.value = 0L

        savePlaybackPosition(0L)

        saveCurrentSong()
        abandonFocus()
    }

    // =============================================================
    // RELEASE
    // =============================================================

    fun release() {

        /*
         * Save the exact position before releasing
         * ExoPlayer.
         */
        currentPosition.value =
            player.currentPosition

        saveCurrentPlaybackPosition()

        saveCurrentSong()

        progressHandler.removeCallbacks(
            progressRunnable
        )

        session?.release();
        session = null; abandonFocus()

        player.release()
    }

    // =============================================================
    // SAVE LAST SONG
    // =============================================================

    private fun saveLastSong(song: Song) {

        preferences.edit()
            .putLong(
                "last_song_id",
                song.id
            )
            .putString(
                "last_song_title",
                song.title
            )
            .putString(
                "last_song_artist",
                song.artist
            )
            .putString(
                "last_song_album",
                song.album
            )
            .putString(
                "last_song_file_name",
                song.fileName
            )
            .putLong(
                "last_song_album_id",
                song.albumId
            )
            .putLong(
                "last_song_duration",
                song.duration
            )
            .putString(
                "last_song_uri",
                song.contentUri.toString()
            )
            .putString(
                "last_song_mime_type",
                song.mimeType
            )
            .putInt(
                "last_song_bit_depth",
                song.bitDepth ?: -1
            )
            .putInt(
                "last_song_sample_rate",
                song.sampleRate ?: -1
            )
            .apply()
    }

    // =============================================================
    // SAVE PLAYBACK POSITION
    // =============================================================

    private fun savePlaybackPosition(
        position: Long
    ) {

        preferences.edit()
            .putLong(
                "last_song_position",
                position.coerceAtLeast(0L)
            )
            .apply()
    }

    private fun saveCurrentPlaybackPosition() {
        currentSong.value?.let {
            savePlaybackPosition(currentPosition.value)
        }
    }

    // =============================================================
    // SAVE CURRENT SONG
    // =============================================================

    private fun saveCurrentSong() {

        currentSong.value?.let { song ->
            saveLastSong(song)
        }
    }


    // =============================================================
// SAVE PLAYBACK STATE
// =============================================================

    private fun savePlaybackState() {

        val songIds =
            JSONArray()

        playlist.forEach { song ->
            songIds.put(song.id)
        }

        preferences.edit()
            .putString(
                "playback_playlist_ids",
                songIds.toString()
            )
            .putString(
                "playback_playlist_type",
                activePlaylistType.name
            )
            .putLong(
                "playback_playlist_id",
                activePlaylistId ?: -1L
            )
            .putString(
                "playback_mode",
                playbackMode.value.name
            )
            .apply()
    }


// =============================================================
// RESTORE PLAYBACK STATE
// =============================================================

    private fun restorePlaybackState() {

        val savedPlaylistIds =
            preferences.getString(
                "playback_playlist_ids",
                null
            )

        if (savedPlaylistIds != null) {

            try {

                val jsonArray =
                    JSONArray(savedPlaylistIds)

                restoredPlaylistSongIds =
                    buildList {

                        for (
                        i in
                        0 until jsonArray.length()
                        ) {

                            add(
                                jsonArray.getLong(i)
                            )
                        }
                    }

                restoredPlaylistPending =
                    restoredPlaylistSongIds.isNotEmpty()

            } catch (
                e: Exception
            ) {

                restoredPlaylistSongIds =
                    emptyList()

                restoredPlaylistPending =
                    false
            }
        }

        val savedType =
            preferences.getString(
                "playback_playlist_type",
                PlaylistType.ALL_SONGS.name
            )

        restoredPlaylistType =
            try {

                PlaylistType.valueOf(
                    savedType
                        ?: PlaylistType.ALL_SONGS.name
                )

            } catch (
                e: Exception
            ) {

                PlaylistType.ALL_SONGS
            }

        activePlaylistType =
            restoredPlaylistType

        val savedPlaylistId = preferences.getLong("playback_playlist_id", -1L)
        restoredPlaylistId = if (savedPlaylistId != -1L) savedPlaylistId else null
        activePlaylistId = restoredPlaylistId

        val savedMode =
            preferences.getString(
                "playback_mode",
                PlaybackMode.NORMAL.name
            )

        playbackMode.value =
            try {

                PlaybackMode.valueOf(
                    savedMode
                        ?: PlaybackMode.NORMAL.name
                )

            } catch (
                e: Exception
            ) {

                PlaybackMode.NORMAL
            }
    }

    // =============================================================
    // RESTORE LAST SONG
    // =============================================================

    private fun restoreLastSong() {

        val savedUri =
            preferences.getString(
                "last_song_uri",
                null
            ) ?: return

        val savedId =
            preferences.getLong(
                "last_song_id",
                -1L
            )

        if (savedId == -1L) {
            return
        }

        val savedTitle =
            preferences.getString(
                "last_song_title",
                ""
            ) ?: ""

        val savedArtist =
            preferences.getString(
                "last_song_artist",
                ""
            ) ?: ""

        val savedAlbum =
            preferences.getString(
                "last_song_album",
                ""
            ) ?: ""

        val savedFileName =
            preferences.getString(
                "last_song_file_name",
                ""
            ) ?: ""

        val savedAlbumId =
            preferences.getLong(
                "last_song_album_id",
                -1L
            )

        val savedDuration =
            preferences.getLong(
                "last_song_duration",
                0L
            )

        val savedMimeType =
            preferences.getString(
                "last_song_mime_type",
                null
            )

        val savedBitDepth =
            preferences.getInt(
                "last_song_bit_depth",
                -1
            ).takeIf {
                it > 0
            }

        val savedSampleRate =
            preferences.getInt(
                "last_song_sample_rate",
                -1
            ).takeIf {
                it > 0
            }

        val savedPosition =
            preferences.getLong(
                "last_song_position",
                0L
            )

        currentSong.value = Song(
            id = savedId,
            title = savedTitle,
            artist = savedArtist,
            album = savedAlbum,
            fileName = savedFileName,
            albumId = savedAlbumId,
            duration = savedDuration,
            contentUri =
                android.net.Uri.parse(
                    savedUri
                ),
            mimeType = savedMimeType,
            bitDepth = savedBitDepth,
            sampleRate = savedSampleRate
        )

        /*
         * Restore only the UI state and position.
         *
         * DO NOT prepare.
         * DO NOT play.
         *
         * ExoPlayer will be prepared only when the
         * user presses Play.
         */
        currentPosition.value =
            savedPosition.coerceAtLeast(0L)

        duration.value =
            savedDuration.coerceAtLeast(0L)

        restoredPositionPending = true

        isPlaying.value = false
    }
}