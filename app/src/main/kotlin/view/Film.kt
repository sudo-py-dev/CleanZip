package com.cleanfolder.app.view

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.IOException

/** One video, played by Android itself. Nothing is loaded before the first touch. All times are in milliseconds. */
class Film(
    private val file: File,
    private val sound: AudioManager?,
    start: Int = 0,
    plays: Boolean = false,
    isOn: Boolean = false,
) {
    private val place = mutableIntStateOf(start)
    private val whole = mutableIntStateOf(0)
    private val wide = mutableFloatStateOf(0f)
    private val playing = mutableStateOf(plays)
    private val on = mutableStateOf(isOn)
    private val broken = mutableStateOf(false)

    val position get() = place.intValue
    val length get() = whole.intValue

    /** Wide by high. 0 until it is known. */
    val shape get() = wide.floatValue
    val isPlaying get() = playing.value

    /** It was started, so there is a place for its picture. */
    val isOn get() = on.value
    val isBroken get() = broken.value

    private var player: MediaPlayer? = null // why: Android gives and takes the place for the picture at any time
    private var isReady = false // why: until then Android refuses every other word

    private val attributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()

    /** The music of another app stops, and a phone call stops the video. */
    private val focus =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener {
                if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pause()
            }.build()

    fun turn() = if (isPlaying) pause() else play()

    private fun play() {
        if (length in 1..position) seek(0)
        on.value = true
        playing.value = true
        start()
    }

    private fun start() {
        if (!isReady || !isPlaying) return
        sound?.requestAudioFocus(focus)
        player?.start()
    }

    fun pause() {
        playing.value = false
        if (isReady) player?.pause()
    }

    fun seek(to: Int) {
        place.intValue = to
        if (isReady) player?.seekTo(to.toLong(), MediaPlayer.SEEK_CLOSEST)
    }

    internal fun follow() {
        if (isReady && isPlaying) player?.let { place.intValue = it.currentPosition }
    }

    /** Null: the place for the picture is gone, such as when the app is left. */
    fun showOn(surface: Surface?) {
        val known = player
        when {
            known != null -> {
                known.setSurface(surface)
                if (surface != null) seek(position) // or it stays black until it plays
            }
            surface != null -> load(surface)
        }
    }

    private fun load(surface: Surface) {
        val new = MediaPlayer().also { player = it }
        new.setAudioAttributes(attributes)
        new.setOnPreparedListener {
            isReady = true
            whole.intValue = it.duration
            seek(position)
            start()
        }
        new.setOnVideoSizeChangedListener { _, width, height ->
            if (height > 0) wide.floatValue = width.toFloat() / height
        }
        new.setOnCompletionListener {
            playing.value = false
            place.intValue = length
        }
        new.setOnErrorListener { _, _, _ -> fail() }
        try {
            new.setDataSource(file.path)
            new.setSurface(surface)
            new.prepareAsync()
        } catch (_: IOException) {
            fail()
        } catch (_: RuntimeException) {
            fail() // why: a strange file ends the player of Android in many ways
        }
    }

    private fun fail(): Boolean {
        close()
        playing.value = false
        broken.value = true
        return true
    }

    fun close() {
        isReady = false
        player?.release()
        player = null
        sound?.abandonAudioFocusRequest(focus)
    }
}

/** It goes on at its place after the phone is turned, and ends with its page. */
@Composable
internal fun rememberFilm(file: File): Film {
    val sound = LocalContext.current.getSystemService(AudioManager::class.java)
    val saver =
        listSaver<Film, Any>(
            { listOf(it.position, it.isPlaying, it.isOn) },
            { Film(file, sound, it[0] as Int, it[1] as Boolean, it[2] as Boolean) },
        )
    val film = rememberSaveable(file, saver = saver) { Film(file, sound) }
    DisposableEffect(film) { onDispose(film::close) }
    LaunchedEffect(film, film.isPlaying) { while (film.isPlaying) withFrameMillis { film.follow() } }
    return film
}
