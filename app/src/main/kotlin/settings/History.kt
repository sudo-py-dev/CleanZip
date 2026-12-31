package com.cleanzip.app.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** The folders and archives that were opened last, the newest first. They stay on this phone. */
class History(
    private val saved: SharedPreferences,
) {
    private val now = MutableStateFlow(read())
    val places: StateFlow<List<File>> = now.asStateFlow()

    fun add(place: File) = keep((listOf(place) + (now.value - place)).take(MOST))

    /** The folder of the last visit. */
    var last: File?
        get() = saved.getString(LAST, null)?.let(::File)
        set(folder) = saved.edit { putString(LAST, folder?.path) } // why: it is the store itself

    fun clear() = keep(emptyList())

    private fun keep(places: List<File>) {
        saved.edit { putString(PLACES, places.joinToString(BETWEEN) { it.path }) }
        now.value = places
    }

    private fun read() =
        saved
            .getString(PLACES, null)
            .orEmpty()
            .split(BETWEEN)
            .filter { it.isNotEmpty() }
            .map(::File)

    private companion object {
        const val LAST = "last"
        const val PLACES = "places"
        const val MOST = 20
    }
}
