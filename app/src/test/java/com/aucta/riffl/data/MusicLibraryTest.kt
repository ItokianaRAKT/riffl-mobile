package com.aucta.riffl.data

import kotlinx.coroutines.test.runTest
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Runs the library against a real folder of real audio files. */
class MusicLibraryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val root by lazy { temp.newFolder("Music") }
    private val library = MusicLibrary(FileDocumentStore())

    @Test
    fun prepareCreatesTheSortedFoldersOnce() = runTest {
        library.prepare(root.path)
        library.prepare(root.path)

        assertEquals(listOf("riffl"), root.list()!!.toList())
        assertEquals(setOf("keep", "skip", "delete"), File(root, "riffl").list()!!.toSet())
    }

    @Test
    fun scanFindsAudioInSubfoldersAndSkipsSortedHiddenAndOtherFiles() = runTest {
        audio("b.mp3")
        audio("Album/a.flac")
        audio(".hidden/c.mp3")
        audio("riffl/keep/sorted.mp3")
        File(root, "notes.txt").writeText("not audio")
        tag(audio("Tagged.mp3"), "Night Drive", "Chromatics")

        val tracks = library.scan(root.path)

        assertEquals(listOf("Album/a.flac", "b.mp3", "Tagged.mp3"), tracks.map { it.folder.child(it.name) })
        assertEquals(listOf("a", "b", "Tagged"), tracks.map { it.title })
        assertEquals(File(root, "Album").path, tracks[0].parent)
    }

    @Test
    fun withTagsReadsTitleAndArtistAndKeepsTheFileNameOtherwise() = runTest {
        tag(audio("Tagged.mp3"), "Night Drive", "Chromatics")
        audio("plain.mp3")
        val (plain, tagged) = library.scan(root.path)

        assertEquals(plain, library.withTags(plain))
        assertEquals(tagged.copy(title = "Night Drive", artist = "Chromatics"), library.withTags(tagged))
    }

    @Test
    fun eachDecisionMovesTheFileAndNothingIsErased() = runTest {
        Decision.entries.forEach { audio("${it.folderName}.mp3") }
        val tracks = library.scan(root.path)

        tracks.forEach { library.sort(root.path, it, Decision.entries.first { d -> d.folderName == it.title }) }

        Decision.entries.forEach {
            assertTrue(File(root, "riffl/${it.folderName}/${it.folderName}.mp3").isFile)
            assertFalse(File(root, "${it.folderName}.mp3").exists())
        }
        assertEquals(emptyList<Any>(), library.scan(root.path))
    }

    @Test
    fun restorePutsTheFileBackWhereItWas() = runTest {
        audio("Album/a.mp3")
        val track = library.scan(root.path).single()

        val move = library.sort(root.path, track, Decision.DELETE)
        val restored = library.restore(move)

        assertEquals(track, restored)
        assertTrue(File(root, "Album/a.mp3").isFile)
        assertEquals(emptyList<String>(), File(root, "riffl/delete").list()!!.toList())
    }

    @Test
    fun sortNeverReplacesAnAlreadySortedFile() = runTest {
        audio("A.mp3")
        File(root, "riffl/keep").mkdirs()
        File(root, "riffl/keep/a.mp3").writeText("earlier")

        expectFailure(StorageException.NAME_CONFLICT) { library.sort(root.path, library.scan(root.path).single(), Decision.KEEP) }

        assertEquals("earlier", File(root, "riffl/keep/a.mp3").readText())
        assertTrue(File(root, "A.mp3").isFile)
    }

    @Test
    fun restoreFailsWhenTheSortedFileIsGone() = runTest {
        audio("a.mp3")
        val move = library.sort(root.path, library.scan(root.path).single(), Decision.SKIP)
        File(move.document).delete()

        expectFailure(StorageException.FILE_NOT_FOUND) { library.restore(move) }
    }

    @Test
    fun renameWritesTagsThenRenamesAfterTheTitle() = runTest {
        tag(audio("Album/old.flac"), "Old", "Someone")
        val track = library.scan(root.path).single()

        val renamed = library.rename(track, " Night Drive ", null)

        val file = File(root, "Album/Night Drive.flac")
        assertFalse(File(root, "Album/old.flac").exists())
        assertEquals(track.copy(uri = file.path, name = "Night Drive.flac", title = "Night Drive"), renamed)
        assertEquals(Tags("Night Drive", "Someone"), FileDocumentStore().readTags(file.path))

        library.rename(renamed, "Night Drive", "Chromatics")
        assertEquals(Tags("Night Drive", "Chromatics"), FileDocumentStore().readTags(file.path))
    }

    @Test
    fun renameRejectsBadTitlesAndTakenNamesWithoutTouchingTheFile() = runTest {
        audio("a.mp3")
        audio("B.mp3")
        val a = library.scan(root.path).first()

        expectFailure(StorageException.TITLE_MISSING) { library.rename(a, "  ", null) }
        expectFailure(StorageException.TITLE_INVALID) { library.rename(a, "../up", null) }
        expectFailure(StorageException.TITLE_INVALID) { library.rename(a, "AC/DC", null) }
        expectFailure(StorageException.TITLE_TOO_LONG) { library.rename(a, "x".repeat(252), null) }
        expectFailure(StorageException.NAME_CONFLICT) { library.rename(a, "b", null) }

        assertEquals(Tags("", ""), FileDocumentStore().readTags(a.uri))
    }

    private fun audio(relative: String) = audioFile(root, relative)

    private fun tag(file: File, title: String, artist: String) {
        val audio = AudioFileIO.read(file)
        audio.tagOrCreateAndSetDefault.apply {
            setField(FieldKey.TITLE, title)
            setField(FieldKey.ARTIST, artist)
        }
        audio.commit()
    }

    private fun String.child(name: String) = if (isEmpty()) name else "$this/$name"

    private suspend fun expectFailure(code: String, block: suspend () -> Unit) {
        try {
            block()
            fail("Expected $code")
        } catch (e: StorageException) {
            assertEquals(code, e.code)
        }
    }
}
