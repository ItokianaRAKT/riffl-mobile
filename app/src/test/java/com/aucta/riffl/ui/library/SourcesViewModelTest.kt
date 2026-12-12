package com.aucta.riffl.ui.library

import android.content.Context
import com.aucta.riffl.data.RecentFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SourcesViewModelTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("t", Context.MODE_PRIVATE)
    private val recents = RecentFolders(prefs)
    private lateinit var vm: SourcesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        recents.remember("/music", 12)
        recents.remember("/downloads")
        vm = SourcesViewModel(recents)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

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
    fun pickedFolderComesFirstAndIsSelected() = runCollected {
        vm.select("/music")
        vm.choose("/new")
        assertEquals("/new", vm.state.value.folders.first().path)
        assertEquals("/new", vm.state.value.selected)
    }
}
