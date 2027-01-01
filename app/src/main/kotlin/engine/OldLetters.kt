package com.cleanfolder.app.engine

/**
 * Names from before Unicode do not say in which letters they are. The engine keeps each byte that it cannot read as a
 * sign from [KEPT]. When these bytes make Hebrew words, in the letters of DOS or of Windows, they are shown as Hebrew.
 */
internal object OldLetters {
    private const val KEPT = 0xEF00
    private val hebrew = '\u05D0'..'\u05EA'

    // The marks for short words, as in \u05D3\u05D5\u05F4\u05D7, are only in the letters of Windows
    private val dos = (0x80..0x9A).associateWith { hebrew.first + (it - 0x80) }
    private val windows =
        (0xE0..0xFA).associateWith { hebrew.first + (it - 0xE0) } +
            mapOf(0xD7 to '\u05F3', 0xD8 to '\u05F4', 0x96 to '\u2013', 0x97 to '\u2014', 0xA0 to ' ')

    private val word = Regex("[\\p{L}\u05F3\u05F4]{2,}")

    // Five letters have another form, and it stands only at the end of a word. Words of other languages break this
    private const val INSIDE = "[\u05D0-\u05D9\u05DB\u05DC\u05DE\u05E0-\u05E2\u05E4\u05E6-\u05EA]"
    private val hebrewWord = Regex("(?:$INSIDE[\u05F3\u05F4]?)+[\u05D0-\u05EA]?\u05F3?")

    /** The names of one archive, in their order. All of them together tell if it is Hebrew. */
    fun repaired(names: List<String>): List<String> {
        if (names.none { name -> name.any(::isKept) }) return names
        val (read, surplus) =
            listOf(dos, windows)
                .map { letters -> names.map { it.read(letters) } }
                .map { it to surplusOf(it.filterNotNull()) }
                .maxBy { it.second }
        return if (surplus > 0) names.zip(read) { old, new -> new ?: old } else names
    }

    private fun isKept(sign: Char) = sign.code - KEPT in 0x80..0xFF

    /** Null when nothing is to be read, or not all of it is in these [letters]. */
    private fun String.read(letters: Map<Int, Char>): String? {
        if (none(::isKept)) return null
        val signs = map { if (isKept(it)) letters[it.code - KEPT] else it }
        return signs.filterNotNull().takeIf { it.size == length }?.joinToString("")
    }

    /** So many more words are Hebrew than are not. */
    private fun surplusOf(names: List<String>) =
        names
            .flatMap { name -> word.findAll(name).map { it.value } }
            .filter { word -> word.any { it in hebrew } }
            .sumOf { word -> if (hebrewWord.matches(word)) 1L else -1L }
}
