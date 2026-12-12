package com.aucta.riffl.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aucta.riffl.R
import com.aucta.riffl.data.Decision
import com.aucta.riffl.ui.common.Caption
import com.aucta.riffl.ui.common.PillButton
import com.aucta.riffl.ui.common.RifflHeader
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.common.errorMessage
import com.aucta.riffl.ui.theme.Accent
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.Mono

/** Callbacks of the session screen, grouped to keep signatures readable. */
data class SessionActions(
    /** Opens the folder screen on top of the session, which keeps running underneath. */
    val onLibrary: () -> Unit = {},
    /** Leaves the session for good. */
    val onFinish: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDecide: (Decision) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onTogglePlayback: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onSeekBy: (Long) -> Unit = {},
    val onPause: () -> Unit = {},
    val onErrorShown: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onCloseEditor: () -> Unit = {},
    val onRename: (title: String, artist: String) -> Unit = { _, _ -> },
)

@Composable
fun SessionScreen(state: SessionUiState, playback: PlaybackState, actions: SessionActions) {
    // No background playback service: leaving the app pauses the track.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { actions.onPause() }

    val snackbar = remember { SnackbarHostState() }
    val actionError = state.actionError?.let { errorMessage(it) }
    LaunchedEffect(state.actionError) {
        if (actionError != null) {
            snackbar.showSnackbar(actionError)
            actions.onErrorShown()
        }
    }

    val session = state.session
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            state.loading -> Centered(actions) {
                CircularProgressIndicator(color = Accent)
                Text(stringResource(R.string.session_loading), Modifier.padding(top = 16.dp))
            }
            state.loadError != null -> Centered(actions) {
                Text(errorMessage(state.loadError), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Button(
                    onClick = actions.onRetry,
                    modifier = Modifier.padding(top = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink),
                ) { Text(stringResource(R.string.retry)) }
            }
            session == null || session.tracks.isEmpty() -> Centered(actions) {
                Text(stringResource(R.string.session_empty), textAlign = TextAlign.Center)
                OutlinedButton(onClick = actions.onFinish, Modifier.padding(top = 16.dp)) {
                    Text(stringResource(R.string.summary_other_folder), color = Ink)
                }
            }
            session.isComplete -> SummaryContent(session, state.busy, state.canUndo, actions)
            else -> ReviewContent(state, playback, actions)
        }
        val track = session?.current
        if (state.editor != null && track != null) {
            EditTrackSheet(track, state.editor, actions.onRename, actions.onCloseEditor)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 200.dp))
    }
}

@Composable
fun SessionHeader(onLibrary: () -> Unit) {
    RifflHeader {
        PillButton(stringResource(R.string.library), R.drawable.ic_library, onLibrary, Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun ReviewContent(state: SessionUiState, playback: PlaybackState, actions: SessionActions) {
    val session = state.session ?: return
    val track = session.current ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Short screens (landscape, split screen) scroll with a fixed-size cover instead of squeezing it.
        val compact = maxHeight < 640.dp
        Column(
            Modifier
                .fillMaxSize()
                .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        ) {
            Column(Modifier.statusBarsPadding()) {
                SessionHeader(actions.onLibrary)
                ProgressCaption(session.index + 1, session.tracks.size, state.canUndo && !state.busy, actions.onUndo)
            }
            NowPlaying(
                track = track,
                cover = state.cover,
                playback = playback,
                actions = actions,
                compact = compact,
                busy = state.busy,
            )
            DecisionDock(enabled = !state.busy, onDecide = actions.onDecide)
        }
    }
}

@Composable
private fun ProgressCaption(position: Int, total: Int, canUndo: Boolean, onUndo: () -> Unit) {
    val description = stringResource(R.string.session_progress_description, position, total)
    Caption(stringResource(R.string.session_caption), Modifier.padding(horizontal = ScreenPadding)) {
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(painterResource(R.drawable.ic_undo), stringResource(R.string.session_undo), Modifier.padding(2.dp))
        }
        Text(
            stringResource(R.string.session_progress, position, total),
            Modifier.semantics { contentDescription = description },
            fontFamily = Mono,
            fontSize = 18.sp,
            color = Ink,
        )
    }
}

@Composable
private fun Centered(actions: SessionActions, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        SessionHeader(actions.onLibrary)
        Column(
            Modifier.fillMaxSize().padding(ScreenPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
