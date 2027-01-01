package com.cleanfolder.app.write

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.cleanfolder.app.ui.RowCheck
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** A Markdown text without its signs. [top] is the line where it begins. */
@Composable
internal fun ReadPage(
    blocks: List<Block>,
    top: Int,
    modifier: Modifier,
    onTop: (Int) -> Unit,
    onTick: (Int) -> Unit,
    onLink: (String) -> Unit,
) {
    val list = rememberLazyListState(blocks.indexOfLast { it.line <= top }.coerceAtLeast(0))
    LaunchedEffect(blocks) {
        snapshotFlow { list.firstVisibleItemIndex }.collect { at -> blocks.getOrNull(at)?.let { onTop(it.line) } }
    }
    SelectionContainer(modifier) {
        LazyColumn(state = list, contentPadding = PaddingValues(Space.l)) {
            itemsIndexed(blocks) { at, block ->
                // The lines of a list stand closer together
                val isNext = block is Block.Point && blocks.getOrNull(at + 1) is Block.Point
                Box(Modifier.fillMaxWidth().padding(bottom = if (isNext) Space.xs else Space.m)) {
                    OnItsSide(block.plain()) { OneBlock(block, onTick, onLink) }
                }
            }
        }
    }
}

/** The words that say from which side it is read. Code always begins on the left. */
private fun Block.plain() =
    when (this) {
        is Block.Heading -> words
        is Block.Lines -> words
        is Block.Point -> words
        is Block.Table -> rows.first().flatten()
        is Block.Code, is Block.Rule -> emptyList()
    }.joinToString("") { it.text }

@Composable
private fun OneBlock(
    block: Block,
    onTick: (Int) -> Unit,
    onLink: (String) -> Unit,
) = when (block) {
    is Block.Heading -> {
        val type = MaterialTheme.typography
        val styles = listOf(type.headlineMedium, type.headlineSmall, type.titleLarge, type.titleMedium)
        Text(
            block.words.styled(onLink),
            Modifier.fillMaxWidth().padding(top = Space.s).semantics { heading() },
            style = styles.getOrElse(block.level - 1) { type.titleSmall },
        )
    }
    is Block.Lines -> if (block.isQuote) Quote(block, onLink) else Paragraph(block.words, onLink)
    is Block.Point -> Point(block, onTick, onLink)
    is Block.Code -> CodeBox(block.text)
    is Block.Table -> Table(block, onLink)
    is Block.Rule -> HorizontalDivider(Modifier.padding(vertical = Space.s))
}

@Composable
private fun Paragraph(
    words: List<Words>,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) = Text(words.styled(onLink), modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Quote(
    quote: Block.Lines,
    onLink: (String) -> Unit,
) = Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(Space.m)) {
    VerticalDivider(Modifier.fillMaxHeight(), Space.xs, MaterialTheme.colorScheme.secondary)
    Text(
        quote.words.styled(onLink),
        Modifier.padding(vertical = Space.xs),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** With a box the whole line can be pressed. */
@Composable
private fun Point(
    point: Block.Point,
    onTick: (Int) -> Unit,
    onLink: (String) -> Unit,
) {
    val isTicked = point.isTicked
    val press =
        if (isTicked == null) {
            Modifier
        } else {
            Modifier.toggleable(isTicked, role = Role.Checkbox) { onTick(point.line) }.heightIn(min = Size.touchMin)
        }
    Row(
        Modifier.fillMaxWidth().padding(start = Space.xl * point.depth).then(press),
        Arrangement.spacedBy(Space.s),
        if (isTicked == null) Alignment.Top else Alignment.CenterVertically,
    ) {
        if (isTicked == null) {
            val mark = point.number ?: DOT
            val color = MaterialTheme.colorScheme.secondary
            Text(mark, Modifier.widthIn(min = Space.l), color, style = MaterialTheme.typography.bodyLarge)
        } else {
            RowCheck(ToggleableState(isTicked), "")
        }
        Paragraph(point.words, onLink, Modifier.weight(1f))
    }
}

/** Its lines are not broken, so it moves to the side. */
@Composable
private fun CodeBox(text: String) =
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(Corner.card))
            .horizontalScroll(rememberScrollState())
            .padding(Space.m),
        fontFamily = FontFamily.Monospace,
        softWrap = false,
        style = MaterialTheme.typography.bodyMedium,
    )

@Composable
private fun Table(
    table: Block.Table,
    onLink: (String) -> Unit,
) = Column(Modifier.fillMaxWidth().border(Size.line, MaterialTheme.colorScheme.outlineVariant)) {
    table.rows.forEachIndexed { index, row ->
        if (index > 0) HorizontalDivider()
        val back = MaterialTheme.colorScheme.run { if (index == 0) secondaryContainer else surface }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(back)) {
            row.forEachIndexed { place, cell ->
                if (place > 0) VerticalDivider(Modifier.fillMaxHeight())
                Text(
                    cell.styled(onLink),
                    Modifier.weight(1f).padding(horizontal = Space.m, vertical = Space.s),
                    fontWeight = FontWeight.SemiBold.takeIf { index == 0 },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private const val DOT = "\u2022"
