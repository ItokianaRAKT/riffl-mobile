package com.aucta.riffl.data

import android.content.SharedPreferences
import android.net.Uri
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A folder the user picked before, with the audio file count from its last scan (null: never scanned).
 * [path] is the folder's document URI.
 */
@Serializable
data class RecentFolder(val path: String, val trackCount: Int? = null) {
    /** Where the folder is, as the system picker names it: `primary:Music/Rock`. */
    val location: String
        get() = Uri.decode(path).substringAfterLast("/document/")

    val name: String
        get() = location.trimEnd('/').substringAfterLast('/').substringAfterLast(':').ifEmpty { location }
}

/** The "sources" of the folder screen: folders picked before, most recent first. */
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

    private fun save(folders: List<RecentFolder>) {
        prefs.edit { putString(KEY, json.encodeToString(folders)) }
        _folders.value = folders
    }

    private companion object {
        // A new key: folders saved under "recent_folders" were backend paths, unusable on device.
        const val KEY = "device_folders"
        const val MAX = 6
    }
}
