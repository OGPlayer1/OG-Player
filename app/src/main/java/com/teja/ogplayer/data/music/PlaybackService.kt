package com.teja.ogplayer.data.music

import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    override fun onCreate() {
        super.onCreate()
        PlayerHolder.get(this).mediaSession()?.let { addSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        PlayerHolder.get(this).mediaSession()

    // Recents actions
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!PlayerHolder.get(this).isPlaying.value) stopSelf()
    }
}