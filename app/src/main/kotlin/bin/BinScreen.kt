package com.cleanzip.app.bin

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.cleanzip.app.R
import com.cleanzip.app.desk.InBin
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.engine.Bin
import com.cleanzip.app.engine.Binned
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.Beside
import com.cleanzip.app.ui.Buttons
import com.cleanzip.app.ui.ComesUp
import com.cleanzip.app.ui.ComingBox
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.MainButton
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.softError

class BinActions(
    val onTurn: (Binned) -> Unit = {},
    /** A touch while nothing is chosen. Nothing in here can be opened. */
    val onHint: () -> Unit = {},
    val onTurnAll: () -> Unit = {},
    val onPutBack: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** What was deleted on the phone in the last days. */
@Composable
fun BinScreen(
    bin: InBin,
    notice: Notice?,
    actions: BinActions,
) = Page(
    stringResource(R.string.bin),
    onBack = actions.onBack,
    end = {
        if (!bin.items.isNullOrEmpty()) {
            IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), onClick = actions.onTurnAll)
        }
    },
    foot = {
        if (notice != null) Buttons { NoticeLine(notice) }
        ComesUp(bin.ticked.size.takeIf { it > 0 }) { Buttons { Both(it, actions) } }
    },
    isWide = true,
) { modifier ->
    val items = bin.items ?: return@Page
    if (items.isEmpty()) {
        val empty = pluralStringResource(R.plurals.bin_empty, Bin.DAYS, Bin.DAYS)
        return@Page Message(R.drawable.ic_delete, empty, modifier)
    }
    val isChoosing = bin.chosen.isNotEmpty()
    val boxes = boxesOf(isChoosing)
    LazyColumn(modifier) {
        item { WaitRow(Modifier.animateItem()) }
        items(items, key = { it.file.path }) { binned ->
            val turn = { actions.onTurn(binned) }
            val isChosen = binned.file in bin.chosen
            val choose = stringResource(R.string.choose_name, binned.home.name)
            val touch =
                if (isChoosing) {
                    Modifier.toggleable(isChosen, role = Role.Checkbox) { turn() }
                } else {
                    Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = turn, onClick = actions.onHint)
                }
            BinRow(binned, isChosen, boxes, Modifier.animateItem(placementSpec = Motion.open()), touch)
        }
    }
}

@Composable
private fun Both(
    count: Int,
    actions: BinActions,
) {
    val colors = MaterialTheme.colorScheme
    val red = ButtonDefaults.buttonColors(colors.softError, colors.error)
    Beside(
        { MainButton(R.drawable.ic_history, stringResource(R.string.put_back, count), actions.onPutBack, it) },
        {
            MainButton(
                R.drawable.ic_delete,
                stringResource(R.string.delete_count, count),
                actions.onDelete,
                it,
                colors = red,
            )
        },
    )
}

@Composable
private fun WaitRow(modifier: Modifier) =
    ThingRow(
        {
            Icon(
                painterResource(R.drawable.ic_schedule),
                null,
                Modifier.size(Size.icon),
                MaterialTheme.colorScheme.secondary,
            )
        },
        pluralStringResource(R.plurals.bin_waits, Bin.DAYS, Bin.DAYS),
        null,
        modifier.background(MaterialTheme.colorScheme.surfaceContainer).lineBelow(),
    )

@Composable
private fun BinRow(
    binned: Binned,
    isChosen: Boolean,
    boxes: State<Float>,
    modifier: Modifier,
    touch: Modifier,
) {
    val name = binned.home.name
    val kind = if (binned.isFolder) Kind.FOLDER else Kind.of(name)
    val colors = MaterialTheme.colorScheme
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val days = @Composable {
        Text(
            if (binned.daysLeft == 1) {
                stringResource(R.string.last_day)
            } else {
                pluralStringResource(R.plurals.days_left, binned.daysLeft, binned.daysLeft)
            },
            color = if (binned.daysLeft == 1) colors.error else colors.tertiary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    val from = stringResource(R.string.was_in, short(wayTo(binned.home.parentFile).name))
    ThingRow(
        { FaceIcon(kind, if (kind == Kind.FOLDER || kind == Kind.ARCHIVE) null else faceOf(name, binned.file)) },
        name,
        "${sizeText(binned.size)} \u00B7 $from",
        modifier
            .background(if (isChosen) colors.secondaryContainer else colors.background)
            .lineBelow()
            .then(touch),
        under = { if (isBig) days() },
    ) {
        if (!isBig) days()
        ComingBox(boxes) { RowCheck(ToggleableState(isChosen), name) }
    }
}
