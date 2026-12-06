package com.teja.ogplayer.data.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Properties
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.launch

data class SongMetadata(
    val artwork: Bitmap? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val mimeType: String? = null,
    val bitDepth: Int? = null,
    val sampleRate: Int? = null
)

object SongMetadataLoader {

    // Thumbnails only: small bitmaps => many more fit in memory cache.
    private const val MAX_ARTWORK_SIZE = 320
    private val DISK_CACHE_LIMIT: Long
        get() = com.teja.ogplayer.data.settings.AppSettings.cacheLimitMb * 1024L * 1024L
    private const val TRIM_EVERY_N_WRITES = 100

    private val diskPermits = Semaphore(4)
    private val extractPermits = Semaphore(2)
    private val keyCache = java.util.concurrent.ConcurrentHashMap<Long, String>()
    private val writeCount = AtomicInteger(0)
    private val trimmedOnce = AtomicBoolean(false)



    private val cache = object : LruCache<String, SongMetadata>(
        (Runtime.getRuntime().maxMemory() / 1024 / 4)
            .toInt()
            .coerceAtLeast(4096)
    ) {
        override fun sizeOf(key: String, value: SongMetadata): Int {
            return ((value.artwork?.allocationByteCount ?: 0) / 1024)
                .coerceAtLeast(1)
        }
    }

    private fun cacheKey(song: Song): String =
        keyCache.getOrPut(song.id) {
            val input = "${song.contentUri}|${song.title}|${song.artist}|${song.album}"
            MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }

    private fun diskDirectory(context: Context): File {
        return File(context.applicationContext.filesDir, "artwork_cache")
            .apply { if (!exists()) mkdirs() }
    }

    /** Memory-only lookup. Safe to call from composition. */
    fun peek(song: Song): SongMetadata? = synchronized(cache) {
        cache.get(cacheKey(song))
    }

    suspend fun load(context: Context, song: Song): SongMetadata {
        peek(song)?.let { return it }

        return withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val key = cacheKey(song)

            diskPermits.withPermit {
                readDiskCache(appContext, key, song)
            }?.let { cached ->
                synchronized(cache) { cache.put(key, cached) }
                return@withContext cached
            }

            extractPermits.withPermit {
                synchronized(cache) { cache.get(key) }
                    ?.let { return@withPermit it }

                val extracted = extract(appContext, song)
                val result = extracted ?: fallback(song)

                synchronized(cache) { cache.put(key, result) }

                if (extracted != null) {
                    writeDiskCache(appContext, key, extracted)
                    trimDiskCacheIfNeeded(appContext)
                }

                result
            }
        }
    }

    /** Loads visible-first songs into memory in parallel. */
    suspend fun warmUp(context: Context, songs: List<Song>) {
        kotlinx.coroutines.coroutineScope {
            songs.distinctBy { it.id }.forEach { song ->
                if (peek(song) == null) {
                    launch { load(context, song) }
                }
            }
        }
    }

    /**
     * Background warm-up: writes missing artwork to DISK only
     * (not to memory), one song at a time.
     */
    suspend fun prefetch(context: Context, songs: List<Song>) {
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val existing = diskDirectory(appContext)
                .list()
                ?.toHashSet()
                ?: hashSetOf()

            for (song in songs) {
                ensureActive()

                val key = cacheKey(song)
                if ("$key.properties" in existing) continue

                extractPermits.withPermit {
                    extract(appContext, song)?.let { extracted ->
                        writeDiskCache(appContext, key, extracted)
                        trimDiskCacheIfNeeded(appContext)
                    }
                }
            }
        }
    }

    private fun fallback(song: Song) = SongMetadata(
        title = song.title,
        artist = song.artist,
        album = song.album,
        mimeType = song.mimeType,
        bitDepth = song.bitDepth,
        sampleRate = song.sampleRate
    )

    private fun extract(context: Context, song: Song): SongMetadata? {
        return runCatching {
            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(context, song.contentUri)

                val artwork = retriever.embeddedPicture?.let { bytes ->
                    decodeSampledBitmap(bytes, MAX_ARTWORK_SIZE)
                }

                val title = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_TITLE
                ) ?: song.title

                val artist = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ARTIST
                ) ?: song.artist

                val album = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ALBUM
                ) ?: song.album

                val sampleRate = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_SAMPLERATE
                )?.toIntOrNull() ?: song.sampleRate

                val bitDepth = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE
                    )?.toIntOrNull() ?: song.bitDepth
                } else {
                    song.bitDepth
                }

                SongMetadata(
                    artwork = artwork,
                    title = title,
                    artist = artist,
                    album = album,
                    mimeType = song.mimeType,
                    bitDepth = bitDepth,
                    sampleRate = sampleRate
                )
            } finally {
                retriever.release()
            }
        }.getOrNull()
    }

    private fun readDiskCache(
        context: Context,
        key: String,
        song: Song
    ): SongMetadata? {
        return runCatching {
            val directory = diskDirectory(context)
            val metadataFile = File(directory, "$key.properties")

            if (!metadataFile.isFile) return null

            val properties = Properties()
            metadataFile.inputStream().use { properties.load(it) }

            val artworkFile = File(directory, "$key.jpg")
            val hasArtwork = properties.getProperty("hasArtwork") == "true"

            if (hasArtwork && !artworkFile.isFile) return null

            val artwork = if (hasArtwork) {
                decodeSampledFile(artworkFile.absolutePath, MAX_ARTWORK_SIZE)
                    ?: return null
            } else {
                null
            }

            SongMetadata(
                artwork = artwork,
                title = properties.getProperty("title").orEmpty()
                    .ifEmpty { song.title },
                artist = properties.getProperty("artist").orEmpty()
                    .ifEmpty { song.artist },
                album = properties.getProperty("album").orEmpty()
                    .ifEmpty { song.album },
                mimeType = song.mimeType,
                bitDepth = properties.getProperty("bitDepth")
                    ?.toIntOrNull() ?: song.bitDepth,
                sampleRate = properties.getProperty("sampleRate")
                    ?.toIntOrNull() ?: song.sampleRate
            )
        }.getOrNull()
    }

    private fun writeDiskCache(
        context: Context,
        key: String,
        metadata: SongMetadata
    ) {
        runCatching {
            val directory = diskDirectory(context)
            val artworkFile = File(directory, "$key.jpg")
            val tempArtwork = File(directory, "$key.tmp.jpg")
            val metadataFile = File(directory, "$key.properties")
            val tempMetadata = File(directory, "$key.tmp.properties")

            val hasArtwork = metadata.artwork?.let { bitmap ->
                val saved = tempArtwork.outputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
                }

                if (saved) {
                    if (artworkFile.exists()) artworkFile.delete()
                    tempArtwork.renameTo(artworkFile)
                } else {
                    tempArtwork.delete()
                    false
                }
            } ?: false

            val properties = Properties().apply {
                setProperty("hasArtwork", hasArtwork.toString())
                setProperty("title", metadata.title.orEmpty())
                setProperty("artist", metadata.artist.orEmpty())
                setProperty("album", metadata.album.orEmpty())
                setProperty("bitDepth", metadata.bitDepth?.toString().orEmpty())
                setProperty("sampleRate", metadata.sampleRate?.toString().orEmpty())
            }

            tempMetadata.outputStream().use { output ->
                properties.store(output, "OG Player song metadata")
            }

            if (metadataFile.exists()) metadataFile.delete()
            tempMetadata.renameTo(metadataFile)
        }
    }

    private fun trimDiskCacheIfNeeded(context: Context) {
        val firstTime = trimmedOnce.compareAndSet(false, true)
        val periodic = writeCount.incrementAndGet() % TRIM_EVERY_N_WRITES == 0
        if (!firstTime && !periodic) return

        runCatching {
            val directory = diskDirectory(context)
            val files = directory.listFiles()?.toMutableList() ?: return
            var totalSize = files.sumOf { it.length() }

            if (totalSize <= DISK_CACHE_LIMIT) return

            val entries = files
                .filter { it.name.endsWith(".properties") }
                .sortedBy { it.lastModified() }

            for (entry in entries) {
                if (totalSize <= DISK_CACHE_LIMIT) break

                val key = entry.name.removeSuffix(".properties")
                val artworkFile = File(directory, "$key.jpg")

                totalSize -= entry.length()
                entry.delete()

                if (artworkFile.exists()) {
                    totalSize -= artworkFile.length()
                    artworkFile.delete()
                }
            }
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDown(bitmap: Bitmap, maxSize: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSize) return bitmap

        val scale = maxSize.toFloat() / largest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun decodeSampledFile(path: String, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxSize)
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        return BitmapFactory.decodeFile(path, options)?.let { scaleDown(it, maxSize) }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxSize)
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?.let { scaleDown(it, maxSize) }
    }

    fun clearMemoryCache() {
        synchronized(cache) { cache.evictAll() }
    }

    fun trimNow(context: Context) { trimmedOnce.set(false); trimDiskCacheIfNeeded(context) }

    fun clearAll(context: Context) {
        clearMemoryCache()
        diskDirectory(context).listFiles()?.forEach { it.delete() }
    }
}