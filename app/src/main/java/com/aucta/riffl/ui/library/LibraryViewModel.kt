package com.aucta.riffl.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.DirectoryListing
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.data.ServerSettings
import com.aucta.riffl.data.parseServerUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val serverUrl: String,
    val listing: DirectoryListing? = null,
    val loading: Boolean = true,
    val error: ApiException? = null,
    val server: ServerEditState? = null,
)

/** The server-address sheet, when open. */
data class ServerEditState(
    val connecting: Boolean = false,
    val invalid: Boolean = false,
    val error: ApiException? = null,
)

class LibraryViewModel(
    private val api: RifflApi,
    private val settings: ServerSettings,
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState(serverUrl = settings.url.value.displayed()))
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        open(null)
    }

    /** Shows the subfolders of [path]; `null` asks the server for its home directory. */
    fun open(path: String?) {
        loadJob?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val listing = api.directories(path)
                _state.update { it.copy(listing = listing, loading = false) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e) }
            }
        }
    }

    fun retry() = open(_state.value.listing?.path)

    fun editServer() = _state.update { it.copy(server = ServerEditState()) }

    fun dismissServer() = _state.update { it.copy(server = null) }

    fun connect(input: String) {
        val url = parseServerUrl(input)
        if (url == null) {
            _state.update { it.copy(server = ServerEditState(invalid = true)) }
            return
        }
        _state.update { it.copy(server = ServerEditState(connecting = true)) }
        viewModelScope.launch {
            try {
                api.health(url)
            } catch (e: ApiException) {
                _state.update { it.copy(server = ServerEditState(error = e)) }
                return@launch
            }
            settings.save(url)
            // Folder paths belong to the previous server: start over from the new one's home.
            _state.update { LibraryUiState(serverUrl = url.displayed()) }
            open(null)
        }
    }

    private fun okhttp3.HttpUrl.displayed() = "$host:$port"
}
