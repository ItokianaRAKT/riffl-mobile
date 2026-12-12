package com.aucta.riffl.ui.library

import android.content.Context
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.data.ServerSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
class LibraryViewModelTest {
    private val server = MockWebServer()
    private lateinit var settings: ServerSettings
    private lateinit var vm: LibraryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("t", Context.MODE_PRIVATE)
        settings = ServerSettings(prefs)
        // init {} lists the server home directory once.
        settings.save(server.url("/"))
        server.enqueue(MockResponse.Builder().body("""{"path":"/old","parent":null,"directories":[]}""").build())
        vm = LibraryViewModel(RifflApi(OkHttpClient()) { settings.url.value }, settings)
    }

    @After
    fun tearDown() {
        server.close()
        Dispatchers.resetMain()
    }

    @Test
    fun invalidAddressIsRejectedWithoutNetwork() = runTest {
        vm.state.first { !it.loading }
        vm.editServer()
        vm.connect("ftp://nope")

        assertTrue(vm.state.value.server!!.invalid)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun unreachableAddressKeepsCurrentServer() = runTest {
        vm.state.first { !it.loading }
        val before = settings.url.value
        vm.editServer()
        vm.connect("127.0.0.1:1")

        val failed = vm.state.first { it.server?.error != null }
        assertEquals(ApiException.NETWORK_ERROR, failed.server!!.error!!.code)
        assertEquals(before, settings.url.value)
    }

    @Test
    fun reachableAddressIsSavedAndBrowsingRestarts() = runTest {
        vm.state.first { !it.loading }
        server.enqueue(MockResponse.Builder().body("""{"status":"ok","service":"riffl"}""").build())
        server.enqueue(MockResponse.Builder().body("""{"path":"/home","parent":"/","directories":[]}""").build())
        vm.editServer()
        vm.connect("${server.hostName}:${server.port}")

        val done = vm.state.first { it.server == null && it.listing?.path == "/home" }
        assertEquals("${server.hostName}:${server.port}", done.serverUrl)
    }
}
