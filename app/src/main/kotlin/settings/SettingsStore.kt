package com.cleanzip.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanzip.app.engine.Format
import com.cleanzip.app.ui.theme.Appearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ExtractTo { NEW_FOLDER, ASK }

/** What a person chose. */
data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    /** A language code, or empty for the language of the phone. Android 13 and newer keep it themselves. */
    val language: String = "",
    val extractTo: ExtractTo = ExtractTo.NEW_FOLDER,
    /** What a new archive is at first. */
    val format: Format = Format.ZIP,
    /** Paths of folders that a person wants to find again, the newest last. */
    val favorites: List<String> = emptyList(),
)

class SettingsStore(
    private val saved: SharedPreferences,
) {
    constructor(context: Context) : this(context.getSharedPreferences("settings", Context.MODE_PRIVATE))

    private val now = MutableStateFlow(read())
    val state: StateFlow<Settings> = now.asStateFlow()

    fun change(how: (Settings) -> Settings) {
        val next = how(now.value)
        saved.edit {
            putString(APPEARANCE, next.appearance.name)
            putString(LANGUAGE, next.language)
            putString(EXTRACT_TO, next.extractTo.name)
            putString(FORMAT, next.format.name)
            putString(FAVORITES, next.favorites.joinToString(BETWEEN))
        }
        now.value = next
    }

    /** A word that this version does not know is the first choice. */
    private fun read(): Settings {
        val first = Settings()
        return Settings(
            Appearance.entries.find { it.name == saved.getString(APPEARANCE, null) } ?: first.appearance,
            saved.getString(LANGUAGE, null) ?: first.language,
            ExtractTo.entries.find { it.name == saved.getString(EXTRACT_TO, null) } ?: first.extractTo,
            Format.entries.find { it.name == saved.getString(FORMAT, null) } ?: first.format,
            saved.getString(FAVORITES, null)?.split(BETWEEN)?.filter { it.isNotEmpty() } ?: first.favorites,
        )
    }

    private companion object {
        const val APPEARANCE = "appearance"
        const val LANGUAGE = "language"
        const val EXTRACT_TO = "extractTo"
        const val FORMAT = "format"
        const val FAVORITES = "favorites"
        const val BETWEEN = "//" // no path has it
    }
}
