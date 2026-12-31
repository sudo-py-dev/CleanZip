package com.cleanzip.app.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.isCarrying
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.live.rises
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.settings.Listing
import com.cleanzip.app.ui.ComingBox
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.dateText
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText

/** What a person wants to see of each file. */
val LocalListing = staticCompositionLocalOf { Listing() }

/** A long press chooses it. From then on all have a box, and a touch on a file is enough. */
@Composable
internal fun ItemRow(
    item: Item,
    state: DeskState,
    actions: FoldersActions,
    boxes: State<Float>,
    modifier: Modifier,
) = FreshOr(state.fresh?.made?.contains(item.file) == true, modifier) { ink ->
    val name =
        when (item.kind) {
            Kind.PHONE -> stringResource(R.string.phone)
            Kind.CARD -> stringResource(R.string.memory_card)
            else -> item.file.name
        }
    val face = if (item.hasFace) faceOf(name, item.file) else null
    val choose = stringResource(R.string.choose_name, name)
    val picked = state.picked
    val isPicked = ToggleableState(picked != null && item.file in picked)
    val pick = { actions.onPick(item) }.takeIf { canPick(item, state) }
    val isTurned = picked != null && !item.isFolder
    val touch =
        if (isTurned) {
            Modifier.triStateToggleable(isPicked, role = Role.Checkbox) { actions.onPick(item) }
        } else {
            Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = pick) { actions.onItem(item) }
        }
    // An archive on its way open. Most are read before the eye sees it
    val isOpening = state.opened?.item == item.file
    val tint =
        if (isPicked == ToggleableState.On || isOpening) {
            Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
        } else {
            Modifier
        }
    val box = @Composable { RowCheck(isPicked, choose, pick.takeUnless { isTurned }) }
    ThingRow(
        {
            Box(
                Modifier.rises(item.file.path, item.kind, isPicked == ToggleableState.On, face),
            ) { FaceIcon(item.kind, face) }
        },
        name,
        factOf(item),
        tint.lineBelow().then(touch),
        ink,
        end = if (pick == null) null else ({ ComingBox(boxes, box) }),
    )
}

/** Another app opens it, so it is shown with a picture or with that app. */
internal val Item.hasFace get() = !isFolder && kind != Kind.ARCHIVE

/** Neither a whole storage, nor what another app only lent. */
internal fun canPick(
    item: Item,
    state: DeskState,
) = !state.isCarrying && item.kind != Kind.PHONE && item.kind != Kind.CARD && !state.isGuest

/** The size and the day. A folder without a day says how much is in it. */
@Composable
internal fun factOf(item: Item): String? {
    val listing = LocalListing.current
    val amount = item.amount
    val date = if (listing.hasDates) dateText(item.time).ifEmpty { null } else null
    val size =
        when {
            amount == null || !listing.hasSizes -> null
            !item.isFolder -> sizeText(amount)
            date == null -> pluralStringResource(R.plurals.items, amount.toInt(), amount.toInt())
            else -> null
        }
    return listOfNotNull(size, date).joinToString(" \u00B7 ").ifEmpty { null }
}
