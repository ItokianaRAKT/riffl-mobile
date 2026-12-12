package com.aucta.riffl.data

import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File

/** Writes [title], and [artist] unless null, into [file]'s tags. The format follows the file extension. */
fun writeAudioTags(file: File, title: String, artist: String?) {
    try {
        val audio = AudioFileIO.read(file)
        audio.tagOrCreateAndSetDefault.apply {
            setField(FieldKey.TITLE, title)
            if (artist != null) setField(FieldKey.ARTIST, artist)
        }
        audio.commit()
    } catch (e: Exception) {
        throw StorageException(StorageException.TAG_WRITE_FAILED, e.message, e)
    }
}
