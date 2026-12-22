package com.aucta.riffl.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aucta.riffl.data.Decision
import com.aucta.riffl.data.MusicLibrary
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.SortHistory
import com.aucta.riffl.data.StorageException
import com.aucta.riffl.domain.ReviewSession
import com.aucta.riffl.domain.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionUiState(
    /** The chosen music folder (a document URI). */
    val folderPath: String,
    val loading: Boolean = true,
    val loadError: StorageException? = null,
    val session: ReviewSession? = null,
    /** A sort, undo or rename is in progress; further ones are ignored meanwhile. */
    val busy: Boolean = false,
    /** Last failed action, shown once in a snackbar. */
    val actionError: StorageException? = null,
    /** Embedded art of the current track. */
    val cover: ByteArray? = null,
    /** The folder's history has a move to undo, possibly from an earlier session. */
    val canUndo: Boolean = false,
    /** The title/artist sheet, when open. */
    val editor: EditorState? = null,
)

data class EditorState(val saving: Boolean = false, val titleMissing: Boolean = false, val error: StorageException? = null)

class SessionViewModel(
    folderPath: String,
    private val library: MusicLibrary,
    private val history: SortHistory,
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
            history.count(folderPath).collect { count -> _state.update { it.copy(canUndo = count > 0) } }
        }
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
                val tracks = library.scan(_state.value.folderPath)
                recents.remember(_state.value.folderPath, tracks.size)
                _state.update { it.copy(loading = false, session = ReviewSession(tracks)) }
                syncPlayer()
            } catch (e: StorageException) {
                _state.update { it.copy(loading = false, loadError = e) }
            }
        }
    }

    fun decide(decision: Decision) {
        val session = _state.value.session ?: return
        val track = session.current ?: return
        runAction {
            history.record(library.sort(_state.value.folderPath, track, decision))
            _state.update { it.copy(session = session.decide(decision)) }
        }
    }

    /** Puts the folder's last sorted file back, even one sorted in an earlier session. */
    fun undo() {
        val session = _state.value.session ?: return
        runAction {
            val move = history.last(_state.value.folderPath) ?: return@runAction
            val track = try {
                library.restore(move)
            } catch (e: StorageException) {
                // Moved or deleted outside Riffl: drop it, or undo would stay stuck on it.
                if (e.code == StorageException.FILE_NOT_FOUND) history.forget(move)
                throw e
            }
            history.forget(move)
            _state.update { it.copy(session = session.restore(track)) }
        }
    }

    fun openEditor() {
        if (_state.value.session?.current != null) _state.update { it.copy(editor = EditorState()) }
    }

    fun closeEditor() = _state.update { it.copy(editor = null) }

    /**
     * Writes the tags and renames the file after the title. A blank [artist] keeps the existing
     * artist tag, as in the web app; title rules beyond "not blank" are the library's.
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
        // The file gets rewritten: let go of it, then reopen it (maybe under a new URI) where playback was.
        val position = player.state.value.positionMs
        player.stop()
        viewModelScope.launch {
            try {
                val renamed = library.rename(track, title, artist.trim().ifEmpty { null })
                _state.update { it.copy(session = session.replaceCurrent(renamed), editor = null) }
            } catch (e: StorageException) {
                _state.update { it.copy(editor = EditorState(error = e)) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
            syncPlayer(startAtMs = position)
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
            } catch (e: StorageException) {
                _state.update { it.copy(actionError = e) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private var coverJob: Job? = null

    private fun syncPlayer(startAtMs: Long = 0) {
        val current = _state.value.session?.current
        coverJob?.cancel()
        _state.update { it.copy(cover = null) }
        if (current == null) {
            player.stop()
            return
        }
        player.load(current.uri, startAtMs)
        val next = _state.value.session?.let { it.tracks.getOrNull(it.index + 1) }
        coverJob = viewModelScope.launch {
            showTags(current)
            val cover = library.cover(current)
            _state.update { it.copy(cover = cover) }
            // Read ahead, so the next track shows its real title at once.
            next?.let { showTags(it) }
        }
    }

    // By URI on the latest state: a no-op if the track was renamed or sorted meanwhile.
    private suspend fun showTags(track: Track) {
        val tagged = library.withTags(track)
        _state.update { it.copy(session = it.session?.update(tagged)) }
    }

    override fun onCleared() = player.release()
}
