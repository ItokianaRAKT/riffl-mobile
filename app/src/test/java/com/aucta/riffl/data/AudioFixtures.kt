package com.aucta.riffl.data

import java.io.File

/** Copies a real audio fixture (`test/resources/audio/tone.<extension>`) to [relative] under [root]. */
fun audioFile(root: File, relative: String): File {
    val file = File(root, relative).apply { parentFile!!.mkdirs() }
    val fixture = "/audio/tone." + relative.substringAfterLast('.')
    FileDocumentStore::class.java.getResourceAsStream(fixture)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
    return file
}
