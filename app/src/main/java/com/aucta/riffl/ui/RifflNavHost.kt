package com.aucta.riffl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aucta.riffl.AppContainer
import com.aucta.riffl.ui.library.BrowseScreen
import com.aucta.riffl.ui.library.BrowseViewModel
import com.aucta.riffl.ui.library.SourcesActions
import com.aucta.riffl.ui.library.SourcesScreen
import com.aucta.riffl.ui.library.SourcesViewModel
import com.aucta.riffl.ui.session.SessionActions
import com.aucta.riffl.ui.session.SessionScreen
import com.aucta.riffl.ui.session.SessionViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.serialization.Serializable

/** Folder sources: the start screen, and reachable from a running session through "Bibliothèque". */
@Serializable
object SourcesRoute

@Serializable
object BrowseRoute

@Serializable
data class SessionRoute(val folderPath: String)

private const val CHOSEN_FOLDER = "chosen_folder"

@Composable
fun RifflNavHost(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = SourcesRoute) {
        composable<SourcesRoute> { entry ->
            val vm = viewModel { SourcesViewModel(container.api, container.serverSettings, container.recentFolders) }
            val state by vm.state.collectAsStateWithLifecycle()
            LaunchedEffect(entry) {
                entry.savedStateHandle.getStateFlow<String?>(CHOSEN_FOLDER, null).filterNotNull().collect {
                    vm.choose(it)
                    entry.savedStateHandle[CHOSEN_FOLDER] = null
                }
            }
            SourcesScreen(
                state = state,
                actions = SourcesActions(
                    onBack = navController.previousBackStackEntry?.let { { navController.popBackStack() } },
                    onSelect = vm::select,
                    onBrowse = { navController.navigate(BrowseRoute) },
                    onStart = { path ->
                        // One session at a time: drop any session (and its player) under this screen.
                        navController.navigate(SessionRoute(path)) {
                            popUpTo(navController.graph.findStartDestination().id)
                        }
                    },
                    onEditServer = vm::editServer,
                    onDismissServer = vm::dismissServer,
                    onConnect = vm::connect,
                ),
            )
        }
        composable<BrowseRoute> {
            val vm = viewModel { BrowseViewModel(container.api) }
            val state by vm.state.collectAsStateWithLifecycle()
            BrowseScreen(
                state = state,
                onOpen = vm::open,
                onRetry = vm::retry,
                onBack = { navController.popBackStack() },
                onChoose = { path ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(CHOSEN_FOLDER, path)
                    navController.popBackStack()
                },
            )
        }
        composable<SessionRoute> { entry ->
            val folderPath = entry.toRoute<SessionRoute>().folderPath
            val vm = viewModel {
                SessionViewModel(folderPath, container.library, container.history, container.newPlayer(), container.recentFolders)
            }
            val state by vm.state.collectAsStateWithLifecycle()
            val playback by vm.playback.collectAsStateWithLifecycle()
            SessionScreen(
                state = state,
                playback = playback,
                actions = SessionActions(
                    onLibrary = { navController.navigate(SourcesRoute) },
                    onFinish = { navController.popBackStack() },
                    onRetry = vm::load,
                    onDecide = vm::decide,
                    onUndo = vm::undo,
                    onTogglePlayback = vm::togglePlayback,
                    onSeekTo = vm::seekTo,
                    onSeekBy = vm::seekBy,
                    onPause = vm::pause,
                    onErrorShown = vm::errorShown,
                    onEdit = vm::openEditor,
                    onCloseEditor = vm::closeEditor,
                    onRename = vm::rename,
                ),
            )
        }
    }
}
