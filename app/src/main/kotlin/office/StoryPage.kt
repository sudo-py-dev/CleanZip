package com.cleanfolder.app.office

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.pinches
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.write.findAll
import kotlin.math.roundToInt

/** A text as wide as the screen. Two fingers make its letters bigger and smaller, and the lines find their new place. */
@Composable
internal fun StoryPage(
    story: Story,
    list: LazyListState,
    look: StoryLook,
    onNear: (Float) -> Unit,
    onNearEnd: () -> Unit,
) {
    val now = look.now
    LaunchedEffect(now) { if (now != null) list.scrollToItem(now.place, ABOVE) }
    val side = rememberScrollState()
    val pinch =
        Modifier.pinches(list, onNearEnd) { change, _, _ ->
            onNear(change)
            val into = (list.firstVisibleItemScrollOffset * change).roundToInt()
            list.requestScrollToItem(list.firstVisibleItemIndex, into)
        }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(look.ink.paper)).then(pinch), Alignment.TopCenter) {
        val room = minOf(maxWidth, Size.contentMax) - Space.l * 2
        SelectionContainer(Modifier.widthIn(max = Size.contentMax)) {
            LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(Space.l)) {
                if (story.isBare) item(key = BARE) { Remark(R.string.only_words, look.ink) }
                itemsIndexed(story.lines) { at, part ->
                    val next = story.lines.getOrNull(at + 1)
                    val space =
                        when {
                            // The pieces of one table touch each other, and the lines of a list stand closer together
                            part is Part.Table && next is Part.Table -> Space.none
                            part is Part.Line && part.mark != null && (next as? Part.Line)?.mark != null -> Space.xs
                            else -> Space.m
                        }
                    Box(Modifier.fillMaxWidth().padding(bottom = space)) { StoryPart(part, look, side, room) }
                }
                if (story.isCut) item(key = CUT) { Remark(R.string.is_cut, look.ink) }
            }
        }
    }
}

@Composable
internal fun Remark(
    words: Int,
    ink: PaperInk,
) = Row(
    Modifier.fillMaxWidth().padding(bottom = Space.m),
    Arrangement.spacedBy(Space.s),
    Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_info), null, Modifier.size(Size.iconSmall), Color(ink.quiet))
    Text(stringResource(words), color = Color(ink.quiet), style = MaterialTheme.typography.bodyMedium)
}

/** All places of [word], in tables too. */
internal fun Story.find(word: String): List<StoryHit> =
    lines.flatMapIndexed { at, part ->
        part.texts().flatMap { line -> findAll(line.text, word).map { StoryHit(at + if (isBare) 1 else 0, line, it) } }
    }

private fun Part.texts(): List<Part.Line> =
    when (this) {
        is Part.Line -> listOf(this)
        is Part.Table -> rows.flatMap { row -> row.flatMap { cell -> cell.parts.flatMap { it.texts() } } }
        is Part.Shot -> emptyList()
    }

private const val BARE = "bare"
private const val CUT = "cut"

/** So many pixels of what stands before it are still seen. */
private const val ABOVE = -160
