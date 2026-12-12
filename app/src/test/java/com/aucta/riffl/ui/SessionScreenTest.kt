package com.aucta.riffl.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import com.aucta.riffl.data.Decision
import com.aucta.riffl.domain.ReviewSession
import com.aucta.riffl.domain.Track
import com.aucta.riffl.ui.session.COVER_TAG
import com.aucta.riffl.ui.session.EditorState
import com.aucta.riffl.ui.session.PlaybackState
import com.aucta.riffl.ui.session.SessionActions
import com.aucta.riffl.ui.session.SessionScreen
import com.aucta.riffl.ui.session.SessionUiState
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
class SessionScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val tracks = (1..42).map {
        Track("/m/M83/Hurry Up, We're Dreaming/$it.mp3", "/m/M83/Hurry Up, We're Dreaming", "$it.mp3", "Midnight City", "M83", "M83/Hurry Up, We're Dreaming")
    }
    private val reviewing = SessionUiState(
        folderPath = "/m",
        loading = false,
        session = ReviewSession(tracks, List(7) { Decision.KEEP }),
        canUndo = true,
    )
    private val playing = PlaybackState(positionMs = 84_000, durationMs = 243_000, isPlaying = true)

    private fun render(state: SessionUiState, actions: SessionActions = SessionActions()) =
        compose.setContent { RifflTheme { SessionScreen(state, playing, actions) } }

    @Test
    fun reviewing() {
        val decided = mutableListOf<Decision>()
        render(reviewing, SessionActions(onDecide = { decided += it }))
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("ARCHIVE").performClick()
        compose.onNodeWithContentDescription("Morceau 8 sur 42").assertExists()
        assertEquals(listOf(Decision.SKIP), decided)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.SmallPhone)
    fun smallPhone() {
        render(reviewing)
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+land")
    fun landscapeScrolls() {
        render(reviewing)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun busyDisablesDecisions() {
        render(reviewing.copy(busy = true))
        compose.onNodeWithText("KEEP").assertIsNotEnabled()
    }

    @Test
    fun summary() {
        val done = ReviewSession(tracks.take(3), listOf(Decision.KEEP, Decision.SKIP, Decision.DELETE))
        render(reviewing.copy(session = done))
        compose.onNodeWithText("Dossier trié").assertExists()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun editSheet() {
        var renamed: Pair<String, String>? = null
        render(reviewing.copy(editor = EditorState()), SessionActions(onRename = { t, a -> renamed = t to a }))
        compose.onNodeWithText("Modifier le morceau").assertExists()
        compose.onRoot().captureRoboImage()

        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals("Midnight City" to "M83", renamed)
    }

    @Test
    fun swipingTheCoverDecides() {
        val decided = mutableListOf<Decision>()
        render(reviewing, SessionActions(onDecide = { decided += it }))
        val cover = compose.onNodeWithTag(COVER_TAG)

        cover.performTouchInput {
            down(center)
            moveBy(Offset(width * 0.25f, 0f))
        }
        compose.onRoot().captureRoboImage()
        cover.performTouchInput {
            moveBy(Offset(width * 0.25f, 0f))
            up()
        }
        cover.performTouchInput { swipeLeft() }
        cover.performTouchInput { swipe(center, center + Offset(0f, height * 0.6f)) }
        cover.performTouchInput { swipe(center, center + Offset(0f, -height * 0.6f)) }

        assertEquals(listOf(Decision.KEEP, Decision.DELETE, Decision.SKIP), decided)
    }
}
