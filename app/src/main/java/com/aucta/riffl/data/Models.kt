package com.aucta.riffl.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Mirrors the riffl-backend response bodies (see its README "API" section).

@Serializable
data class AudioFile(
    val path: String,
    val relativePath: String,
    val name: String,
    val title: String,
    val artist: String? = null,
    val extension: String,
    val size: Long,
    val modifiedAt: String,
)

@Serializable
data class ScanResult(
    val rootPath: String,
    val totalFiles: Int,
    val files: List<AudioFile>,
)

@Serializable
data class DirectoryEntry(val name: String, val path: String)

@Serializable
data class DirectoryListing(
    val path: String,
    val parent: String? = null,
    val directories: List<DirectoryEntry>,
)

/** The three sorting decisions accepted by `POST /action`. */
@Serializable
enum class Decision {
    @SerialName("keep") KEEP,

    /** Shown as "Archive" in the mobile UI: the file is set aside in `riffl/skip/`. */
    @SerialName("skip") SKIP,

    @SerialName("delete") DELETE,
    ;

    /** Folder under `riffl/` that holds the files sorted this way. */
    val folderName: String get() = name.lowercase()
}

@Serializable
data class UndoResult(val path: String, val action: Decision, val remaining: Int)

@Serializable
data class RenameResult(
    val path: String,
    val previousPath: String,
    val title: String,
    val artist: String? = null,
)
