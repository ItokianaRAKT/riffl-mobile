package com.aucta.riffl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aucta.riffl.AppContainer
import com.aucta.riffl.data.keepFolderAccess
import com.aucta.riffl.ui.library.SourcesActions
import com.aucta.riffl.ui.library.SourcesScreen
import com.aucta.riffl.ui.library.SourcesViewModel
import com.aucta.riffl.ui.session.SessionActions
import com.aucta.riffl.ui.session.SessionScreen
import com.aucta.riffl.ui.session.SessionViewModel
import kotlinx.serialization.Serializable

/** Folder sources: the start screen, and reachable from a running session through "Bibliothèque". */
@Serializable
object SourcesRoute

@Serializable
data class SessionRoute(val folderPath: String)

@Composable
fun RifflNavHost(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = SourcesRoute) {
        composable<SourcesRoute> {
            val vm = viewModel { SourcesViewModel(container.recentFolders) }
            val state by vm.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            // The system folder picker: its grant covers every file the session reads, moves and renames.
            val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
                if (tree != null) vm.choose(context.keepFolderAccess(tree))
            }
            SourcesScreen(
                state = state,
                actions = SourcesActions(
                    onBack = navController.previousBackStackEntry?.let { { navController.popBackStack() } },
                    onSelect = vm::select,
                    onBrowse = { pickFolder.launch(null) },
                    onStart = { path ->
                        // One session at a time: drop any session (and its player) under this screen.
                        navController.navigate(SessionRoute(path)) {
                            popUpTo(navController.graph.findStartDestination().id)
                        }
                    },
                ),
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
