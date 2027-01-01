package com.cleanfolder.app.write

/** Where [word] stands in [text]. Big and small letters are the same. After [MOST_FOUND] nobody counts on. */
internal fun findAll(
    text: String,
    word: String,
): List<Int> {
    if (word.isEmpty()) return emptyList()
    return generateSequence(text.indexOf(word, ignoreCase = true)) { text.indexOf(word, it + word.length, true) }
        .takeWhile { it >= 0 }
        .take(MOST_FOUND)
        .toList()
}

internal const val MOST_FOUND = 5_000
