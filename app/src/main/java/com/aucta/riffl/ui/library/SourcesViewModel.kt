package com.aucta.riffl.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.data.ServerSettings
import com.aucta.riffl.data.parseServerUrl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.HttpUrl

data class SourcesUiState(
    val serverUrl: String,
    val folders: List<RecentFolder> = emptyList(),
    val selected: String? = null,
    val server: ServerEditState? = null,
)

/** The server-address sheet, when open. */
data class ServerEditState(
    val connecting: Boolean = false,
    val invalid: Boolean = false,
    val error: ApiException? = null,
)

class SourcesViewModel(
    private val api: RifflApi,
    private val settings: ServerSettings,
    private val recents: RecentFolders,
) : ViewModel() {

    /** Explicit choice; without one, the most recent folder is selected. */
    private val selection = MutableStateFlow<String?>(null)
    private val server = MutableStateFlow<ServerEditState?>(null)

    val state: StateFlow<SourcesUiState> =
        combine(settings.url, recents.folders, selection, server) { url, folders, selected, server ->
            SourcesUiState(
                serverUrl = url.displayed(),
                folders = folders,
                selected = selected?.takeIf { s -> folders.any { it.path == s } } ?: folders.firstOrNull()?.path,
                server = server,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SourcesUiState(settings.url.value.displayed(), recents.folders.value, recents.folders.value.firstOrNull()?.path),
        )

    fun select(path: String) {
        selection.value = path
    }

    /** A folder picked in the browser: becomes the first source and the selection. */
    fun choose(path: String) {
        recents.remember(path)
        selection.value = path
    }

    fun editServer() {
        server.value = ServerEditState()
    }

    fun dismissServer() {
        server.value = null
    }

    fun connect(input: String) {
        val url = parseServerUrl(input)
        if (url == null) {
            server.value = ServerEditState(invalid = true)
            return
        }
        server.value = ServerEditState(connecting = true)
        viewModelScope.launch {
            try {
                api.health(url)
            } catch (e: ApiException) {
                server.value = ServerEditState(error = e)
                return@launch
            }
            // Folder paths belong to the previous server.
            if (url != settings.url.value) recents.clear()
            settings.save(url)
            server.value = null
        }
    }

    private fun HttpUrl.displayed() = "$host:$port"
}
