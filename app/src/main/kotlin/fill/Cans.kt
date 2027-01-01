package com.cleanfolder.app.fill

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.FillLine
import com.cleanfolder.app.desk.Filled
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.SoftButton
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Space

/** One thing that can go. */
internal class CanLine(
    val key: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    val title: Int,
    val about: Int,
    /** Null: it is not known. */
    val size: Long?,
    /** Null: it does not open. */
    val line: FillLine?,
    val button: Int,
    val onPress: () -> Unit,
)

/** Only what is there. First what goes with one touch. */
internal fun linesOf(
    filled: Filled,
    actions: FillActions,
): List<CanLine> {
    if (!filled.fill.isDone) return emptyList()
    val cache =
        actions.onCache?.takeIf { filled.isPhone }?.let {
            val color = KindColors.cache
            val (title, about) = R.string.cache to R.string.cache_about
            CanLine("cache", R.drawable.ic_cache, color, title, about, filled.cache, null, R.string.clear, it)
        }
    val size = filled.fill.bin
    val bin =
        CanLine(
            "bin",
            R.drawable.ic_delete,
            KindColors.apps,
            R.string.bin,
            R.string.bin_waits,
            size,
            null,
            R.string.empty_it,
            actions.onEmptyBin,
        ).takeIf { size > 0 }
    val files =
        Can.entries.mapNotNull { can ->
            val items = filled.itemsOf(can.line)
            val isDoubles = can.line == FillLine.Doubles
            if (items.isEmpty() && !isDoubles) return@mapNotNull null
            val waste = if (isDoubles) filled.twins?.sumOf { it.waste } else items.sumOf { it.amount ?: 0 }
            val button = if (filled.open == can.line) R.string.close_it else R.string.look
            CanLine(can.name, can.icon, can.color, can.title, can.about, waste, can.line, button) {
                actions.onTurn(can.line)
            }
        }
    return listOfNotNull(cache, bin) + files
}

/** Its size. Once it is open also what it is about. */
@Composable
internal fun CanRow(
    line: CanLine,
    isOpen: Boolean,
    modifier: Modifier,
) {
    val size = line.size?.let { sizeText(it) }
    val about = stringResource(line.about).takeIf { isOpen || size == null }
    ThingRow(
        { PlainIcon(line.icon, line.color) },
        stringResource(line.title),
        listOfNotNull(size, about).joinToString(" \u00B7 "),
        modifier.clickable(onClick = line.onPress),
    ) { SoftButton(stringResource(line.button), line.onPress, Modifier.padding(end = Space.m)) }
}
