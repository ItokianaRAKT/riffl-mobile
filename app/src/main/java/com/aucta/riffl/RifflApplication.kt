package com.aucta.riffl

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.aucta.riffl.data.MusicLibrary
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflDatabase
import com.aucta.riffl.data.RifflApi
import com.aucta.riffl.data.SafDocumentStore
import com.aucta.riffl.data.ServerSettings
import com.aucta.riffl.ui.session.TrackPlayer
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Manual dependency container: a handful of singletons does not justify a DI framework. */
class AppContainer(private val context: Context) {
    val okHttp: OkHttpClient = OkHttpClient.Builder()
        // Scanning a large music folder reads every file's tags server-side.
        .readTimeout(2, TimeUnit.MINUTES)
        .build()
    private val prefs = context.getSharedPreferences("riffl", Context.MODE_PRIVATE)
    val serverSettings = ServerSettings(prefs)
    val recentFolders = RecentFolders(prefs)
    val api = RifflApi(okHttp) { serverSettings.url.value }
    val library = MusicLibrary(SafDocumentStore(context))
    val history = RifflDatabase.open(context).history()

    fun newPlayer() = TrackPlayer(context)
}

class RifflApplication : Application(), SingletonImageLoader.Factory {
    val container by lazy { AppContainer(applicationContext) }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.okHttp })) }
            .build()
}
