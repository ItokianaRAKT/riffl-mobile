package com.aucta.riffl.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.DirectoryEntry
import com.aucta.riffl.data.DirectoryListing
import com.aucta.riffl.ui.library.LibraryScreen
import com.aucta.riffl.ui.library.LibraryUiState
import com.aucta.riffl.ui.theme.RifflTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class LibraryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val listing = DirectoryListing(
        path = "/home/you/Music",
        parent = "/home/you",
        directories = listOf("Albums", "Bootlegs", "Live sessions 2019 – remastered and extended edition", "Podcasts")
            .map { DirectoryEntry(it, "/home/you/Music/$it") },
    )

    private fun render(state: LibraryUiState, onOpen: (String?) -> Unit = {}, onStart: (String) -> Unit = {}) =
        compose.setContent {
            RifflTheme { LibraryScreen(state, onOpen, {}, {}, {}, {}, onStart) }
        }

    @Test
    fun browsing() {
        var opened: String? = null
        var started: String? = null
        render(LibraryUiState("10.0.2.2:3000", listing, loading = false), { opened = it }, { started = it })
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("Albums").performClick()
        compose.onNodeWithText("TRIER CE DOSSIER").performClick()

        assertEquals("/home/you/Music/Albums", opened)
        assertEquals("/home/you/Music", started)
    }

    @Test
    fun unreachableServer() {
        render(LibraryUiState("10.0.2.2:3000", loading = false, error = ApiException("x", 0, ApiException.NETWORK_ERROR)))
        compose.onNodeWithText("Réessayer").assertExists()
        compose.onRoot().captureRoboImage()
    }
}
