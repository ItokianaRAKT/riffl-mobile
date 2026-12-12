package com.aucta.riffl.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A folder the user picked before, with the audio file count from its last scan (null: never scanned). */
@Serializable
data class RecentFolder(val path: String, val trackCount: Int? = null) {
    val name: String
        get() = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\').ifEmpty { path }
}

/**
 * The "sources" of the folder screen. The backend has no notion of saved folders, so they live on
 * the device. Folder paths belong to one server, so the list is cleared when the server changes.
 */
class RecentFolders(private val prefs: SharedPreferences) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _folders = MutableStateFlow(
        prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString<List<RecentFolder>>(it) }.getOrNull() }
            ?: emptyList(),
    )
    val folders: StateFlow<List<RecentFolder>> = _folders.asStateFlow()

    /** Moves [path] to the top; a null [trackCount] keeps the previously known one. */
    fun remember(path: String, trackCount: Int? = null) {
        val previous = _folders.value.firstOrNull { it.path == path }
        val updated = listOf(RecentFolder(path, trackCount ?: previous?.trackCount)) +
            _folders.value.filter { it.path != path }
        save(updated.take(MAX))
    }

    fun clear() = save(emptyList())

    private fun save(folders: List<RecentFolder>) {
        prefs.edit { putString(KEY, json.encodeToString(folders)) }
        _folders.value = folders
    }

    private companion object {
        const val KEY = "recent_folders"
        const val MAX = 6
    }
}
