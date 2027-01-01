package com.cleanfolder.app.files

import java.io.File
import java.text.Normalizer
import java.util.Locale

/** What a person looks for: all words, in any order, in small or capital letters. */
class Wanted(
    text: String,
) {
    private val words = keyOf(text).split(' ').filter { it.isNotEmpty() }

    val isEmpty = words.isEmpty()

    fun fits(name: String): Boolean = keyOf(name).let { key -> words.all { it in key } }

    /** Where its words stand in a [text] that is shown. */
    fun placesIn(text: String): List<IntRange> =
        words.flatMap { word ->
            generateSequence(text.indexOf(word, ignoreCase = true)) { text.indexOf(word, it + word.length, true) }
                .takeWhile { it >= 0 }
                .map { it until it + word.length }
        }

    /** One name can be written in two ways that look the same. */
    private fun keyOf(text: String) = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
}

/**
 * Looks below [start], the nearest folders first, and tells what was found until now. Without [start] everywhere.
 * Gives one more than [most] when there is more.
 */
fun Folders.find(
    start: File?,
    wanted: Wanted,
    most: Int,
    isStopped: () -> Boolean,
    /** Only these. */
    holds: (Item) -> Boolean = { true },
    onFound: (List<Item>) -> Unit,
): List<Item> {
    val waiting = ArrayDeque(listOf(start))
    val found = mutableListOf<Item>()
    while (waiting.isNotEmpty() && found.size <= most && !isStopped()) {
        val items = list(waiting.removeFirst()).orEmpty()
        waiting += items.filter { it.isFolder }.map { it.file }
        val new =
            items.filter {
                it.kind != Kind.PHONE &&
                    it.kind != Kind.CARD &&
                    wanted.fits(
                        it.file.name,
                    ) &&
                    holds(it)
            }
        found += new
        if (new.isNotEmpty()) onFound(found.take(most))
    }
    return found.take(most + 1)
}
