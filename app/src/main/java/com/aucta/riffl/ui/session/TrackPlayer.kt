package com.aucta.riffl.ui.session

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackState(
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val error: Boolean = false,
)

/** What the session needs from a player; lets ViewModel tests run without ExoPlayer. */
interface AudioPlayback {
    val state: StateFlow<PlaybackState>

    /** Called when a track plays to its end. */
    var onEnded: () -> Unit

    /** Starts [url] at [startAtMs], unless it is already the loaded track. */
    fun load(url: String, startAtMs: Long = 0)
    fun toggle()
    fun pause()
    fun seekTo(positionMs: Long)
    fun seekBy(deltaMs: Long)
    fun stop()

    /** Re-reads position and duration; the session polls it while playing. */
    fun refresh()
    fun release()
}

/**
 * One ExoPlayer streaming the current track from `GET /stream` (Range requests make seeking work).
 * Main thread only, like ExoPlayer itself.
 */
class TrackPlayer(context: Context) : AudioPlayback {
    private val player = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    override var onEnded: () -> Unit = {}

    private var loadedUrl: String? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = refresh()

            override fun onPlaybackStateChanged(playbackState: Int) {
                refresh()
                if (playbackState == Player.STATE_ENDED) onEnded()
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = _state.value.copy(isPlaying = false, error = true)
            }
        })
    }

    override fun load(url: String, startAtMs: Long) {
        if (url == loadedUrl) return
        loadedUrl = url
        _state.value = PlaybackState(positionMs = startAtMs)
        player.setMediaItem(MediaItem.fromUri(url), startAtMs)
        player.prepare()
        player.play()
    }

    override fun toggle() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun pause() = player.pause()

    override fun seekTo(positionMs: Long) {
        val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: return
        player.seekTo(positionMs.coerceIn(0, duration))
        refresh()
    }

    override fun seekBy(deltaMs: Long) = seekTo(player.currentPosition + deltaMs)

    override fun stop() {
        loadedUrl = null
        player.stop()
        player.clearMediaItems()
        _state.value = PlaybackState()
    }

    override fun refresh() {
        _state.value = _state.value.copy(
            positionMs = player.currentPosition,
            durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            isPlaying = player.isPlaying,
        )
    }

    override fun release() = player.release()
}
