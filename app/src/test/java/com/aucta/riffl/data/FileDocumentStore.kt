package com.aucta.riffl.data

import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File

/**
 * [DocumentStore] over plain files, so the library runs against a real folder in tests.
 * It fails like the Storage Access Framework: a missing file or an existing target throws.
 */
class FileDocumentStore : DocumentStore {
    override fun children(directory: String): List<Document> =
        File(directory).listFiles()?.map { Document(it.path, it.name, it.isDirectory) }
            ?: throw StorageException(StorageException.PATH_NOT_ACCESSIBLE)

    override fun createDirectory(parent: String, name: String): String =
        File(parent, name).also { check(it.mkdir()) { "Already exists: $it" } }.path

    override fun move(document: String, from: String, to: String): String {
        val source = File(document)
        check(source.parent == from) { "$document is not in $from" }
        if (!source.exists()) throw StorageException(StorageException.FILE_NOT_FOUND)
        val target = File(to, source.name)
        check(!target.exists()) { "Already exists: $target" }
        check(source.renameTo(target))
        return target.path
    }

    override fun rename(document: String, name: String): String {
        val target = File(File(document).parent, name)
        check(File(document).renameTo(target))
        return target.path
    }

    override fun readTags(document: String): Tags {
        val tag = AudioFileIO.read(File(document)).tag
        return Tags(tag?.getFirst(FieldKey.TITLE), tag?.getFirst(FieldKey.ARTIST))
    }

    override fun writeTags(document: String, extension: String, title: String, artist: String?) =
        writeAudioTags(File(document), title, artist)

    override fun cover(document: String): ByteArray? =
        AudioFileIO.read(File(document)).tag?.firstArtwork?.binaryData
}
