package com.aucta.riffl.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.data.RecentFolders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SourcesUiState(
    val folders: List<RecentFolder> = emptyList(),
    val selected: String? = null,
)

class SourcesViewModel(private val recents: RecentFolders) : ViewModel() {

    /** Explicit choice; without one, the most recent folder is selected. */
    private val selection = MutableStateFlow<String?>(null)

    val state: StateFlow<SourcesUiState> =
        combine(recents.folders, selection) { folders, selected ->
            SourcesUiState(
                folders = folders,
                selected = selected?.takeIf { s -> folders.any { it.path == s } } ?: folders.firstOrNull()?.path,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SourcesUiState(recents.folders.value, recents.folders.value.firstOrNull()?.path),
        )

    fun select(path: String) {
        selection.value = path
    }

    /** A folder picked with the system folder picker: becomes the first source and the selection. */
    fun choose(path: String) {
        recents.remember(path)
        selection.value = path
    }
}
