package com.aucta.riffl.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.DirectoryListing
import com.aucta.riffl.data.RifflApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowseUiState(
    val listing: DirectoryListing? = null,
    val loading: Boolean = true,
    val error: ApiException? = null,
)

/** Walks the server's folders through `GET /files/directories`. */
class BrowseViewModel(private val api: RifflApi) : ViewModel() {

    private val _state = MutableStateFlow(BrowseUiState())
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()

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
}
