package com.aucta.riffl.data

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SortHistoryTest {
    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), RifflDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val history = db.history()

    private fun move(root: String, name: String, decision: Decision) =
        Move(root, "$root/riffl/${decision.folderName}/$name", "$root/riffl/${decision.folderName}", root, name, "", decision)

    @After
    fun close() = db.close()

    @Test
    fun lastMoveOfAFolderComesFirstAndIsForgottenOnUndo() = runTest {
        history.record(move("/music", "a.mp3", Decision.KEEP))
        history.record(move("/other", "x.mp3", Decision.SKIP))
        history.record(move("/music", "b.mp3", Decision.DELETE))

        val last = history.last("/music")!!
        assertEquals("b.mp3", last.name)
        assertEquals(Decision.DELETE, last.decision)
        assertEquals(2, history.count("/music").first())

        history.forget(last)
        assertEquals("a.mp3", history.last("/music")!!.name)
        history.forget(history.last("/music")!!)
        assertNull(history.last("/music"))
        assertEquals(1, history.count("/other").first())
    }
}
