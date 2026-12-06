package com.teja.ogplayer.data.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AlbumArtLoader {

    private val cache = LruCache<Long, Bitmap>(6)

    fun peek(song: Song): Bitmap? = synchronized(cache) { cache.get(song.id) }

    suspend fun load(context: Context, song: Song): Bitmap? {
        peek(song)?.let { return it }

        return withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context.applicationContext, song.contentUri)
                    val bytes = retriever.embeddedPicture ?: return@runCatching null

                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

                    var sample = 1
                    while (
                        bounds.outWidth / (sample * 2) >= 800 &&
                        bounds.outHeight / (sample * 2) >= 800
                    ) sample *= 2

                    BitmapFactory.decodeByteArray(
                        bytes, 0, bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                } finally {
                    retriever.release()
                }
            }.getOrNull()

            bitmap?.also { synchronized(cache) { cache.put(song.id, it) } }
        }
    }
}