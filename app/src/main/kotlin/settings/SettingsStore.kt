package com.cleanzip.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanzip.app.engine.Choice
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Manner
import com.cleanzip.app.files.Look
import com.cleanzip.app.ui.theme.Appearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ExtractTo { BESIDE, SAME, ASK }

enum class FirstFolder { PHONE, DOWNLOAD, LAST }

/** How archives are extracted when nobody says something else. */
data class Extracting(
    val to: ExtractTo = ExtractTo.BESIDE,
    /** The path for [ExtractTo.SAME]. */
    val folder: String = "",
    /** Trip.rar goes into a new folder Trip. */
    val hasOwnFolder: Boolean = true,
    val showsFiles: Boolean = true,
    /** The page with the options comes each time. */
    val asks: Boolean = true,
    val manner: Manner = Manner(),
)

/** The list of files. */
data class Listing(
    val look: Look = Look(),
    val hasDates: Boolean = true,
    val hasSizes: Boolean = true,
    val first: FirstFolder = FirstFolder.DOWNLOAD,
    /** The last folders and archives are in the side menu. */
    val hasHistory: Boolean = true,
)

/** The pages to write and to read. */
data class TextLook(
    val letters: Int = 15,
    /** A long line goes on below. Otherwise the page moves to the side. */
    val wraps: Boolean = true,
    /** A PDF has dark pages and light letters. */
    val hasDarkPaper: Boolean = false,
) {
    fun bigger() = copy(letters = (letters + STEP).coerceAtMost(BIGGEST))

    fun smaller() = copy(letters = (letters - STEP).coerceAtLeast(SMALLEST))

    private companion object {
        const val SMALLEST = 9
        const val BIGGEST = 33
        const val STEP = 2
    }
}

/** What a person chose. */
data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    /** A language code, or empty for the language of the phone. Android 13 and newer keep it themselves. */
    val language: String = "",
    val extracting: Extracting = Extracting(),
    /** What a new archive is at first. */
    val format: Format = Format.ZIP,
    /** Paths of folders that a person wants to find again, the newest last. */
    val favorites: List<String> = emptyList(),
    val listing: Listing = Listing(),
    /** The app that always opens files with this ending. */
    val openers: Map<String, String> = emptyMap(),
    val text: TextLook = TextLook(),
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
            putString(FORMAT, next.format.name)
            putString(FAVORITES, next.favorites.joinToString(BETWEEN))
            putString(OPENERS, next.openers.entries.joinToString(BETWEEN) { "${it.key}$IS${it.value}" })
            putInt(LETTERS, next.text.letters)
            putBoolean(WRAPS, next.text.wraps)
            putBoolean(DARK_PAPER, next.text.hasDarkPaper)
            next.extracting.run {
                putString(EXTRACT_TO, to.name)
                putString(FOLDER, folder)
                putBoolean(OWN_FOLDER, hasOwnFolder)
                putBoolean(SHOWS_FILES, showsFiles)
                putBoolean(ASKS, asks)
                putString(CLASH, manner.clash?.name)
                putBoolean(KEEPS_BROKEN, manner.keepsBroken)
                putBoolean(FLAT, manner.isFlat)
            }
            next.listing.run {
                putString(SORT, look.sort.name)
                putBoolean(HIDDEN, look.hasHidden)
                putBoolean(DATES, hasDates)
                putBoolean(SIZES, hasSizes)
                putString(FIRST, first.name)
                putBoolean(HISTORY, hasHistory)
            }
        }
        now.value = next
    }

    private fun read(): Settings {
        val first = Settings()
        return Settings(
            one(APPEARANCE) ?: first.appearance,
            saved.getString(LANGUAGE, null) ?: first.language,
            readExtracting(first.extracting),
            one(FORMAT) ?: first.format,
            saved.getString(FAVORITES, null)?.split(BETWEEN)?.filter { it.isNotEmpty() } ?: first.favorites,
            readListing(first.listing),
            readOpeners(),
            TextLook(
                saved.getInt(LETTERS, first.text.letters),
                saved.getBoolean(WRAPS, first.text.wraps),
                saved.getBoolean(DARK_PAPER, first.text.hasDarkPaper),
            ),
        )
    }

    private fun readOpeners() =
        saved
            .getString(OPENERS, null)
            .orEmpty()
            .split(BETWEEN)
            .filter { IS in it }
            .associate { it.substringBefore(IS) to it.substringAfter(IS) }

    private fun readExtracting(first: Extracting) =
        Extracting(
            one(EXTRACT_TO) ?: first.to,
            saved.getString(FOLDER, null) ?: first.folder,
            saved.getBoolean(OWN_FOLDER, first.hasOwnFolder),
            saved.getBoolean(SHOWS_FILES, first.showsFiles),
            saved.getBoolean(ASKS, first.asks),
            Manner(
                one<Choice>(CLASH),
                saved.getBoolean(KEEPS_BROKEN, first.manner.keepsBroken),
                saved.getBoolean(FLAT, first.manner.isFlat),
            ),
        )

    private fun readListing(first: Listing) =
        Listing(
            Look(one(SORT) ?: first.look.sort, saved.getBoolean(HIDDEN, first.look.hasHidden)),
            saved.getBoolean(DATES, first.hasDates),
            saved.getBoolean(SIZES, first.hasSizes),
            one(FIRST) ?: first.first,
            saved.getBoolean(HISTORY, first.hasHistory),
        )

    /** Null for a word that this version does not know. Then it is the first choice. */
    private inline fun <reified T : Enum<T>> one(key: String): T? =
        saved.getString(key, null)?.let { name -> enumValues<T>().find { it.name == name } }

    private companion object {
        const val APPEARANCE = "appearance"
        const val LANGUAGE = "language"
        const val FORMAT = "format"
        const val FAVORITES = "favorites"
        const val OPENERS = "openers"
        const val LETTERS = "letters"
        const val WRAPS = "wrapsLines"
        const val DARK_PAPER = "darkPaper"
        const val EXTRACT_TO = "extractTo"
        const val FOLDER = "extractFolder"
        const val OWN_FOLDER = "ownFolder"
        const val SHOWS_FILES = "showsFiles"
        const val ASKS = "asksOptions"
        const val CLASH = "clash"
        const val KEEPS_BROKEN = "keepsBroken"
        const val FLAT = "flat"
        const val SORT = "sort"
        const val HIDDEN = "hidden"
        const val DATES = "dates"
        const val SIZES = "sizes"
        const val FIRST = "firstFolder"
        const val HISTORY = "history"
    }
}

/** Between an ending and its app. */
private const val IS = "="

/** Between two paths. No path has it. */
internal const val BETWEEN = "//"
