package com.cleanzip.app.fill

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import com.cleanzip.app.R
import com.cleanzip.app.desk.FillLine
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowInk
import com.cleanzip.app.ui.SoftButton
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** The first line says how much can go. It opens with one line for each thing. */
internal fun LazyListScope.freeing(
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    item(FREE) { FreeHead(filled) { actions.onTurn(FillLine.Free) } }
    if (!filled.isFreeing) return
    if (filled.isPhone && actions.onCache != null) {
        item("cache") { Cache(filled.cache, actions.onCache, coming()) }
    }
    if (filled.fill.bin > 0) item("empty bin") { EmptyBin(filled.fill.bin, actions, coming()) }
    val spare = filled.fill.spare
    Can.entries.forEach { can ->
        val size = if (can.line == FillLine.Doubles) filled.waste else spare[can.spare]?.sumOf { it.amount ?: 0 } ?: 0
        if (can.line != FillLine.Doubles && filled.itemsOf(can.line).isEmpty()) return@forEach
        val isOpen = filled.open == can.line
        item(can.name) { CanRow(can, size, isOpen, { actions.onTurn(can.line) }, coming()) }
        when {
            !isOpen -> Unit
            can.line == FillLine.Doubles -> doubles(filled, actions, boxes)
            else -> {
                if (can.spare?.isSafe == true) item(ALL) { TickAll(actions.onTickAll, coming()) }
                files(filled, actions, boxes)
            }
        }
    }
}

private fun LazyItemScope.coming() = Modifier.animateItem(placementSpec = Motion.open())

/** Null: it is not known yet. */
private val Filled.waste get() = twins?.sumOf { it.waste }

@Composable
private fun FreeHead(
    filled: Filled,
    onPress: () -> Unit,
) {
    val isOpen = filled.isFreeing
    val turn = animateFloatAsState(if (isOpen) HALF_TURN else 0f, Motion.soft(), label = "turn")
    val size = filled.free
    val number = sizeText(size)
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val colors = MaterialTheme.colorScheme
    val ink = colors.onSecondaryContainer
    ThingRow(
        { PlainIcon(R.drawable.ic_broom, colors.secondary) },
        if (size > 0 && !isBig) stringResource(R.string.can_free, number) else stringResource(R.string.free_room),
        if (size > 0 && isBig) number else stringResource(R.string.free_about),
        Modifier.background(colors.secondaryContainer).lineBelow().clickable(onClick = onPress).semantics {
            val act = { onPress().let { true } }
            if (isOpen) collapse(action = act) else expand(action = act)
        },
        RowInk(ink, ink),
    ) {
        val spin = Modifier.padding(horizontal = Space.m).size(Size.iconSmall).graphicsLayer { rotationZ = turn.value }
        Icon(painterResource(R.drawable.ic_down), null, spin, ink)
    }
}

@Composable
private fun TickAll(
    onPress: () -> Unit,
    modifier: Modifier,
) = PressRow(
    R.drawable.ic_select_all,
    stringResource(R.string.tick_all),
    modifier.lineBelow(),
    control = {},
    onClick = onPress,
)

@Composable
private fun Cache(
    size: Long?,
    onClear: () -> Unit,
    modifier: Modifier,
) = FreeRow(
    R.drawable.ic_cache,
    KindColors.cache,
    stringResource(R.string.cache),
    stringResource(R.string.cache_about),
    size,
    stringResource(R.string.clear),
    onClear,
    modifier,
)

@Composable
private fun EmptyBin(
    size: Long,
    actions: FillActions,
    modifier: Modifier,
) = FreeRow(
    R.drawable.ic_delete,
    KindColors.apps,
    stringResource(R.string.bin),
    stringResource(R.string.bin_waits),
    size,
    stringResource(R.string.empty_it),
    actions.onEmptyBin,
    modifier.clickable(onClick = actions.onBin),
)

@Composable
private fun CanRow(
    can: Can,
    size: Long?,
    isOpen: Boolean,
    onPress: () -> Unit,
    modifier: Modifier,
) = FreeRow(
    can.icon,
    can.color,
    stringResource(can.title),
    stringResource(can.about),
    size,
    stringResource(if (isOpen) R.string.close_it else R.string.look),
    onPress,
    modifier.clickable(onClick = onPress),
)

@Composable
private fun FreeRow(
    @DrawableRes icon: Int,
    color: Color,
    title: String,
    about: String,
    /** Null: it is not known. */
    size: Long?,
    button: String,
    onPress: () -> Unit,
    modifier: Modifier,
) {
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val number = size?.let { sizeText(it) }
    ThingRow(
        { PlainIcon(icon, color) },
        title,
        if (isBig) number ?: about else about,
        modifier.background(MaterialTheme.colorScheme.surfaceContainer).lineBelow(),
    ) {
        if (!isBig && number != null) Text(number, style = MaterialTheme.typography.bodyMedium)
        SoftButton(button, onPress, Modifier.padding(end = Space.m))
    }
}

private const val FREE = "free"
private const val ALL = "tick all"
