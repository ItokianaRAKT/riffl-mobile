package com.aucta.riffl.ui

import android.net.Uri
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
import org.junit.Assert.assertTrue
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

    private fun folder(location: String, count: Int) =
        RecentFolder("content://com.android.externalstorage.documents/document/" + Uri.encode(location), count)

    private val folders = listOf(
        folder("primary:Music", 148),
        folder("primary:Download/Téléchargements", 42),
        folder("1234-ABCD:Music/Rips Vinyle & FLAC", 1),
    )

    @Test
    fun selectAndStart() {
        var selected: String? = null
        var started: String? = null
        var browsed = false
        compose.setContent {
            RifflTheme {
                SourcesScreen(
                    SourcesUiState(folders, selected = folders[0].path),
                    SourcesActions(onBack = {}, onSelect = { selected = it }, onBrowse = { browsed = true }, onStart = { started = it }),
                )
            }
        }
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("Téléchargements").performClick()
        compose.onNodeWithText("LANCER LE TRI").performClick()
        assertEquals(folders[1].path, selected)
        assertEquals(folders[0].path, started)
        compose.onNodeWithText("Parcourir un autre dossier…").performClick()
        assertTrue(browsed)
    }

    @Test
    fun firstLaunchHasNothingToStart() {
        compose.setContent { RifflTheme { SourcesScreen(SourcesUiState(), SourcesActions()) } }
        compose.onNodeWithText("Retour").assertDoesNotExist()
        compose.onNodeWithText("Parcourir un autre dossier…").assertExists()
        compose.onNodeWithText("LANCER LE TRI").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }
}
