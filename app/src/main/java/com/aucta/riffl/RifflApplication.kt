package com.aucta.riffl

import android.app.Application
import android.content.Context
import com.aucta.riffl.data.MusicLibrary
import com.aucta.riffl.data.RecentFolders
import com.aucta.riffl.data.RifflDatabase
import com.aucta.riffl.data.SafDocumentStore
import com.aucta.riffl.ui.session.TrackPlayer

/** Manual dependency container: a handful of singletons does not justify a DI framework. */
class AppContainer(private val context: Context) {
    val recentFolders = RecentFolders(context.getSharedPreferences("riffl", Context.MODE_PRIVATE))
    val library = MusicLibrary(SafDocumentStore(context))
    val history = RifflDatabase.open(context).history()

    fun newPlayer() = TrackPlayer(context)
}

class RifflApplication : Application() {
    val container by lazy { AppContainer(applicationContext) }
}
