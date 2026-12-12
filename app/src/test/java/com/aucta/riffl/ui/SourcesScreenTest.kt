package com.aucta.riffl.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.ui.library.SourcesActions
import com.aucta.riffl.ui.library.SourcesScreen
import com.aucta.riffl.ui.library.SourcesUiState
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
class SourcesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val folders = listOf(
        RecentFolder("/home/you/Musique", 148),
        RecentFolder("/home/you/Téléchargements", 42),
        RecentFolder("/mnt/data/Music/Rips Vinyle & FLAC", 1),
    )

    @Test
    fun selectAndStart() {
        var selected: String? = null
        var started: String? = null
        compose.setContent {
            RifflTheme {
                SourcesScreen(
                    SourcesUiState("192.168.1.20:3000", folders, selected = folders[0].path),
                    SourcesActions(onBack = {}, onSelect = { selected = it }, onStart = { started = it }),
                )
            }
        }
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("Téléchargements").performClick()
        compose.onNodeWithText("LANCER LE TRI").performClick()
        assertEquals("/home/you/Téléchargements", selected)
        assertEquals("/home/you/Musique", started)
    }

    @Test
    fun firstLaunchHasNothingToStart() {
        compose.setContent { RifflTheme { SourcesScreen(SourcesUiState("10.0.2.2:3000"), SourcesActions()) } }
        compose.onNodeWithText("Retour").assertDoesNotExist()
        compose.onNodeWithText("Parcourir un autre dossier…").assertExists()
        compose.onNodeWithText("LANCER LE TRI").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }
}
