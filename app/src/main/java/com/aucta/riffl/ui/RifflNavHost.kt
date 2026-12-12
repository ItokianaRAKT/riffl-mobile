package com.aucta.riffl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aucta.riffl.AppContainer
import com.aucta.riffl.ui.library.LibraryScreen
import com.aucta.riffl.ui.library.LibraryViewModel
import com.aucta.riffl.ui.session.SessionActions
import com.aucta.riffl.ui.session.SessionScreen
import com.aucta.riffl.ui.session.SessionViewModel
import kotlinx.serialization.Serializable

@Serializable
object LibraryRoute

@Serializable
data class SessionRoute(val folderPath: String)

@Composable
fun RifflNavHost(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = LibraryRoute) {
        composable<LibraryRoute> {
            val vm = viewModel { LibraryViewModel(container.api, container.serverSettings) }
            val state by vm.state.collectAsStateWithLifecycle()
            LibraryScreen(
                state = state,
                onOpen = vm::open,
                onRetry = vm::retry,
                onEditServer = vm::editServer,
                onDismissServer = vm::dismissServer,
                onConnect = vm::connect,
                onStart = { navController.navigate(SessionRoute(it)) },
            )
        }
        composable<SessionRoute> { entry ->
            val folderPath = entry.toRoute<SessionRoute>().folderPath
            val vm = viewModel { SessionViewModel(folderPath, container.api, container.newPlayer()) }
            val state by vm.state.collectAsStateWithLifecycle()
            val playback by vm.playback.collectAsStateWithLifecycle()
            SessionScreen(
                state = state,
                playback = playback,
                actions = SessionActions(
                    onLibrary = { navController.popBackStack(LibraryRoute, inclusive = false) },
                    onRetry = vm::load,
                    onDecide = vm::decide,
                    onUndo = vm::undo,
                    onTogglePlayback = vm::togglePlayback,
                    onSeekTo = vm::seekTo,
                    onSeekBy = vm::seekBy,
                    onPause = vm::pause,
                    onErrorShown = vm::errorShown,
                ),
            )
        }
    }
}
