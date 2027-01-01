package com.cleanfolder.app.view

import android.graphics.SurfaceTexture
import android.os.Looper
import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import java.io.File
import java.time.Duration

/** A video with the player of Android, which is made up here. */
@RunWith(RobolectricTestRunner::class)
class FilmTest {
    private val file = File("/phone/Dive.mp4")
    private val surface = Surface(SurfaceTexture(0))

    private fun known() =
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(file.path), ShadowMediaPlayer.MediaInfo(10_000, 0))

    private fun pass(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun begun(film: Film = Film(file, null)) =
        film.also {
            it.turn()
            it.showOn(surface)
            pass(0)
        }

    @Test
    fun `it plays, stops, and goes on at its place`() {
        known()
        val film = begun()
        assertEquals(10_000, film.length)
        pass(3_000)
        film.follow()
        assertEquals(3_000, film.position)
        film.turn()
        pass(3_000)
        film.follow()
        assertEquals(3_000, film.position)
        film.seek(8_000)
        film.turn()
        pass(1_000)
        film.follow()
        assertEquals(9_000, film.position)
    }

    @Test
    fun `at its end it stops, and the next touch begins again`() {
        known()
        val film = begun()
        pass(11_000)
        assertFalse(film.isPlaying)
        assertEquals(10_000, film.position)
        film.turn()
        assertTrue(film.isPlaying)
        assertEquals(0, film.position)
    }

    @Test
    fun `after the phone is turned it goes on where it was`() {
        known()
        val film = Film(file, null, start = 4_000, plays = true, isOn = true)
        film.showOn(surface)
        pass(1_000)
        film.follow()
        assertEquals(5_000, film.position)
    }

    @Test
    fun `a video that cannot be played says so`() {
        val film = begun()
        assertTrue(film.isBroken)
        assertFalse(film.isPlaying)
        film.close()
    }
}
