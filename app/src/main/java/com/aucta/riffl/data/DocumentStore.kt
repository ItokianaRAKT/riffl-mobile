package com.aucta.riffl.data

import java.io.IOException

/** A file or folder inside the chosen music folder. [id] is the store's handle for it (a document URI on device). */
data class Document(val id: String, val name: String, val isDirectory: Boolean)

data class Tags(val title: String?, val artist: String?)

/**
 * The few filesystem operations Riffl needs. Every call blocks: run them off the main thread.
 * Failures are [StorageException]s.
 */
interface DocumentStore {
    fun children(directory: String): List<Document>
    fun createDirectory(parent: String, name: String): String

    /** Moves [document] out of [from] into [to] and returns its new id. */
    fun move(document: String, from: String, to: String): String

    /** Renames [document] and returns its new id. */
    fun rename(document: String, name: String): String
    fun readTags(document: String): Tags

    /** Writes [title], and [artist] unless null, into the tags of [document], whose file extension is [extension]. */
    fun writeTags(document: String, extension: String, title: String, artist: String?)

    /** Embedded cover art, if any. */
    fun cover(document: String): ByteArray?
}

/** A failed storage operation. [code] is a stable error code, shown to the user as a message. */
class StorageException(val code: String, message: String? = null, cause: Throwable? = null) :
    IOException(message ?: code, cause) {
    companion object {
        const val PATH_NOT_ACCESSIBLE = "PATH_NOT_ACCESSIBLE"
        const val FILE_NOT_FOUND = "FILE_NOT_FOUND"
        const val NAME_CONFLICT = "NAME_CONFLICT"
        const val MOVE_FAILED = "MOVE_FAILED"
        const val TITLE_MISSING = "TITLE_MISSING"
        const val TITLE_INVALID = "TITLE_INVALID"
        const val TITLE_TOO_LONG = "TITLE_TOO_LONG"
        const val TAG_WRITE_FAILED = "TAG_WRITE_FAILED"
        const val RENAME_FAILED = "RENAME_FAILED"
    }
}
