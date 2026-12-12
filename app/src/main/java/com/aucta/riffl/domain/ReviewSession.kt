package com.aucta.riffl.domain

import com.aucta.riffl.data.AudioFile
import com.aucta.riffl.data.Decision

data class Track(
    /** The file's identity: where it is read, moved and renamed. */
    val uri: String,
    /** Identity of the folder holding the file, where an undo puts it back. */
    val parent: String,
    /** File name with its extension. */
    val name: String,
    val title: String,
    val artist: String?,
    /** Folder relative to the scanned root, empty for files at the root. */
    val folder: String,
) {
    val extension: String get() = name.substringAfterLast('.', "")
}

fun AudioFile.toTrack() = Track(
    uri = path,
    parent = path.take(path.lastIndexOfAny(charArrayOf('/', '\\')).coerceAtLeast(0)),
    name = name,
    title = title,
    artist = artist,
    // The backend may run on Windows, where relative paths use backslashes.
    folder = relativePath.take(relativePath.lastIndexOfAny(charArrayOf('/', '\\')).coerceAtLeast(0)),
)

/**
 * A sorting pass, as in the web app: tracks are reviewed in scan order and each decision advances
 * the cursor. The files themselves are moved by [com.aucta.riffl.data.MusicLibrary].
 */
data class ReviewSession(
    val tracks: List<Track>,
    val decisions: List<Decision> = emptyList(),
) {
    val index: Int get() = decisions.size
    val current: Track? get() = tracks.getOrNull(index)
    val isComplete: Boolean get() = index >= tracks.size
    val canUndo: Boolean get() = decisions.isNotEmpty()

    fun count(decision: Decision): Int = decisions.count { it == decision }

    fun decide(decision: Decision): ReviewSession {
        check(!isComplete) { "No track left to decide on" }
        return copy(decisions = decisions + decision)
    }

    /**
     * A sorted file was put back as [track]: it becomes current again, replacing the previous
     * decision of this pass, or in front when it was sorted in an earlier pass.
     */
    fun restore(track: Track): ReviewSession =
        if (canUndo) {
            copy(tracks = tracks.toMutableList().apply { set(index - 1, track) }, decisions = decisions.dropLast(1))
        } else {
            copy(tracks = listOf(track) + tracks)
        }

    /** Swaps in the current track after a rename (new URI, name, title and artist). */
    fun replaceCurrent(track: Track): ReviewSession {
        check(!isComplete) { "No current track" }
        return copy(tracks = tracks.toMutableList().apply { set(index, track) })
    }
}
