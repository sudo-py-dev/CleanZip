package com.cleanzip.app.folders

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Group
import com.cleanzip.app.files.Item
import com.cleanzip.app.home.BigFace
import com.cleanzip.app.home.color
import com.cleanzip.app.home.icon
import com.cleanzip.app.live.rises
import com.cleanzip.app.ui.ComingBox
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import java.util.Calendar
import java.util.Locale

/** How many files of this kind there are, and how big they are together. */
@Composable
internal fun GroupRow(
    group: Group,
    items: List<Item>,
    onPickAll: () -> Unit,
) {
    val size = remember(items) { items.sumOf { it.amount ?: 0 } }
    ThingRow(
        { PlainIcon(group.icon, group.color) },
        pluralStringResource(R.plurals.files, items.size, items.size),
        sizeText(size),
        Modifier.lineBelow(),
    ) { IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), onClick = onPickAll) }
}

/** Pictures beside each other, a part for each month. */
internal fun LazyListScope.wall(
    items: List<Item>,
    columns: Int,
    state: DeskState,
    actions: FoldersActions,
    boxes: State<Float>,
) = monthsOf(items).forEach { (month, those) ->
    item("month $month") { Month(those.first().time) }
    items(those.chunked(columns), key = { it.first().file.path }) { line ->
        Row(
            Modifier.fillMaxWidth().padding(vertical = Space.hair / 2),
            Arrangement.spacedBy(Space.hair),
        ) {
            line.forEach { Picture(it, state, actions, boxes, Modifier.weight(1f).aspectRatio(1f)) }
            repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** They come sorted, so each month is one piece. */
internal fun monthsOf(items: List<Item>): Map<Int, List<Item>> {
    val day = Calendar.getInstance()
    return items.groupBy {
        day.timeInMillis = it.time
        day.get(Calendar.YEAR) * MONTHS + day.get(Calendar.MONTH)
    }
}

@Composable
private fun Month(time: Long) {
    val language: Locale = LocalResources.current.configuration.locales[0]
    val name =
        remember(time, language) { DateFormat.format(DateFormat.getBestDateTimePattern(language, "LLLLyyyy"), time) }
    Text(
        name.toString(),
        Modifier.padding(Space.l, Space.m, Space.l, Space.s).semantics { heading() },
        MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
private fun Picture(
    item: Item,
    state: DeskState,
    actions: FoldersActions,
    boxes: State<Float>,
    modifier: Modifier,
) {
    val name = item.file.name
    val isPicked = item.file in state.picked.orEmpty()
    val choose = stringResource(R.string.choose_name, name)
    val pick = { actions.onPick(item) }
    val touch =
        if (state.picked != null) {
            Modifier.toggleable(isPicked, role = Role.Checkbox) { pick() }
        } else {
            val hold = pick.takeIf { canPick(item, state) }
            Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = hold) { actions.onItem(item) }
        }
    Box(modifier.then(touch).semantics { contentDescription = name }, Alignment.BottomEnd) {
        val chosen = boxes.value.takeIf { isPicked } ?: 0f
        BigFace(
            item,
            Modifier.fillMaxSize().rises(item.file.path, item.kind, isPicked).graphicsLayer {
                scaleX = 1 - chosen * SMALLER
                scaleY = scaleX
            },
        )
        ComingBox(boxes) {
            Box(contentAlignment = Alignment.Center) {
                // A dark photo would hide the lines of the box
                Box(Modifier.size(Size.icon).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape))
                RowCheck(ToggleableState(isPicked), choose)
            }
        }
    }
}

private const val MONTHS = 12
private const val SMALLER = 0.16f
