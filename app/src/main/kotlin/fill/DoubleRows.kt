package com.cleanfolder.app.fill

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Filled
import com.cleanfolder.app.files.Twins
import com.cleanfolder.app.ui.Hint
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.sizeText

internal fun LazyListScope.doubles(
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    val twins = filled.twins
    when {
        twins == null -> item(COMPARING) { Comparing(filled.part ?: 0f) }
        twins.isEmpty() -> item(COMPARING) { Hint(stringResource(R.string.no_doubles)) }
        else -> {
            item(COMPARING) {
                PressRow(
                    R.drawable.ic_select_all,
                    stringResource(R.string.tick_doubles),
                    control = {},
                    onClick = actions.onTickAll,
                )
            }
            twins.forEach { same -> one(same, filled, actions, boxes) }
        }
    }
}

private fun LazyListScope.one(
    same: Twins,
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    val size = same.items.first().amount ?: 0
    item("twins ${same.items.first().file.path}") {
        val count = same.items.size
        Hint(pluralStringResource(R.plurals.the_same, count, count, sizeText(size)))
    }
    items(same.items, key = { it.file.path }) {
        FileRow(
            it,
            it.file in filled.chosen,
            actions,
            boxes,
            filled.chosen.isNotEmpty(),
            Modifier.animateItem(),
            hasWay = true,
        )
    }
}

private const val COMPARING = "comparing"
