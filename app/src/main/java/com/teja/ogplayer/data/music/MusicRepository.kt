package com.teja.ogplayer.data.music

import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class MusicRepository(
    private val context: Context
) {

    private val contentResolver =
        context.contentResolver

    private val exclusionManager =
        LibraryExclusionManager(context)

    suspend fun getAllSongs(
        includeExcluded: Boolean = false
    ): List<Song> = withContext(Dispatchers.IO) {

        val songs = mutableListOf<Song>()

        val collection =
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SAMPLERATE,
            MediaStore.MediaColumns.DISPLAY_NAME
        )

        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        val sortOrder =
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->

            val idColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media._ID
                )

            val titleColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.TITLE
                )

            val artistColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ARTIST
                )

            val albumColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM
                )

            val albumIdColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM_ID
                )

            val durationColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.DURATION
                )

            val mimeTypeColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.MIME_TYPE
                )

            val sampleRateColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.SAMPLERATE
                )

            val displayNameColumn =
                cursor.getColumnIndexOrThrow(
                    MediaStore.MediaColumns.DISPLAY_NAME
                )

            while (cursor.moveToNext()) {

                val id =
                    cursor.getLong(idColumn)

                val mediaStoreTitle =
                    cursor
                        .getString(titleColumn)
                        ?.trim()
                        .takeUnless {
                            it.isNullOrBlank() ||
                                    it.equals(
                                        "<unknown>",
                                        ignoreCase = true
                                    )
                        }
                        ?: "Unknown title"

                val mediaStoreArtist =
                    cursor
                        .getString(artistColumn)
                        ?.trim()
                        .takeUnless {
                            it.isNullOrBlank() ||
                                    it.equals(
                                        "<unknown>",
                                        ignoreCase = true
                                    )
                        }
                        ?: ""

                val mediaStoreAlbum =
                    cursor
                        .getString(albumColumn)
                        ?.trim()
                        .takeUnless {
                            it.isNullOrBlank() ||
                                    it.equals(
                                        "<unknown>",
                                        ignoreCase = true
                                    )
                        }
                        ?: ""

                val fileName =
                    cursor
                        .getString(displayNameColumn)
                        ?.trim()
                        .takeUnless {
                            it.isNullOrBlank()
                        }
                        ?: mediaStoreTitle

                val albumId =
                    cursor.getLong(albumIdColumn)

                val duration =
                    cursor.getLong(durationColumn)

                val mimeType =
                    cursor.getString(mimeTypeColumn)

                val sampleRate =
                    if (!cursor.isNull(sampleRateColumn)) {
                        cursor.getInt(sampleRateColumn)
                    } else {
                        null
                    }

                val contentUri =
                    MediaStore.Audio.Media.getContentUri(
                        MediaStore.VOLUME_EXTERNAL,
                        id
                    )

                songs.add(
                    Song(
                        id = id,
                        title = mediaStoreTitle,
                        artist = mediaStoreArtist,
                        album = mediaStoreAlbum,
                        fileName = fileName,
                        albumId = albumId,
                        duration = duration,
                        contentUri = contentUri,
                        mimeType = mimeType,
                        bitDepth = null,
                        sampleRate = sampleRate
                    )
                )
            }
        }

        if (includeExcluded) {
            songs
        } else {
            val excludedSongIds =
                exclusionManager.getExcludedSongIds()

            songs.filter { song ->
                song.id !in excludedSongIds
            }
        }
    }
    fun excludeSongs(songIds: Set<Long>) {
        exclusionManager.excludeSongs(songIds)
    }

    suspend fun createDeleteRequest(
        songIds: Set<Long>
    ): IntentSender? {

        if (songIds.isEmpty()) {
            return null
        }

        val songs =
            getAllSongs(
                includeExcluded = true
            )

        val uris =
            songs
                .filter { song ->
                    song.id in songIds
                }
                .map { song ->
                    song.contentUri
                }

        if (uris.isEmpty()) {
            return null
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MediaStore
                .createDeleteRequest(
                    contentResolver,
                    uris
                )
                .intentSender
        } else {
            null
        }
    }

    suspend fun findDuplicateGroups(
        onProgress: (Int) -> Unit = {}
    ): List<DuplicateGroup> =
        withContext(Dispatchers.IO) {

            val songs = getAllSongs(includeExcluded = true)

            if (songs.isEmpty()) {
                onProgress(100)
                return@withContext emptyList()
            }

            val groupedSongs =
                mutableMapOf<String, MutableList<Song>>()

            songs.forEachIndexed { index, song ->

                val baseFileName =
                    song.fileName
                        .substringBeforeLast(
                            ".",
                            missingDelimiterValue = song.fileName
                        )
                        .trim()
                        .lowercase()

                groupedSongs
                    .getOrPut(baseFileName) {
                        mutableListOf()
                    }
                    .add(song)

                val progress =
                    ((index + 1) * 100) / songs.size

                if (
                    progress != 0 &&
                    (progress % 2 == 0 || progress == 100)
                ) {
                    onProgress(progress)
                }
            }

            groupedSongs
                .filter { (_, group) ->
                    group.size > 1
                }
                .map { (fileName, group) ->

                    val duplicateFiles =
                        group.map { song ->

                            val sizeBytes =
                                try {
                                    contentResolver
                                        .openAssetFileDescriptor(
                                            song.contentUri,
                                            "r"
                                        )
                                        ?.use {
                                            it.length
                                        }
                                        ?: 0L
                                } catch (_: Exception) {
                                    0L
                                }

                            DuplicateFile(
                                song = song,
                                sizeBytes = sizeBytes
                            )
                        }

                    DuplicateGroup(
                        fileName = fileName,
                        files = duplicateFiles
                    )
                }
        }

    suspend fun getRecentlyAddedIds(limit: Int = 80): List<Long> =
        withContext(Dispatchers.IO) {
            val ids = mutableListOf<Long>()

            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                while (cursor.moveToNext() && ids.size < limit) {
                    ids.add(cursor.getLong(idColumn))
                }
            }

            ids
        }

    suspend fun getAlbumYears(): Map<Long, Int> = withContext(Dispatchers.IO) {
        val map = HashMap<Long, Int>()

        runCatching {
            contentResolver.query(
                MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.Audio.Albums._ID,
                    MediaStore.Audio.Albums.FIRST_YEAR
                ),
                null, null, null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums._ID)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Albums.FIRST_YEAR)
                while (cursor.moveToNext()) {
                    map[cursor.getLong(idCol)] = cursor.getInt(yearCol)
                }
            }
        }

        map
    }
}
