package com.aucta.riffl.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.DirectoryEntry
import com.aucta.riffl.data.DirectoryListing
import com.aucta.riffl.ui.library.BrowseScreen
import com.aucta.riffl.ui.library.BrowseUiState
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
class BrowseScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val listing = DirectoryListing(
        path = "/home/you/Music",
        parent = "/home/you",
        directories = listOf("Albums", "Bootlegs", "Live sessions 2019 – remastered and extended edition", "Podcasts")
            .map { DirectoryEntry(it, "/home/you/Music/$it") },
    )

    @Test
    fun browsing() {
        var opened: String? = null
        var chosen: String? = null
        compose.setContent {
            RifflTheme { BrowseScreen(BrowseUiState(listing, loading = false), { opened = it }, {}, {}, { chosen = it }) }
        }
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("Albums").performClick()
        compose.onNodeWithText("CHOISIR CE DOSSIER").performClick()

        assertEquals("/home/you/Music/Albums", opened)
        assertEquals("/home/you/Music", chosen)
    }

    @Test
    fun unreachableServer() {
        compose.setContent {
            RifflTheme {
                BrowseScreen(BrowseUiState(loading = false, error = ApiException("x", 0, ApiException.NETWORK_ERROR)), {}, {}, {}, {})
            }
        }
        compose.onNodeWithText("Réessayer").assertExists()
        compose.onNodeWithText("CHOISIR CE DOSSIER").assertExists()
    }
}
