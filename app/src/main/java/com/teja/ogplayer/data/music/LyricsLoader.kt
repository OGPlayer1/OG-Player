package com.teja.ogplayer.data.music

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val synced: Boolean) {
    val isEmpty get() = lines.isEmpty()
    companion object { val EMPTY = Lyrics(emptyList(), false) }
}

object LyricsLoader {

    private val cache = LruCache<Long, Lyrics>(40)

    suspend fun load(context: Context, song: Song, path: String?): Lyrics {
        synchronized(cache) { cache.get(song.id) }?.let { return it }

        val result = withContext(Dispatchers.IO) {
            val custom = File(context.filesDir, "lyrics/${song.id}.lrc")
            if (custom.isFile) {
                runCatching { parse(custom.readText()) }.getOrNull()
                    ?.takeIf { !it.isEmpty }?.let { return@withContext it }
            }

            val embedded = runCatching { readEmbedded(context, song) }
                .getOrNull()?.let { parse(it) } ?: Lyrics.EMPTY

            if (embedded.synced) {
                embedded
            } else {
                val side = readSidecar(path)?.let { parse(it) } ?: Lyrics.EMPTY
                if (!side.isEmpty) side else embedded
            }
        }

        synchronized(cache) { cache.put(song.id, result) }
        return result
    }

    fun invalidate(id: Long) { synchronized(cache) { cache.remove(id) } }

    private fun readSidecar(path: String?): String? {
        if (path == null) return null
        val base = path.substringBeforeLast('.')
        return runCatching {
            listOf("$base.lrc", "$base.LRC").map { File(it) }
                .firstOrNull { it.isFile }?.readText()
        }.getOrNull()
    }

    // ───────── Embedded tags ─────────

    private fun readEmbedded(context: Context, song: Song): String? {
        context.contentResolver.openFileDescriptor(song.contentUri, "r")?.use { pfd ->
            val ch = FileInputStream(pfd.fileDescriptor).channel
            val head = ch.readAt(0, 10) ?: return null

            return when {
                String(head, 0, 3, Charsets.ISO_8859_1) == "ID3" -> id3(ch, head)
                String(head, 0, 4, Charsets.ISO_8859_1) == "fLaC" -> flac(ch)
                String(head, 4, 4, Charsets.ISO_8859_1) == "ftyp" -> mp4(ch, 0L, ch.size())
                else -> null
            }
        }
        return null
    }

    private fun FileChannel.readAt(pos: Long, n: Int): ByteArray? {
        if (n < 0 || n > 64 * 1024 * 1024) return null
        val buf = ByteBuffer.allocate(n)
        var p = pos
        while (buf.hasRemaining()) {
            val r = read(buf, p)
            if (r <= 0) return null
            p += r
        }
        return buf.array()
    }

    private fun be32(b: ByteArray, o: Int) =
        ((b[o].toInt() and 255) shl 24) or ((b[o + 1].toInt() and 255) shl 16) or
                ((b[o + 2].toInt() and 255) shl 8) or (b[o + 3].toInt() and 255)

    private fun synch(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0x7F) shl 21) or ((b[o + 1].toInt() and 0x7F) shl 14) or
                ((b[o + 2].toInt() and 0x7F) shl 7) or (b[o + 3].toInt() and 0x7F)

    private fun id3(ch: FileChannel, h: ByteArray): String? {
        val ver = h[3].toInt()
        if (ver < 3) return null

        val flags = h[5].toInt()
        val end = 10L + synch(h, 6)
        var pos = 10L

        if (flags and 0x40 != 0) {
            val eh = ch.readAt(pos, 4) ?: return null
            pos += if (ver == 4) synch(eh, 0) else be32(eh, 0) + 4
        }

        while (pos + 10 <= end) {
            val fh = ch.readAt(pos, 10) ?: return null
            if (fh[0].toInt() == 0) break

            val id = String(fh, 0, 4, Charsets.ISO_8859_1)
            val size = if (ver == 4) synch(fh, 4) else be32(fh, 4)
            if (size <= 0) break

            if (id == "USLT") {
                var body = ch.readAt(pos + 10, size) ?: return null
                if (ver == 4 && (fh[9].toInt() and 1) != 0 && body.size > 4) {
                    body = body.copyOfRange(4, body.size)
                }
                decodeUslt(body)?.let { return it }
            }
            pos += 10 + size
        }
        return null
    }

    private fun decodeUslt(b: ByteArray): String? {
        if (b.size < 5) return null
        val enc = b[0].toInt()
        val wide = enc == 1 || enc == 2
        var i = 4

        if (wide) {
            while (i + 1 < b.size && !(b[i].toInt() == 0 && b[i + 1].toInt() == 0)) i += 2
            i += 2
        } else {
            while (i < b.size && b[i].toInt() != 0) i++
            i++
        }
        if (i >= b.size) return null

        val cs = when (enc) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(b, i, b.size - i, cs).trim('\u0000').trim()
    }

    private fun flac(ch: FileChannel): String? {
        var pos = 4L
        while (true) {
            val h = ch.readAt(pos, 4) ?: return null
            val last = h[0].toInt() and 0x80 != 0
            val type = h[0].toInt() and 0x7F
            val len = ((h[1].toInt() and 255) shl 16) or
                    ((h[2].toInt() and 255) shl 8) or (h[3].toInt() and 255)

            if (type == 4) {
                val b = ch.readAt(pos + 4, len) ?: return null
                return vorbis(b)
            }
            pos += 4 + len
            if (last) return null
        }
    }

    private fun vorbis(b: ByteArray): String? {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        val vendor = bb.int
        bb.position(bb.position() + vendor)
        val count = bb.int
        var plain: String? = null

        repeat(count) {
            if (bb.remaining() < 4) return plain
            val len = bb.int
            if (len < 0 || len > bb.remaining()) return plain
            val str = String(b, bb.position(), len, Charsets.UTF_8)
            bb.position(bb.position() + len)

            val key = str.substringBefore('=').uppercase()
            val value = str.substringAfter('=', "")
            when (key) {
                "SYNCEDLYRICS", "LYRICS_SYNCED" -> return value
                "LYRICS", "UNSYNCEDLYRICS" -> if (plain == null) plain = value
            }
        }
        return plain
    }

    private fun mp4(ch: FileChannel, start: Long, end: Long): String? {
        var pos = start
        while (pos + 8 <= end) {
            val h = ch.readAt(pos, 8) ?: return null
            var size = be32(h, 0).toLong() and 0xFFFFFFFFL
            val type = String(h, 4, 4, Charsets.ISO_8859_1)
            var header = 8

            if (size == 1L) {
                val ex = ch.readAt(pos + 8, 8) ?: return null
                size = ByteBuffer.wrap(ex).long
                header = 16
            } else if (size == 0L) {
                size = end - pos
            }
            if (size < header) return null

            val bodyStart = pos + header
            val boxEnd = pos + size

            when (type) {
                "moov", "udta", "ilst" -> mp4(ch, bodyStart, boxEnd)?.let { return it }
                "meta" -> mp4(ch, bodyStart + 4, boxEnd)?.let { return it }
                "\u00A9lyr" -> {
                    val d = ch.readAt(bodyStart, 16) ?: return null
                    val dataSize = be32(d, 0)
                    val text = ch.readAt(bodyStart + 16, dataSize - 16) ?: return null
                    return String(text, Charsets.UTF_8)
                }
            }
            pos = boxEnd
        }
        return null
    }

    // ───────── Parsing ─────────

    private val timeTag = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metaTag = Regex("""^\[[a-zA-Z]+:.*]$""")

    private fun parse(raw: String): Lyrics {
        val synced = mutableListOf<LyricLine>()
        val plain = mutableListOf<String>()

        raw.replace("\r", "").lines().forEach { line ->
            val matches = timeTag.findAll(line).toList()
            if (matches.isEmpty()) {
                val t = line.trim()
                if (t.isNotEmpty() && !metaTag.matches(t)) plain.add(t)
            } else {
                val text = line.substring(matches.last().range.last + 1).trim()
                matches.forEach { m ->
                    val min = m.groupValues[1].toLong()
                    val sec = m.groupValues[2].toLong()
                    val frac = m.groupValues[3]
                    val ms = when (frac.length) {
                        0 -> 0L
                        1 -> frac.toLong() * 100
                        2 -> frac.toLong() * 10
                        else -> frac.take(3).toLong()
                    }
                    synced.add(LyricLine(min * 60000 + sec * 1000 + ms, text))
                }
            }
        }

        return if (synced.isNotEmpty()) {
            Lyrics(synced.sortedBy { it.timeMs }, true)
        } else {
            Lyrics(plain.map { LyricLine(0L, it) }, false)
        }
    }
}