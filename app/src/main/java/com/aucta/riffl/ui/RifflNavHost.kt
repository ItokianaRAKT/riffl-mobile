package com.aucta.riffl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aucta.riffl.AppContainer
import com.aucta.riffl.ui.library.LibraryScreen
import com.aucta.riffl.ui.library.LibraryViewModel
import kotlinx.serialization.Serializable

@Serializable
object LibraryRoute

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
                onStart = {},
            )
        }
    }
}
