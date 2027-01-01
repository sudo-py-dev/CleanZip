package com.cleanzip.app.settings

import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Manner
import com.cleanzip.app.files.Look
import com.cleanzip.app.ui.theme.Appearance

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
    /** How big the letters of a Word file are. 1 is the usual. */
    val near: Float = 1f,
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
