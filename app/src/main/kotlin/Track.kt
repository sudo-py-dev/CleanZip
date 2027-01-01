package com.cleanfolder.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.io.File

internal enum class Screen {
    HOME,
    FOLDERS,
    EXTRACT,
    COMPRESS,
    CONVERT,
    JOBS,
    BENCHMARK,
    SETTINGS,
    HELP,
    HISTORY,
    BIN,
    NAMES,
    CLEAN,
    APPS,
    SAFE,
}

/** The way from the main screen to where the person is. Back goes the same way. */
internal class Track(
    steps: List<Screen> = listOf(Screen.HOME),
    entry: String? = null,
) {
    private var steps by mutableStateOf(steps) // why: Compose shows the last one

    /** The folder into which the main screen led. Back from it leads there again, and not further up. */
    var entry by mutableStateOf(entry) // why: the same
        private set

    val now get() = steps.last()

    fun isOn(screen: Screen) = screen in steps

    /** A screen that is on the way already is gone back to. */
    fun go(screen: Screen) {
        steps = steps.takeWhile { it != screen } + screen
    }

    fun back() {
        if (steps.size > 1) steps = steps.dropLast(1)
    }

    /** From the main screen, or back after files were chosen for it. */
    fun toSafe() {
        steps = listOf(Screen.HOME, Screen.SAFE)
    }

    fun toFolders(from: File? = entry?.let(::File)) {
        entry = from?.path
        steps = listOf(Screen.HOME, Screen.FOLDERS)
    }

    companion object {
        /** It outlives a turn of the phone. */
        val saver =
            Saver<Track, List<String>>(
                { track -> listOf(track.entry.orEmpty()) + track.steps.map { it.name } },
                { all -> Track(all.drop(1).map(Screen::valueOf), all.first().ifEmpty { null }) },
            )
    }
}

@Composable
internal fun rememberTrack() = rememberSaveable(saver = Track.saver) { Track() }
