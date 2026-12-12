package com.aucta.riffl.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/** A failed backend call. [code] is the backend's stable error code, or [NETWORK_ERROR]. */
class ApiException(message: String, val status: Int, val code: String?) : IOException(message) {
    companion object {
        const val NETWORK_ERROR = "NETWORK_ERROR"
    }
}

/** Client for the riffl-backend HTTP API. [baseUrl] is read on every call so a new server address applies at once. */
class RifflApi(
    private val client: OkHttpClient,
    private val baseUrl: () -> HttpUrl,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Checks that [server] (default: the current address) answers `GET /health`. */
    suspend fun health(server: HttpUrl = baseUrl()) {
        execute(Request.Builder().url(server.newBuilder().addPathSegment("health").build()).build())
    }

    suspend fun scan(folderPath: String): ScanResult =
        json.decodeFromString(execute(get("files/scan", folderPath)))

    /** Lists subfolders of [folderPath]; `null` lets the server start from its home directory. */
    suspend fun directories(folderPath: String?): DirectoryListing =
        json.decodeFromString(execute(get("files/directories", folderPath)))

    suspend fun decide(filePath: String, decision: Decision) {
        execute(post("action", json.encodeToString(ActionBody(filePath, decision))))
    }

    suspend fun undo(): UndoResult =
        json.decodeFromString(execute(post("action/undo", "{}")))

    /** [artist] `null` keeps the existing artist tag, as the backend specifies. */
    suspend fun rename(filePath: String, title: String, artist: String?): RenameResult =
        json.decodeFromString(execute(post("action/rename", json.encodeToString(RenameBody(filePath, title, artist)))))

    fun streamUrl(filePath: String): String = url("stream", filePath).toString()

    fun coverUrl(filePath: String): String = url("cover", filePath).toString()

    private fun url(segments: String, pathParam: String? = null): HttpUrl =
        baseUrl().newBuilder()
            .addPathSegments(segments)
            .apply { if (pathParam != null) addQueryParameter("path", pathParam) }
            .build()

    private fun get(segments: String, pathParam: String?) =
        Request.Builder().url(url(segments, pathParam)).build()

    private fun post(segments: String, body: String) =
        Request.Builder().url(url(segments)).post(body.toJsonBody()).build()

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException(e.message ?: "Unable to reach the backend.", 0, ApiException.NETWORK_ERROR)
        }
        response.use {
            val body = it.body.string()
            if (!it.isSuccessful) {
                val error = runCatching { json.decodeFromString<ErrorBody>(body) }.getOrNull()
                throw ApiException(error?.error ?: "Request failed (HTTP ${it.code}).", it.code, error?.code)
            }
            body
        }
    }

    @Serializable
    private data class ErrorBody(val error: String? = null, val code: String? = null)

    @Serializable
    private data class ActionBody(val path: String, val action: Decision)

    // The backend rejects "artist": null (ARTIST_INVALID); encodeDefaults=false omits the null default instead.
    @Serializable
    private data class RenameBody(val path: String, val title: String, val artist: String? = null)

    private fun String.toJsonBody(): RequestBody = toRequestBody("application/json".toMediaType())
}
