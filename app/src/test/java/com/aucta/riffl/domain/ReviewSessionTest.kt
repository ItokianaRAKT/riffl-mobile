package com.aucta.riffl.domain

import com.aucta.riffl.data.AudioFile
import com.aucta.riffl.data.Decision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSessionTest {
    private fun track(name: String) = Track("/m/$name.mp3", "/m", "$name.mp3", name, null, "")
    private val session = ReviewSession(listOf(track("a"), track("b")))

    @Test
    fun decisionsAdvanceAndCount() {
        val done = session.decide(Decision.KEEP).decide(Decision.DELETE)

        assertTrue(done.isComplete)
        assertNull(done.current)
        assertEquals(1, done.count(Decision.KEEP))
        assertEquals(1, done.count(Decision.DELETE))
        assertEquals(0, done.count(Decision.SKIP))
    }

    @Test
    fun restoreReturnsToPreviousTrackUnderItsNewIdentity() {
        val undone = session.decide(Decision.SKIP).restore(track("a2"))

        assertEquals("a2", undone.current?.title)
        assertEquals(listOf("a2", "b"), undone.tracks.map { it.title })
        assertFalse(undone.canUndo)
    }

    @Test
    fun restoreFromAnEarlierPassPutsTheTrackInFront() {
        val undone = session.restore(track("z"))

        assertEquals(listOf("z", "a", "b"), undone.tracks.map { it.title })
        assertEquals(0, undone.index)
    }

    @Test(expected = IllegalStateException::class)
    fun cannotDecidePastTheEnd() {
        session.decide(Decision.KEEP).decide(Decision.KEEP).decide(Decision.KEEP)
    }

    @Test
    fun replaceCurrentOnlyTouchesCurrentTrack() {
        val renamed = session.decide(Decision.KEEP).replaceCurrent(track("B2"))

        assertEquals(listOf("a", "B2"), renamed.tracks.map { it.title })
    }

    @Test
    fun folderComesFromRelativePath() {
        fun file(relative: String) = AudioFile("/root/$relative", relative, "x.mp3", "x", null, "mp3", 1, "")

        assertEquals("Artist/Album", file("Artist/Album/x.mp3").toTrack().folder)
        assertEquals("Artist\\Album", file("Artist\\Album\\x.mp3").toTrack().folder)
        assertEquals("", file("x.mp3").toTrack().folder)
    }
}
