package com.aucta.riffl.data

import com.aucta.riffl.domain.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A sorted file: enough to put it back where it was. */
data class Move(
    /** The chosen music folder. */
    val root: String,
    /** The file, now inside `riffl/<decision>/`. */
    val document: String,
    val sortedFolder: String,
    /** The folder it came from. */
    val parent: String,
    val name: String,
    /** [Track.folder] before the move. */
    val folder: String,
    val decision: Decision,
)

/**
 * Riffl's file organization on device storage, as in the web app: the chosen folder gets a
 * `riffl/` folder holding `keep/`, `skip/` and `delete/`, and every decision moves the file there.
 * Nothing is ever erased; `delete/` only holds files for the user to remove later.
 */
class MusicLibrary(private val store: DocumentStore) {

    /** Creates `riffl/keep`, `riffl/skip` and `riffl/delete` in [root] when missing. */
    suspend fun prepare(root: String) {
        io { sortedFolders(root) }
    }

    /** Audio files under [root], by name, leaving out `riffl/` folders (already sorted) and hidden ones. */
    suspend fun scan(root: String): List<Track> = io {
        sortedFolders(root)
        buildList { collect(root, "", this) }
    }

    /** Moves [track] into `riffl/<decision>/` of [root]; the returned move undoes it. */
    suspend fun sort(root: String, track: Track, decision: Decision): Move = io {
        val target = sortedFolders(root).getValue(decision)
        requireFreeName(target, track.name)
        Move(root, store.move(track.uri, track.parent, target), target, track.parent, track.name, track.folder, decision)
    }

    /** Puts a sorted file back where it was and returns it as a track again. */
    suspend fun restore(move: Move): Track = io {
        requireFreeName(move.parent, move.name)
        val uri = store.move(move.document, move.sortedFolder, move.parent)
        track(Document(uri, move.name, isDirectory = false), move.parent, move.folder)
    }

    /**
     * Writes the title, and [artist] unless null, into the tags, then renames the file after the
     * title, keeping its extension. Same rules as the backend's rename.
     */
    suspend fun rename(track: Track, title: String, artist: String?): Track = io {
        val clean = title.trim()
        val name = if (track.extension.isEmpty()) clean else "$clean.${track.extension}"
        checkTitle(clean, name)
        if (store.children(track.parent).any { it.id != track.uri && it.name.equals(name, ignoreCase = true) }) {
            throw StorageException(StorageException.NAME_CONFLICT, "$name already exists")
        }
        store.writeTags(track.uri, track.extension, clean, artist)
        val uri = if (name == track.name) track.uri else store.rename(track.uri, name)
        track.copy(uri = uri, name = name, title = clean, artist = artist ?: track.artist)
    }

    suspend fun cover(track: Track): ByteArray? = io { runCatching { store.cover(track.uri) }.getOrNull() }

    private fun collect(directory: String, folder: String, into: MutableList<Track>) {
        for (doc in store.children(directory).sortedBy { it.name.lowercase() }) {
            when {
                doc.name.startsWith(".") -> Unit
                doc.isDirectory -> if (doc.name != SORTED_FOLDER) collect(doc.id, folder.child(doc.name), into)
                doc.name.substringAfterLast('.', "").lowercase() in AUDIO_EXTENSIONS -> into += track(doc, directory, folder)
            }
        }
    }

    private fun track(doc: Document, parent: String, folder: String): Track {
        // An unreadable tag must not stop the scan: fall back to the file name, as the backend does.
        val tags = runCatching { store.readTags(doc.id) }.getOrNull()
        return Track(
            uri = doc.id,
            parent = parent,
            name = doc.name,
            title = tags?.title?.takeIf { it.isNotBlank() } ?: doc.name.substringBeforeLast('.'),
            artist = tags?.artist?.takeIf { it.isNotBlank() },
            folder = folder,
        )
    }

    private fun sortedFolders(root: String): Map<Decision, String> {
        val riffl = directory(root, SORTED_FOLDER)
        return Decision.entries.associateWith { directory(riffl, it.folderName) }
    }

    private fun directory(parent: String, name: String): String =
        store.children(parent).firstOrNull { it.isDirectory && it.name == name }?.id
            ?: store.createDirectory(parent, name)

    // Shared storage is case-insensitive, and a move must never replace another file.
    private fun requireFreeName(directory: String, name: String) {
        if (store.children(directory).any { it.name.equals(name, ignoreCase = true) }) {
            throw StorageException(StorageException.NAME_CONFLICT, "$name already exists")
        }
    }

    private fun checkTitle(title: String, fileName: String) {
        val code = when {
            title.isEmpty() -> StorageException.TITLE_MISSING
            // Path separators and "..", plus what shared storage would silently replace with "_".
            ".." in title || title.any { it < ' ' || it in FORBIDDEN_CHARACTERS } -> StorageException.TITLE_INVALID
            fileName.toByteArray().size > MAX_FILE_NAME_BYTES -> StorageException.TITLE_TOO_LONG
            else -> return
        }
        throw StorageException(code)
    }

    private fun String.child(name: String) = if (isEmpty()) name else "$this/$name"

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    companion object {
        const val SORTED_FOLDER = "riffl"
        private const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"
        private const val MAX_FILE_NAME_BYTES = 255
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "mp4", "wav", "ogg", "flac")
    }
}
