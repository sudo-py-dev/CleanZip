package com.cleanfolder.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StoragesTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `what Android's folder picker says becomes a path`() {
        val phone = folder.newFolder("0")
        val card = folder.newFolder("1A2B-3C4D")
        val both = listOf(phone, card)
        val taxes = phone.resolve("Download/Taxes").apply { mkdirs() }
        assertEquals(taxes, pathOf("primary:Download/Taxes", both))
        assertEquals(phone, pathOf("primary:", both))
        assertEquals(card, pathOf("1A2B-3C4D:", both))
        assertNull(pathOf("9999-9999:", both))
        assertNull(pathOf("primary:gone", both))
    }
}
