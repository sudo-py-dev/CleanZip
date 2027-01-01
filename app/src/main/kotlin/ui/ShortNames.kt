package com.cleanfolder.app.ui

/**
 * The name of a file or folder inside a sentence, a button or a way. A long one keeps its beginning and its end, where
 * the date, the number and the kind are. The whole one is on the page Info.
 */
fun short(name: String): String {
    if (name.length <= MOST) return together(name)
    val first = wholeAt(name, HEAD)
    val last = wholeAt(name, name.length - TAIL)
    return together("${name.substring(0, first).trimEnd()}\u2026${name.substring(last).trimStart()}")
}

/** /Phone/Download/Trip. Each step stays in its order, also when some are Hebrew and some are not. */
fun wayText(steps: List<String>) = steps.joinToString("") { "/${short(it)}" }

/** A picture letter is two signs, and half of it is a square. */
private fun wholeAt(
    name: String,
    at: Int,
) = if (name[at].isLowSurrogate()) at - 1 else at

private const val MOST = 32
private const val HEAD = 17
private const val TAIL = 14
