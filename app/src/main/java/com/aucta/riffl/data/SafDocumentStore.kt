package com.aucta.riffl.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
import android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID
import android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE
import android.provider.DocumentsContract.Document.MIME_TYPE_DIR
import androidx.core.net.toUri
import java.io.File
import java.io.FileNotFoundException

/**
 * [DocumentStore] over the Storage Access Framework. Ids are document URIs inside the folder the
 * user picked, whose persisted grant covers every read, move and rename: no per-file consent.
 */
class SafDocumentStore(private val context: Context) : DocumentStore {
    private val resolver = context.contentResolver

    override fun children(directory: String): List<Document> = saf(StorageException.PATH_NOT_ACCESSIBLE) {
        val dir = directory.toUri()
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(dir, DocumentsContract.getDocumentId(dir))
        val columns = arrayOf(COLUMN_DOCUMENT_ID, COLUMN_DISPLAY_NAME, COLUMN_MIME_TYPE)
        resolver.query(uri, columns, null, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = DocumentsContract.buildDocumentUriUsingTree(dir, cursor.getString(0)).toString()
                    add(Document(id, cursor.getString(1), cursor.getString(2) == MIME_TYPE_DIR))
                }
            }
        } ?: throw StorageException(StorageException.PATH_NOT_ACCESSIBLE)
    }

    override fun createDirectory(parent: String, name: String): String = saf(StorageException.PATH_NOT_ACCESSIBLE) {
        DocumentsContract.createDocument(resolver, parent.toUri(), MIME_TYPE_DIR, name)?.toString()
            ?: throw StorageException(StorageException.PATH_NOT_ACCESSIBLE)
    }

    override fun move(document: String, from: String, to: String): String = saf(StorageException.MOVE_FAILED) {
        DocumentsContract.moveDocument(resolver, document.toUri(), from.toUri(), to.toUri())?.toString()
            ?: throw StorageException(StorageException.MOVE_FAILED)
    }

    override fun rename(document: String, name: String): String = saf(StorageException.RENAME_FAILED) {
        // Null means the provider kept the same document id.
        (DocumentsContract.renameDocument(resolver, document.toUri(), name) ?: document.toUri()).toString()
    }

    override fun readTags(document: String): Tags = retrieve(document) {
        Tags(it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE), it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
    }

    override fun cover(document: String): ByteArray? = retrieve(document) { it.embeddedPicture }

    /**
     * jaudiotagger only edits files, so the tags are written into a private copy, which then
     * replaces the document's content. The document is only rewritten once the copy is complete.
     */
    override fun writeTags(document: String, extension: String, title: String, artist: String?) {
        val uri = document.toUri()
        val copy = File.createTempFile("tags", ".$extension", context.cacheDir)
        try {
            saf(StorageException.TAG_WRITE_FAILED) {
                resolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
                    ?: throw FileNotFoundException(document)
            }
            writeAudioTags(copy, title, artist)
            saf(StorageException.TAG_WRITE_FAILED) {
                resolver.openOutputStream(uri, "wt")?.use { output -> copy.inputStream().use { it.copyTo(output) } }
                    ?: throw FileNotFoundException(document)
            }
        } finally {
            copy.delete()
        }
    }

    private fun <T> retrieve(document: String, read: (MediaMetadataRetriever) -> T): T {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, document.toUri())
            return read(retriever)
        } finally {
            retriever.release()
        }
    }

    /** Turns provider failures into [StorageException]s: a lost grant, a missing file, or [fallback]. */
    private fun <T> saf(fallback: String, block: () -> T): T = try {
        block()
    } catch (e: StorageException) {
        throw e
    } catch (e: SecurityException) {
        throw StorageException(StorageException.PATH_NOT_ACCESSIBLE, e.message, e)
    } catch (e: FileNotFoundException) {
        throw StorageException(StorageException.FILE_NOT_FOUND, e.message, e)
    } catch (e: Exception) {
        throw StorageException(fallback, e.message, e)
    }
}

/**
 * Keeps the read/write grant on a folder picked with `ACTION_OPEN_DOCUMENT_TREE` across restarts,
 * and returns the folder's document URI: the id [SafDocumentStore] works with.
 */
fun Context.keepFolderAccess(tree: Uri): String {
    contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    return DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)).toString()
}
