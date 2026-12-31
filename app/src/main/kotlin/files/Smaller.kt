package com.cleanzip.app.files

/**
 * Only each second, fourth or eighth dot of a picture is read, so that the shorter side is still about [side]. A made-up
 * picture can be a million dots long and one high, so all dots together have a limit too.
 */
internal fun stepFor(
    width: Int,
    height: Int,
    side: Int,
): Int {
    val step = (minOf(width, height) / side).takeHighestOneBit().coerceAtLeast(1)
    return generateSequence(step) { it * 2 }.first { (width.toLong() / it) * (height / it) <= MOST_DOTS }
}

private const val MOST_DOTS = 4_000_000L
