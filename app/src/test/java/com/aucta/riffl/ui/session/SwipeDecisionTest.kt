package com.aucta.riffl.ui.session

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipeDecisionTest {
    private val card = IntSize(400, 400)

    @Test
    fun directionsFollowTheDockArrows() {
        assertEquals(DecisionStyle.DELETE, swipeDecision(Offset(-200f, 30f), card))
        assertEquals(DecisionStyle.KEEP, swipeDecision(Offset(200f, -30f), card))
        assertEquals(DecisionStyle.ARCHIVE, swipeDecision(Offset(20f, 200f), card))
    }

    @Test
    fun shortOrUpwardDragsDecideNothing() {
        assertNull(swipeDecision(Offset(100f, 0f), card))
        assertNull(swipeDecision(Offset(0f, -300f), card))
        assertNull(swipeDecision(Offset(300f, 0f), IntSize.Zero))
    }

    @Test
    fun leanReportsProgressTowardThreshold() {
        val (style, progress) = swipeLean(Offset(70f, 0f), card)
        assertEquals(DecisionStyle.KEEP, style)
        assertEquals(0.5f, progress, 0.001f)
    }
}
