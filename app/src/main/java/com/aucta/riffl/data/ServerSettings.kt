package com.aucta.riffl.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The backend address, persisted across launches. */
class ServerSettings(private val prefs: SharedPreferences) {

    private val _url = MutableStateFlow(
        prefs.getString(KEY_URL, null)?.let(::parseServerUrl) ?: DEFAULT_URL.toHttpUrlOrNull()!!,
    )
    val url: StateFlow<HttpUrl> = _url.asStateFlow()

    fun save(url: HttpUrl) {
        prefs.edit { putString(KEY_URL, url.toString()) }
        _url.value = url
    }

    companion object {
        private const val KEY_URL = "server_url"

        /** The Android emulator's alias for the host machine, where `npm run dev` serves port 3000. */
        const val DEFAULT_URL = "http://10.0.2.2:3000/"
    }
}

/** Accepts what people type ("192.168.1.20:3000", "http://host:3000/") and returns null when it is not an http(s) URL. */
fun parseServerUrl(input: String): HttpUrl? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    val withScheme = if ("://" in trimmed) trimmed else "http://$trimmed"
    val url = withScheme.toHttpUrlOrNull() ?: return null
    return url.newBuilder().encodedPath("/").query(null).fragment(null).build()
}
