package com.cleanfolder.app.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A photo that comes closer, and never leaves the screen. */
class ZoomTest {
    private val screen = Size(100f, 200f)
    private val photo = screen.fits(2f)
    private val zoom = Zoom()

    private fun move(
        change: Float = 1f,
        pan: Offset = Offset.Zero,
        at: Offset = Offset(50f, 100f),
    ) = zoom.move(change, pan, at, screen, photo)

    @Test
    fun `a wide photo reaches the sides, and a high one the top`() {
        assertEquals(Size(100f, 50f), photo)
        assertEquals(Size(20f, 200f), screen.fits(0.1f))
    }

    @Test
    fun `it is never smaller than the screen, and never closer than allowed`() {
        assertFalse(move(0.2f))
        assertEquals(1f, zoom.scale)
        assertTrue(move(100f))
        assertEquals(Zoom.CLOSEST, zoom.scale)
    }

    @Test
    fun `what is under the finger stays there`() {
        move(2f, at = Offset(75f, 100f))
        assertEquals(Offset(-25f, 0f), zoom.offset)
    }

    @Test
    fun `at its edge it stops, so the next photo can come`() {
        move(2f)
        assertTrue(move(pan = Offset(500f, 500f)))
        assertEquals("Twice as wide as the screen, and still lower than it", Offset(50f, 0f), zoom.offset)
        assertFalse(move(pan = Offset(5f, 0f)))
        zoom.rest()
        assertEquals(Offset.Zero, zoom.offset)
    }
}
