package com.cleanfolder.app.passwords

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.security.ProviderException
import javax.crypto.KeyGenerator

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PasswordsTest {
    private val saved = RuntimeEnvironment.getApplication().getSharedPreferences("passwords", Context.MODE_PRIVATE)
    private val key = newKey()
    private val trip = File("/a/Trip.rar")

    private fun newKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private fun passwords() = Passwords(saved, Vault { key })

    @Test
    fun `a kept password is there after a new start, in every language, and never readable on the phone`() {
        passwords().keep(trip, "secret \u05E1\u05D5\u05D3")
        assertTrue(passwords().has(File("/b/Trip.rar")))
        assertEquals("secret \u05E1\u05D5\u05D3", passwords().open("Trip.rar"))
        assertFalse(saved.all.values.any { "secret" in it.toString() })
    }

    @Test
    fun `a newer one replaces it, and a removed one is gone`() {
        val passwords = passwords()
        passwords.keep(trip, "one")
        passwords.keep(trip, "two")
        assertEquals("two", passwords.open("Trip.rar"))
        assertEquals(listOf("Trip.rar"), passwords.names.value)
        passwords.remove("Trip.rar")
        assertNull(passwords.open("Trip.rar"))
        assertEquals(emptyList<String>(), passwords().names.value)
    }

    @Test
    fun `with the key of another phone, a broken text or a safe that does not answer nothing is opened or kept`() {
        passwords().keep(trip, "one")
        val other = newKey()
        assertNull(Passwords(saved, Vault { other }).open("Trip.rar"))
        val shut = Passwords(saved, Vault { throw ProviderException() })
        assertNull(shut.open("Trip.rar"))
        shut.keep(File("b.zip"), "two")
        assertEquals(listOf("Trip.rar"), shut.names.value)
        saved.edit().putString("Trip.rar", "%%%").commit()
        assertNull(passwords().open("Trip.rar"))
    }
}
