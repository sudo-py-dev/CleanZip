package com.cleanfolder.app.office

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Study
import com.cleanfolder.app.settings.TextLook

/** How big the letters are. It is kept when the fingers are gone. */
internal class Nearer(
    first: Float,
    private val onKeep: (Float) -> Unit,
) {
    var now by mutableFloatStateOf(first) // why: two fingers change it
        private set

    fun pinch(change: Float) {
        now = (now * change).coerceIn(SMALLEST, BIGGEST)
    }

    fun keep() = onKeep(now)

    fun step(count: Int) {
        now = (now + count * STEP).coerceIn(SMALLEST, BIGGEST)
        keep()
    }

    private companion object {
        const val SMALLEST = 0.6f
        const val BIGGEST = 3f
        const val STEP = 0.1f
    }
}

@Composable
internal fun StoryScreen(
    study: Study,
    story: Story,
    look: TextLook,
    notice: Notice?,
    actions: OfficeActions,
) {
    val list = rememberLazyListState(study.start)
    val place by remember(list) { derivedStateOf { list.firstVisibleItemIndex } }
    LaunchedEffect(place) { actions.onPlace(place) }
    val near = remember { Nearer(look.near, actions.onNear) }
    val searching = rememberSearching()
    val word = searching.word
    val hits = rememberHits(story, word, story::find)
    val now = hits?.getOrNull(searching.at)
    val ink = remember(look.hasDarkPaper) { PaperInk(look.hasDarkPaper) }
    val seen =
        remember(ink, near.now, hits, now) {
            StoryLook(ink, near.now, study.pictures, word.orEmpty(), hits.orEmpty(), now, actions.onLink)
        }
    OfficeFrame(study, look, notice, actions, searching, hits?.size, { StoryPress(story, study.pictures) }, near) {
        StoryPage(story, list, seen, near::pinch, near::keep)
    }
}
