package com.cleanfolder.app.pdf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

/** The words that are chosen now. The finger is faster than the PDF, so only its newest place is asked for. */
internal class Choice(
    private val leaves: Leaves,
) {
    private class Wish(
        val page: Int,
        val from: Edge,
        val to: Edge,
    )

    private val wish = MutableStateFlow<Wish?>(null)

    var chosen by mutableStateOf<Chosen?>(null) // why: the finger changes it all the time
        private set

    /** Stays while its buttons go. */
    var last = "" // why: the same
        private set

    fun on(page: Int) = chosen?.takeIf { it.page == page }

    fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ) {
        wish.value = Wish(page, from, to)
    }

    fun leave() {
        wish.value = null
        chosen = null
    }

    suspend fun follow() =
        wish.filterNotNull().collect { now ->
            val next = leaves.choose(now.page, now.from, now.to) ?: return@collect
            // It was left meanwhile
            if (wish.value == null) return@collect
            chosen = next
            last = next.text
        }
}

@Composable
internal fun rememberChoice(leaves: Leaves) =
    remember(leaves) { Choice(leaves) }.also { choice -> LaunchedEffect(choice) { choice.follow() } }
