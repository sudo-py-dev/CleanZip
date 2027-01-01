package com.cleanfolder.app.opening

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Which app opens a file, and when the person is asked. */
@RunWith(RobolectricTestRunner::class)
class OpenerTest {
    @get:Rule val folder = TemporaryFolder()

    private class Fake(
        val byType: Map<String, List<String>>,
        val usual: String? = null,
    ) : Apps {
        override fun all(type: String) = byType[type].orEmpty().mapNotNull(::find)

        override fun usual(type: String) = usual?.takeIf { it in byType[type].orEmpty() }

        override fun find(name: String) =
            if (byType.values.any { name in it }) {
                OpenerApp(name, name, Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
            } else {
                null
            }
    }

    private val text by lazy { folder.newFile("a.abc").apply { writeText("OggS\u0000") } }

    private fun step(
        apps: Apps,
        chosen: Map<String, String> = emptyMap(),
        asks: Boolean = false,
        type: String? = null,
    ) = Opener(apps) { chosen }.stepFor(text, asks, type)

    private val two = mapOf(SOUND to listOf("a", "b"))

    @Test
    fun `the app of the person goes before the one of Android`() {
        assertEquals("b", (step(Fake(two, "a"), mapOf("abc" to "b")) as Step.Start).app)
        assertEquals("a", (step(Fake(two, "a")) as Step.Start).app)
    }

    @Test
    fun `a text opens here, unless the person has an app for it`() {
        text.writeText("only words")
        val apps = Fake(mapOf(TEXT to listOf("a", "b")), "a")
        assertEquals(Step.Text, step(apps))
        assertEquals(Step.Text, step(apps, type = TEXT))
        assertEquals("b", (step(apps, mapOf("abc" to "b")) as Step.Start).app)
        assertTrue(step(apps, asks = true) is Step.Ask)
    }

    @Test
    fun `a PDF opens here, whatever its name says`() {
        text.writeText("%PDF-1.7")
        val apps = Fake(mapOf(PDF to listOf("a", "b")), "a")
        assertEquals(Step.Pdf, step(apps))
        assertEquals("b", (step(apps, mapOf("abc" to "b")) as Step.Start).app)
        assertTrue(step(apps, asks = true) is Step.Ask)
    }

    @Test
    fun `a file of an office opens here, and one of Apple does not`() {
        val apps = Fake(emptyMap())
        val of = { name: String ->
            Opener(apps) { emptyMap() }.stepFor(folder.newFile(name), asks = false, type = null)
        }
        listOf("a.docx", "a.XLS", "a.odp", "a.rtf").forEach { assertEquals(it, Step.Office, of(it)) }
        assertTrue(of("a.pages") != Step.Office && of("a.csv") == Step.Text)
    }

    @Test
    fun `an app that is gone is forgotten`() =
        assertEquals("a", (step(Fake(two, "a"), mapOf("abc" to "gone")) as Step.Start).app)

    @Test
    fun `without a default the person chooses, but one app is no question`() {
        assertEquals(2, (step(Fake(two)) as Step.Ask).apps.size)
        assertEquals("a", (step(Fake(mapOf(SOUND to listOf("a")))) as Step.Start).app)
    }

    @Test
    fun `Open with always asks`() = assertTrue(step(Fake(two, "a"), mapOf("abc" to "b"), asks = true) is Step.Ask)

    @Test
    fun `a type from the person counts, whatever is in the file`() {
        val step = step(Fake(mapOf("image/*" to listOf("c"))), type = "image/*")
        assertEquals("image/*", (step as Step.Start).type)
    }

    @Test
    fun `no app, no type, or an archive under another name`() {
        assertTrue((step(Fake(emptyMap())) as Step.Unknown).hasNoApp)
        text.writeBytes(byteArrayOf(0, 1))
        assertTrue(!(step(Fake(two)) as Step.Unknown).hasNoApp)
        text.writeBytes("PK\u0003\u0004".toByteArray())
        assertEquals(Step.Archive, step(Fake(two)))
    }
}

private const val SOUND = "audio/ogg"
