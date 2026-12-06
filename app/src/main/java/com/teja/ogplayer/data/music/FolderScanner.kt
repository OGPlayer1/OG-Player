package com.teja.ogplayer.data.music

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger

object FolderScanner {

    private const val PREF = "og_player_folders"
    private const val KEY = "tree_uris"

    private val audioExtensions = setOf(
        "mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma", "alac", "amr"
    )

    fun savedTrees(context: Context): List<Uri> =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet())
            .orEmpty()
            .map { Uri.parse(it) }

    fun addTree(context: Context, uri: Uri) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY, emptySet()).orEmpty() + uri.toString()
        prefs.edit().putStringSet(KEY, updated).apply()
    }

    // "primary:Music/New" -> /storage/emulated/0/Music/New
    private fun docIdToPath(docId: String): String {
        val volume = docId.substringBefore(':')
        val relative = docId.substringAfter(':', "")
        return if (volume == "primary") "/storage/emulated/0/$relative"
        else "/storage/$volume/$relative"
    }

    private fun collectAudioPaths(context: Context, tree: Uri): List<String> {
        val result = mutableListOf<String>()

        runCatching {
            val resolver = context.contentResolver
            val stack = ArrayDeque<String>()
            stack.add(DocumentsContract.getTreeDocumentId(tree))

            while (stack.isNotEmpty()) {
                val parentId = stack.removeLast()
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)

                resolver.query(
                    children,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME
                    ),
                    null, null, null
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0) ?: continue
                        val mime = cursor.getString(1).orEmpty()
                        val name = cursor.getString(2).orEmpty()

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            stack.add(id)
                        } else if (
                            mime.startsWith("audio/") ||
                            name.substringAfterLast('.', "").lowercase() in audioExtensions
                        ) {
                            result.add(docIdToPath(id))
                        }
                    }
                }
            }
        }

        return result
    }

    /** Scans audio files in the specified folders and adds them to MediaStore. */
    suspend fun scan(context: Context, trees: List<Uri>) {
        withContext(Dispatchers.IO) {
            val paths = trees
                .flatMap { collectAudioPaths(context, it) }
                .distinct()
                .toTypedArray()

            if (paths.isEmpty()) return@withContext

            val done = CompletableDeferred<Unit>()
            val counter = AtomicInteger(0)

            MediaScannerConnection.scanFile(
                context.applicationContext,
                paths,
                null
            ) { _, _ ->
                if (counter.incrementAndGet() >= paths.size) done.complete(Unit)
            }

            withTimeoutOrNull(25_000L) { done.await() }
        }
    }
}