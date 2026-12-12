package com.aucta.riffl.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseServerUrlTest {
    @Test
    fun addsSchemeAndRootPath() {
        assertEquals("http://192.168.1.20:3000/", parseServerUrl(" 192.168.1.20:3000 ").toString())
    }

    @Test
    fun dropsPathAndQuery() {
        assertEquals("https://riffl.local/", parseServerUrl("https://riffl.local/files?x=1").toString())
    }

    @Test
    fun rejectsBlankAndNonHttp() {
        assertNull(parseServerUrl("  "))
        assertNull(parseServerUrl("ftp://host"))
        assertNull(parseServerUrl("http://"))
    }
}
