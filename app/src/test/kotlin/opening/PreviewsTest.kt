package com.cleanzip.app.opening

import android.content.Context
import android.graphics.Bitmap
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.stepFor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PreviewsTest {
    @get:Rule val folder = TemporaryFolder()
    private val context: Context = RuntimeEnvironment.getApplication()

    private fun photo(): File =
        folder.root.resolve("a.png").also { file ->
            val big = Bitmap.createBitmap(1_600, 1_200, Bitmap.Config.ARGB_8888)
            file.outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

    @Test
    fun `a big photo becomes a small picture`() {
        val small = checkNotNull(context.previewOf(photo(), Kind.PICTURE))
        assertTrue("${small.height}", small.height in 144..300)
    }

    @Test
    fun `a broken picture or film has none, and the list goes on`() {
        val bad = folder.newFile("a.jpg").apply { writeText("no picture") }
        assertNull(context.previewOf(bad, Kind.PICTURE))
        assertNull(context.previewOf(bad, Kind.MOVIE))
        assertNull(context.previewOf(bad, Kind.APP))
    }

    @Test
    fun `how much smaller`() {
        assertEquals(8, stepFor(1_600, 1_200, 144))
        assertEquals(1, stepFor(100, 4_000, 144))
        assertEquals("As long as a street", 16, stepFor(1_000, 1_000_000, 1_000))
        assertEquals(1, stepFor(-1, -1, 144))
    }

    @Test
    fun `a face is known at once the second time, and it is another one for another photo`() =
        runBlocking {
            val faces = PhoneFaces(context, PhoneApps(context), { emptyMap() })
            val photo = photo()
            assertNull(faces.known(photo.name, photo))
            val face = faces.find(photo.name, photo)
            assertNotNull(face)
            assertEquals(face, faces.known(photo.name, photo))
            assertNull(faces.find("a.xyz", null))
            photo.writeText("broken now")
            assertNull(faces.find(photo.name, photo))
        }
}
