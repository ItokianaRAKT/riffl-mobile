package com.aucta.riffl.ui.session

import android.content.Context
import androidx.room.Room
import com.aucta.riffl.data.Decision
import com.aucta.riffl.data.FileDocumentStore
import com.aucta.riffl.data.MusicLibrary
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflDatabase
import com.aucta.riffl.data.StorageException
import com.aucta.riffl.data.audioFile
import com.aucta.riffl.data.writeAudioTags
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

class FakePlayback : AudioPlayback {
    override val state = MutableStateFlow(PlaybackState())
    override var onEnded: () -> Unit = {}
    var loaded: String? = null
    var loadedAt = 0L
    var stopped = false
    override fun load(url: String, startAtMs: Long) { loaded = url; loadedAt = startAtMs }
    override fun toggle() {}
    override fun pause() {}
    override fun seekTo(positionMs: Long) {}
    override fun seekBy(deltaMs: Long) {}
    override fun stop() { stopped = true; loaded = null }
    override fun refresh() {}
    override fun release() {}
}

/** A session on a real folder of audio files, with a real (in-memory) history database. */
@RunWith(RobolectricTestRunner::class)
class SessionViewModelTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val app = RuntimeEnvironment.getApplication()
    private val player = FakePlayback()
    private val recents = RecentFolders(app.getSharedPreferences("session", Context.MODE_PRIVATE))
    private val db = Room.inMemoryDatabaseBuilder(app, RifflDatabase::class.java).build()
    private lateinit var root: File
    private lateinit var vm: SessionViewModel

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        root = temp.newFolder("Music")
        audioFile(root, "a.mp3")
        audioFile(root, "b.mp3")
        vm = open()
    }

    @After
    fun tearDown() {
        // Tag reads may still be on their way back to Main: finish them before Main is reset.
        runBlocking { opened.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        db.close()
        Dispatchers.resetMain()
    }

    private val opened = mutableListOf<SessionViewModel>()

    private suspend fun open() =
        SessionViewModel(root.path, MusicLibrary(FileDocumentStore()), db.history(), player, recents)
            .also { opened += it; it.state.first { state -> !state.loading } }

    private suspend fun idle() = vm.state.first { !it.busy && it.moving == 0 }

    private fun file(relative: String) = File(root, relative)

    @Test
    fun scanPreparesTheFolderLoadsFirstTrackAndRemembersFolder() {
        assertEquals(RecentFolder(root.path, 2), recents.folders.value.single())
        assertEquals(file("a.mp3").path, player.loaded)
        assertEquals(setOf("keep", "skip", "delete"), file("riffl").list()!!.toSet())
        assertFalse(vm.state.value.canUndo)
    }

    @Test
    fun decideMovesFileThenAdvances() = runTest {
        vm.decide(Decision.DELETE)
        idle()

        assertTrue(file("riffl/delete/a.mp3").isFile)
        assertFalse(file("a.mp3").exists())
        assertEquals(1, vm.state.value.session!!.index)
        assertEquals(file("b.mp3").path, player.loaded)
        vm.state.first { it.canUndo }
    }

    @Test
    fun failedDecisionKeepsTrackAndReportsError() = runTest {
        file("riffl/keep/a.mp3").writeText("sorted earlier")
        vm.decide(Decision.KEEP)
        idle()

        assertEquals(0, vm.state.value.session!!.index)
        assertEquals(StorageException.NAME_CONFLICT, vm.state.value.actionError?.code)
        assertTrue(file("a.mp3").isFile)
        vm.errorShown()
        assertNull(vm.state.value.actionError)
    }

    @Test
    fun aFailedMoveBringsItsTrackBackAndKeepsLaterDecisions() = runTest {
        audioFile(root, "c.mp3")
        vm = open()
        file("riffl/keep/a.mp3").writeText("sorted earlier")
        vm.decide(Decision.KEEP)
        vm.decide(Decision.SKIP)
        idle()

        val session = vm.state.value.session!!
        assertEquals(listOf("b", "a", "c"), session.tracks.map { it.title })
        assertEquals(listOf(Decision.SKIP), session.decisions)
        assertEquals(file("a.mp3").path, player.loaded)
        assertTrue(file("riffl/skip/b.mp3").isFile)
        assertEquals(StorageException.NAME_CONFLICT, vm.state.value.actionError?.code)
    }

    @Test
    fun trackEndingArchivesIt() = runTest {
        player.onEnded()
        idle()

        assertEquals(Decision.SKIP, vm.state.value.session!!.decisions.single())
        assertTrue(file("riffl/skip/a.mp3").isFile)
    }

    @Test
    fun undoAfterLastTrackReturnsToIt() = runTest {
        repeat(2) {
            vm.decide(Decision.KEEP)
            idle()
        }
        assertTrue(vm.state.value.session!!.isComplete)
        assertTrue(player.stopped)

        vm.undo()
        idle()

        assertEquals(file("b.mp3").path, player.loaded)
        assertTrue(file("b.mp3").isFile)
        assertEquals(listOf("a.mp3"), file("riffl/keep").list()!!.toList())
    }

    @Test
    fun undoWorksAfterTheAppRestarts() = runTest {
        vm.decide(Decision.KEEP)
        idle()

        vm = open()
        assertEquals(listOf("b"), vm.state.value.session!!.tracks.map { it.title })
        vm.state.first { it.canUndo }

        vm.undo()
        idle()

        assertEquals("a", vm.state.value.session!!.current!!.title)
        assertTrue(file("a.mp3").isFile)
        vm.state.first { !it.canUndo }
    }

    @Test
    fun undoOfAFileRemovedOutsideRifflReportsItAndForgetsIt() = runTest {
        vm.decide(Decision.KEEP)
        idle()
        file("riffl/keep/a.mp3").delete()

        vm.undo()
        idle()

        assertEquals(StorageException.FILE_NOT_FOUND, vm.state.value.actionError?.code)
        vm.state.first { !it.canUndo }
    }

    @Test
    fun renameRewritesTheFileAndReopensItWherePlaybackWas() = runTest {
        player.state.value = PlaybackState(positionMs = 42_000)
        vm.openEditor()
        vm.rename(" Night Drive ", "  ")
        idle()

        val track = vm.state.value.session!!.current!!
        assertEquals(file("Night Drive.mp3").path, track.uri)
        assertEquals("Night Drive", track.title)
        assertFalse(file("a.mp3").exists())
        assertEquals("Night Drive", FileDocumentStore().readTags(track.uri).title)
        assertNull(vm.state.value.editor)
        assertEquals(track.uri, player.loaded)
        assertEquals(42_000, player.loadedAt)
    }

    @Test
    fun theCurrentAndNextTracksGetTheirTagsAfterTheScan() = runTest {
        writeAudioTags(file("a.mp3"), "Night Drive", "Chromatics")
        writeAudioTags(file("b.mp3"), "Kill for Love", "Chromatics")
        vm = open()

        val session = vm.state.first { it.session!!.tracks[1].artist != null }.session!!
        assertEquals(listOf("Night Drive", "Kill for Love"), session.tracks.map { it.title })
    }

    @Test
    fun blankTitleIsRejectedLocally() {
        vm.openEditor()
        vm.rename("   ", "Artist")

        assertTrue(vm.state.value.editor!!.titleMissing)
        assertTrue(file("a.mp3").isFile)
    }

    @Test
    fun renameErrorStaysInTheSheet() = runTest {
        vm.openEditor()
        vm.rename("b", "")
        idle()

        assertEquals(StorageException.NAME_CONFLICT, vm.state.value.editor!!.error!!.code)
        assertEquals(file("a.mp3").path, vm.state.value.session!!.current!!.uri)
    }
}
