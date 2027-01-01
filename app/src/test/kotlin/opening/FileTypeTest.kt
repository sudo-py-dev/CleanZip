package com.cleanfolder.app.opening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileTypeTest {
    private fun of(letters: String) = typeByContent(letters.toByteArray(Charsets.ISO_8859_1))

    @Test
    fun `the first bytes say what it is`() {
        assertEquals("application/pdf", of("%PDF-1.7\n\u0000"))
        assertEquals("image/jpeg", of("\u00FF\u00D8\u00FF\u00E0\u0000"))
        assertEquals("image/webp", of("RIFF\u0001\u0002\u0003\u0004WEBPVP8"))
        assertEquals("video/mp4", of("\u0000\u0000\u0000\u0020ftypisom"))
        assertEquals("image/heic", of("\u0000\u0000\u0000\u0020ftypheic"))
        assertEquals("audio/mpeg", of("ID3\u0004\u0000"))
        assertEquals(ARCHIVE, of("PK\u0003\u0004\u0000"))
        assertEquals("text/html", of("<!DOCTYPE html><p>"))
    }

    @Test
    fun `a text is a text in every language, also when it is cut in a letter`() {
        assertEquals(TEXT, typeByContent("שלום\n".toByteArray()))
        assertEquals(TEXT, typeByContent("שלום".toByteArray().dropLast(1).toByteArray()))
        assertEquals(TEXT, typeByContent(ByteArray(0)))
    }

    @Test
    fun `nobody knows anything else`() {
        assertNull(typeByContent(byteArrayOf(0, 1, 2, 3)))
        assertNull(of("\u00FE\u0000abc"))
    }

    @Test
    fun `an ending is short and has only letters and numbers`() {
        assertEquals("pdf", endingOf("Plan.PDF"))
        assertNull(endingOf("Plan"))
        assertNull(endingOf("3. my notes of today"))
        assertNull(endingOf("Plan."))
    }
}
