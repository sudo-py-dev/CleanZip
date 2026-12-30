package com.cleanzip.app.folders

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner

/** A line that is no open archive. While a person chooses, a file is chosen by a touch, and a folder by its box. */
@Composable
internal fun ItemRow(
    item: Item,
    state: DeskState,
    actions: FoldersActions,
    modifier: Modifier,
) = FreshOr(state.fresh?.made?.contains(item.file) == true, modifier) { ink ->
    val name =
        when (item.kind) {
            Kind.PHONE -> stringResource(R.string.phone)
            Kind.CARD -> stringResource(R.string.memory_card)
            else -> item.file.name
        }
    val choose = stringResource(R.string.choose_name, name)
    val picked = state.picked
    val isPicked = ToggleableState(picked != null && item.file in picked)
    val pick = { actions.onPick(item) }.takeIf { item.kind != Kind.PHONE && item.kind != Kind.CARD }
    val touch =
        if (picked != null && !item.isFolder) {
            Modifier.triStateToggleable(isPicked, role = Role.Checkbox) { actions.onPick(item) }
        } else {
            Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = pick) { actions.onItem(item) }
        }
    ThingRow(item.kind.icon, name, factOf(item), Modifier.clip(RoundedCornerShape(Corner.card)).then(touch), ink) {
        if (picked != null && pick != null) RowCheck(isPicked, choose, pick.takeIf { item.isFolder })
    }
}

@Composable
internal fun factOf(item: Item): String? {
    val amount = item.amount ?: return null
    if (!item.isFolder) return sizeText(amount)
    return pluralStringResource(R.plurals.items, amount.toInt(), amount.toInt())
}
