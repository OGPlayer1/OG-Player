package com.teja.ogplayer.data.music

import android.content.Context
import com.teja.ogplayer.data.settings.AppSettings

object PlayerHolder {
    @Volatile private var inst: MusicPlayerManager? = null

    fun get(context: Context): MusicPlayerManager =
        inst ?: synchronized(this) {
            inst ?: run {
                val app = context.applicationContext
                AppSettings.init(app)
                MusicPlayerManager(app).also { inst = it }
            }
        }
}