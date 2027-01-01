package com.cleanfolder.app.pdf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.delay

/** One place where the word stands. */
internal class Hit(
    val page: Int,
    val areas: List<Rect>,
)

/** What was found so far. */
internal class Hunt(
    val hits: List<Hit> = emptyList(),
    val isDone: Boolean = true,
) {
    fun on(page: Int) = hits.filter { it.page == page }
}

/** Looks from the page [from] to the end, and then from the first page, so the nearest place is the first one. */
@Composable
internal fun rememberHunt(
    leaves: Leaves,
    word: String?,
    from: () -> Int,
): State<Hunt> =
    produceState(Hunt(), leaves, word) {
        if (word.isNullOrBlank()) {
            value = Hunt()
            return@produceState
        }
        value = Hunt(isDone = false)
        delay(WAIT_MILLIS)
        val start = from()
        val hits = ArrayList<Hit>()
        for (step in 0 until leaves.count) {
            val page = (start + step) % leaves.count
            val new = leaves.find(page, word)
            new.mapTo(hits) { Hit(page, it) }
            if (new.isNotEmpty()) value = Hunt(hits.toList(), isDone = false)
            if (hits.size >= MOST) break
        }
        value = Hunt(hits, isDone = true)
    }

private const val WAIT_MILLIS = 250L
private const val MOST = 1_000
