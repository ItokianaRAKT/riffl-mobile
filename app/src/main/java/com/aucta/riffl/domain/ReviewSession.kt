package com.aucta.riffl.domain

import com.aucta.riffl.data.AudioFile
import com.aucta.riffl.data.Decision

data class Track(
    /** Absolute path on the server: the identity every endpoint takes. */
    val path: String,
    val title: String,
    val artist: String?,
    /** Folder relative to the scanned root, empty for files at the root. */
    val folder: String,
    val extension: String,
)

fun AudioFile.toTrack() = Track(
    path = path,
    title = title,
    artist = artist,
    // The backend may run on Windows, where relative paths use backslashes.
    folder = relativePath.take(relativePath.lastIndexOfAny(charArrayOf('/', '\\')).coerceAtLeast(0)),
    extension = extension,
)

/**
 * The client side of a sorting pass, as in the web app: tracks are reviewed in scan order and each
 * decision advances the cursor. The files themselves are moved by the backend.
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

    fun undo(): ReviewSession = copy(decisions = decisions.dropLast(1))

    /** Swaps in the current track after a rename (new path, title and artist). */
    fun replaceCurrent(track: Track): ReviewSession {
        check(!isComplete) { "No current track" }
        return copy(tracks = tracks.toMutableList().apply { set(index, track) })
    }
}
