package com.aucta.riffl.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.Decision
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.domain.ReviewSession
import com.aucta.riffl.domain.toTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionUiState(
    val folderPath: String,
    val loading: Boolean = true,
    val loadError: ApiException? = null,
    val session: ReviewSession? = null,
    /** A sort, undo or rename request is in flight; further ones are ignored meanwhile. */
    val busy: Boolean = false,
    /** Last failed action, shown once in a snackbar. */
    val actionError: ApiException? = null,
    val coverUrl: String? = null,
    /** The title/artist sheet, when open. */
    val editor: EditorState? = null,
)

data class EditorState(val saving: Boolean = false, val titleMissing: Boolean = false, val error: ApiException? = null)

class SessionViewModel(
    folderPath: String,
    private val api: RifflApi,
    private val player: AudioPlayback,
    private val recents: RecentFolders,
) : ViewModel() {

    private val _state = MutableStateFlow(SessionUiState(folderPath))
    val state: StateFlow<SessionUiState> = _state.asStateFlow()
    val playback: StateFlow<PlaybackState> = player.state

    init {
        // Same rule as the web app: a track listened to the end is skipped ("archived").
        player.onEnded = { decide(Decision.SKIP) }
        load()
        viewModelScope.launch {
            player.state.distinctUntilChangedBy { it.isPlaying }.collectLatest {
                while (it.isPlaying) {
                    delay(250)
                    player.refresh()
                }
            }
        }
    }

    fun load() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            try {
                val scan = api.scan(_state.value.folderPath)
                recents.remember(_state.value.folderPath, scan.totalFiles)
                _state.update { it.copy(loading = false, session = ReviewSession(scan.files.map { f -> f.toTrack() })) }
                syncPlayer()
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, loadError = e) }
            }
        }
    }

    fun decide(decision: Decision) {
        val session = _state.value.session ?: return
        val track = session.current ?: return
        runAction {
            api.decide(track.uri, decision)
            _state.update { it.copy(session = session.decide(decision)) }
        }
    }

    fun undo() {
        val session = _state.value.session ?: return
        if (!session.canUndo) return
        runAction {
            api.undo()
            _state.update { it.copy(session = session.undo()) }
        }
    }

    fun openEditor() {
        if (_state.value.session?.current != null) _state.update { it.copy(editor = EditorState()) }
    }

    fun closeEditor() = _state.update { it.copy(editor = null) }

    /**
     * Writes the tags and renames the file (`POST /action/rename`). A blank [artist] keeps the existing
     * artist tag, as in the web app; title rules beyond "not blank" are the backend's.
     */
    fun rename(title: String, artist: String) {
        val session = _state.value.session ?: return
        val track = session.current ?: return
        if (title.isBlank()) {
            _state.update { it.copy(editor = EditorState(titleMissing = true)) }
            return
        }
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, editor = EditorState(saving = true)) }
        viewModelScope.launch {
            try {
                val result = api.rename(track.uri, title.trim(), artist.trim().ifEmpty { null })
                val renamed = track.copy(uri = result.path, name = result.path.substringAfterLast('/').substringAfterLast('\\'), title = result.title, artist = result.artist ?: track.artist)
                _state.update { it.copy(session = session.replaceCurrent(renamed), editor = null) }
                // The old path is gone: reopen the stream under the new one where playback was.
                syncPlayer(startAtMs = player.state.value.positionMs)
            } catch (e: ApiException) {
                _state.update { it.copy(editor = EditorState(error = e)) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun togglePlayback() = player.toggle()

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun seekBy(deltaMs: Long) = player.seekBy(deltaMs)

    fun pause() = player.pause()

    fun errorShown() = _state.update { it.copy(actionError = null) }

    private fun runAction(action: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                action()
                syncPlayer()
            } catch (e: ApiException) {
                _state.update { it.copy(actionError = e) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun syncPlayer(startAtMs: Long = 0) {
        val current = _state.value.session?.current
        _state.update { it.copy(coverUrl = current?.let { track -> api.coverUrl(track.uri) }) }
        if (current == null) player.stop() else player.load(api.streamUrl(current.uri), startAtMs)
    }

    override fun onCleared() = player.release()
}
