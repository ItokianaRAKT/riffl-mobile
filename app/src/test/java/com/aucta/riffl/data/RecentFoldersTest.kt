package com.aucta.riffl.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RecentFoldersTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("recents", Context.MODE_PRIVATE)

    @Test
    fun rememberMovesToTopKeepsCountAndPersists() {
        val recents = RecentFolders(prefs)
        recents.remember("/music", 148)
        recents.remember("/downloads")
        recents.remember("/music")

        val reloaded = RecentFolders(prefs).folders.value
        assertEquals(listOf("/music", "/downloads"), reloaded.map { it.path })
        assertEquals(148, reloaded[0].trackCount)
    }

    @Test
    fun listIsCapped() {
        val recents = RecentFolders(prefs)
        (1..10).forEach { recents.remember("/f$it") }

        assertEquals(6, recents.folders.value.size)
        assertEquals("/f10", recents.folders.value.first().path)
    }

    @Test
    fun nameIsLastSegmentOnAnyPlatform() {
        assertEquals("Music", RecentFolder("/home/you/Music/").name)
        assertEquals("Musique", RecentFolder("C:\\Users\\you\\Musique").name)
        assertEquals("/", RecentFolder("/").name)
    }
}
