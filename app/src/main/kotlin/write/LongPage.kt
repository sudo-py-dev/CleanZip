package com.cleanfolder.app.write

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cleanfolder.app.ui.theme.LocalInk
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A text that is too long to write in. Only the lines on the screen are made, so its length does not matter. */
@Composable
internal fun LongPage(
    text: String,
    found: Found,
    letters: Int,
    modifier: Modifier,
) {
    val rows by produceState<Rows?>(null, text) { value = withContext(Dispatchers.Default) { Rows(text) } }
    val all = rows ?: return
    val list = rememberLazyListState()
    val now = found.span?.from
    LaunchedEffect(now) { if (now != null) list.scrollToItem((all.at(now) - ABOVE).coerceAtLeast(0)) }
    val size = letters.sp
    val number = MaterialTheme.typography.bodySmall
    // Wide enough for the last one
    val wide = with(LocalDensity.current) { (number.fontSize * all.lines.toString().length * DIGIT).toDp() }
    OnItsSide(text.take(FIRST)) {
        SelectionContainer(modifier) {
            LazyColumn(state = list) {
                items(all.size) { row ->
                    val isNow = now != null && all.at(now) == row
                    val back = if (isNow) LocalInk.current.found else Color.Transparent
                    Row(
                        Modifier.fillMaxWidth().background(back).padding(horizontal = Space.s),
                        Arrangement.spacedBy(Space.s),
                    ) {
                        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
                        val name = all.number(row)?.toString().orEmpty()
                        Text(name, Modifier.width(wide), quiet, textAlign = TextAlign.End, style = number)
                        Text(
                            all.text(row),
                            Modifier.weight(1f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = size,
                            lineHeight = size * LINE,
                        )
                    }
                }
            }
        }
    }
}

/** The lines of a text. A very long one is cut into some, because no page can show it whole. */
internal class Rows(
    private val text: String,
) {
    private val starts = startsOf(text)
    val lines = starts.size
    private val cuts =
        starts
            .flatMapIndexed { line, start ->
                val end = starts.getOrNull(line + 1) ?: text.length
                (start..maxOf(start, end - 1) step MOST).toList()
            }.toIntArray()
    val size = cuts.size

    fun at(place: Int) = cuts.binarySearch(place).let { if (it >= 0) it else -it - 2 }

    /** Null for the rest of a line. */
    fun number(row: Int) = starts.binarySearch(cuts[row]).takeIf { it >= 0 }?.plus(1)

    fun text(row: Int) = text.substring(cuts[row], cuts.getOrElse(row + 1) { text.length }).trimEnd('\n', '\r')

    private companion object {
        const val MOST = 1_000
    }
}

private const val ABOVE = 4

/** How wide a digit is beside its height. */
private const val DIGIT = 0.62f
private const val FIRST = 1_000
private const val LINE = 1.35f
