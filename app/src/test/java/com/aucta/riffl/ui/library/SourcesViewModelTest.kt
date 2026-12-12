package com.aucta.riffl.ui.library

import android.content.Context
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.data.ServerSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SourcesViewModelTest {
    private val server = MockWebServer()
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("t", Context.MODE_PRIVATE)
    private val settings = ServerSettings(prefs)
    private val recents = RecentFolders(prefs)
    private lateinit var vm: SourcesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        settings.save(server.url("/"))
        recents.remember("/music", 12)
        recents.remember("/downloads")
        vm = SourcesViewModel(RifflApi(OkHttpClient()) { settings.url.value }, settings, recents)
    }

    @After
    fun tearDown() {
        server.close()
        Dispatchers.resetMain()
    }

    // stateIn(WhileSubscribed) only updates while collected, as the screen does.
    private fun runCollected(block: suspend () -> Unit) = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        block()
        job.cancel()
    }

    @Test
    fun mostRecentFolderIsSelectedUntilUserChooses() = runCollected {
        assertEquals("/downloads", vm.state.value.selected)
        vm.select("/music")
        assertEquals("/music", vm.state.value.selected)
    }

    @Test
    fun folderChosenInBrowserComesFirstAndIsSelected() = runCollected {
        vm.select("/music")
        vm.choose("/new")
        assertEquals("/new", vm.state.value.folders.first().path)
        assertEquals("/new", vm.state.value.selected)
    }

    @Test
    fun invalidAddressIsRejectedWithoutNetwork() = runCollected {
        vm.editServer()
        vm.connect("ftp://nope")
        assertTrue(vm.state.value.server!!.invalid)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun unreachableAddressKeepsServerAndFolders() = runCollected {
        val before = settings.url.value
        vm.editServer()
        vm.connect("127.0.0.1:1")

        val failed = vm.state.first { it.server?.error != null }
        assertEquals(ApiException.NETWORK_ERROR, failed.server!!.error!!.code)
        assertEquals(before, settings.url.value)
        assertEquals(2, vm.state.value.folders.size)
    }

    @Test
    fun newServerIsSavedAndForgetsFoldersOfTheOldOne() = runCollected {
        val other = MockWebServer().apply { start() }
        other.enqueue(MockResponse.Builder().body("""{"status":"ok","service":"riffl"}""").build())
        vm.editServer()
        vm.connect("${other.hostName}:${other.port}")

        val done = vm.state.first { it.server == null && it.folders.isEmpty() }
        assertEquals("${other.hostName}:${other.port}", done.serverUrl)
        other.close()
    }
}
