package com.aucta.riffl.ui.session

import android.content.Context
import com.aucta.riffl.data.Decision
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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

@RunWith(RobolectricTestRunner::class)
class SessionViewModelTest {
    private val server = MockWebServer()
    private val player = FakePlayback()
    private val recents = RecentFolders(
        RuntimeEnvironment.getApplication().getSharedPreferences("session", Context.MODE_PRIVATE),
    )
    private lateinit var vm: SessionViewModel

    private fun file(name: String) =
        """{"path":"/m/$name.mp3","relativePath":"$name.mp3","name":"$name.mp3","title":"$name","artist":null,
           "extension":"mp3","size":1,"modifiedAt":"2026-01-01T00:00:00.000Z"}"""

    private fun respond(code: Int, body: String) =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        respond(200, """{"rootPath":"/m","scannedAt":"","totalFiles":2,"totalSize":2,"files":[${file("a")},${file("b")}]}""")
        vm = SessionViewModel("/m", RifflApi(OkHttpClient()) { server.url("/") }, player, recents)
        vm.state.first { !it.loading }
    }

    @After
    fun tearDown() {
        server.close()
        Dispatchers.resetMain()
    }

    private suspend fun idle() = vm.state.first { !it.busy }

    private fun loadedPath() = player.loaded?.toHttpUrl()?.queryParameter("path")

    @Test
    fun scanLoadsFirstTrackAndRemembersFolder() {
        assertEquals(RecentFolder("/m", 2), recents.folders.value.single())
        assertEquals("/m/a.mp3", loadedPath())
        assertEquals("/m/a.mp3", vm.state.value.coverUrl?.toHttpUrl()?.queryParameter("path"))
    }

    @Test
    fun decideMovesFileThenAdvances() = runTest {
        respond(200, """{"success":true}""")
        vm.decide(Decision.DELETE)
        idle()

        server.takeRequest() // scan
        assertEquals("""{"path":"/m/a.mp3","action":"delete"}""", server.takeRequest().body?.utf8())
        assertEquals(1, vm.state.value.session!!.index)
        assertEquals("/m/b.mp3", loadedPath())
    }

    @Test
    fun failedDecisionKeepsTrackAndReportsError() = runTest {
        respond(500, """{"error":"Unable to move file"}""")
        vm.decide(Decision.KEEP)
        idle()

        assertEquals(0, vm.state.value.session!!.index)
        assertEquals("Unable to move file", vm.state.value.actionError?.message)
        vm.errorShown()
        assertNull(vm.state.value.actionError)
    }

    @Test
    fun trackEndingArchivesIt() = runTest {
        respond(200, """{"success":true}""")
        player.onEnded()
        idle()

        assertEquals(Decision.SKIP, vm.state.value.session!!.decisions.single())
    }

    @Test
    fun undoAfterLastTrackReturnsToIt() = runTest {
        repeat(2) {
            respond(200, """{"success":true}""")
            vm.decide(Decision.KEEP)
            idle()
        }
        assertTrue(vm.state.value.session!!.isComplete)
        assertTrue(player.stopped)

        respond(200, """{"success":true,"path":"/m/b.mp3","action":"keep","remaining":1}""")
        vm.undo()
        idle()

        assertEquals("/m/b.mp3", loadedPath())
    }

    @Test
    fun renameSwapsTrackAndResumesStreamWhereItWas() = runTest {
        player.state.value = PlaybackState(positionMs = 42_000)
        respond(200, """{"success":true,"path":"/m/Night Drive.mp3","previousPath":"/m/a.mp3","title":"Night Drive","artist":null}""")
        vm.openEditor()
        vm.rename(" Night Drive ", "  ")
        idle()

        server.takeRequest() // scan
        assertEquals("""{"path":"/m/a.mp3","title":"Night Drive"}""", server.takeRequest().body?.utf8())
        val track = vm.state.value.session!!.current!!
        assertEquals("/m/Night Drive.mp3", track.path)
        assertEquals("Night Drive", track.title)
        assertNull(vm.state.value.editor)
        assertEquals("/m/Night Drive.mp3", loadedPath())
        assertEquals(42_000, player.loadedAt)
    }

    @Test
    fun blankTitleIsRejectedLocally() {
        vm.openEditor()
        vm.rename("   ", "Artist")

        assertTrue(vm.state.value.editor!!.titleMissing)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun backendRenameErrorStaysInTheSheet() = runTest {
        respond(409, """{"error":"A file already exists","code":"NAME_CONFLICT"}""")
        vm.openEditor()
        vm.rename("b", "")
        idle()

        assertEquals("NAME_CONFLICT", vm.state.value.editor!!.error!!.code)
        assertEquals("/m/a.mp3", vm.state.value.session!!.current!!.path)
    }
}
