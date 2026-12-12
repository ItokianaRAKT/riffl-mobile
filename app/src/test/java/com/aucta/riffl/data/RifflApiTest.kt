package com.aucta.riffl.data

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class RifflApiTest {
    private val server = MockWebServer()
    private lateinit var api: RifflApi

    @Before
    fun setUp() {
        server.start()
        api = RifflApi(OkHttpClient()) { server.url("/") }
    }

    @After
    fun tearDown() = server.close()

    private fun respond(code: Int, body: String) =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    @Test
    fun scanParsesFilesAndSendsEncodedPath() = runTest {
        respond(
            200,
            """{"rootPath":"/music","scannedAt":"2026-10-04T12:00:00.000Z","totalFiles":1,"totalSize":5,
               "files":[{"path":"/music/a b/song.mp3","relativePath":"a b/song.mp3","name":"song.mp3",
               "title":"Song","artist":null,"extension":"mp3","size":5,"modifiedAt":"2026-01-01T00:00:00.000Z"}]}""",
        )

        val result = api.scan("/music/a b")

        assertEquals(1, result.files.size)
        assertNull(result.files[0].artist)
        val request = server.takeRequest()
        assertEquals("/files/scan", request.url.encodedPath)
        assertEquals("/music/a b", request.url.queryParameter("path"))
    }

    @Test
    fun directoriesWithoutPathOmitsQuery() = runTest {
        respond(200, """{"path":"/home/you","parent":"/home","directories":[{"name":"Music","path":"/home/you/Music"}]}""")

        val listing = api.directories(null)

        assertEquals("/home", listing.parent)
        assertNull(server.takeRequest().url.queryParameter("path"))
    }

    @Test
    fun decideSendsBackendActionName() = runTest {
        respond(200, """{"success":true,"action":"skip","path":"/m/a.mp3"}""")

        api.decide("/m/a.mp3", Decision.SKIP)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("""{"path":"/m/a.mp3","action":"skip"}""", request.body?.utf8())
    }

    @Test
    fun renameOmitsMissingArtist() = runTest {
        respond(200, """{"success":true,"path":"/m/New.mp3","previousPath":"/m/a.mp3","title":"New","artist":"X"}""")

        val result = api.rename("/m/a.mp3", "New", null)

        assertEquals("/m/New.mp3", result.path)
        assertEquals("""{"path":"/m/a.mp3","title":"New"}""", server.takeRequest().body?.utf8())
    }

    @Test
    fun errorBodyBecomesApiException() = runTest {
        respond(400, """{"error":"No sorted file to undo","code":"NOTHING_TO_UNDO"}""")

        try {
            api.undo()
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(400, e.status)
            assertEquals("NOTHING_TO_UNDO", e.code)
            assertEquals("No sorted file to undo", e.message)
        }
    }

    @Test
    fun unreachableServerIsNetworkError() = runTest {
        val url = server.url("/")
        server.close()
        val offline = RifflApi(OkHttpClient()) { url }

        try {
            offline.health()
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(ApiException.NETWORK_ERROR, e.code)
        }
    }

    @Test
    fun streamUrlCarriesFilePathAsQuery() {
        val url = api.streamUrl("/m/a b&c.mp3").toHttpUrl()

        assertEquals("/stream", url.encodedPath)
        assertEquals("/m/a b&c.mp3", url.queryParameter("path"))
    }
}
