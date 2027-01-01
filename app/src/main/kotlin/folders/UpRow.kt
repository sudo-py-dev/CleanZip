package com.cleanzip.app.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.isCarrying
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.files.Space as Room

/** The first line: the way up, how full the phone is, and the box for everything. At the top it only says where it is. */
@Composable
internal fun UpRow(
    way: Way,
    state: DeskState,
    actions: FoldersActions,
) {
    val up = actions.onUp
    val hasItems = !state.items.isNullOrEmpty() && !state.isGuest && state.folder != null
    val all = @Composable {
        IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), onClick = actions.onPickAll)
    }
    val room = state.space
    // The bar says the name, unless it asks for something
    val place = if (state.isCarrying || state.isChoosing || state.ticked > 0) short(way.name) else way.storage
    ThingRow(
        { if (up == null) KindIcon(Kind.PHONE) else UpIcon() },
        if (up == null) way.name else stringResource(R.string.up),
        listOfNotNull(place.takeIf { up != null }, room?.let { usedText(it) }).joinToString(" \u00B7 "),
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .lineBelow()
            .then(if (up == null) Modifier else Modifier.clickable(onClick = up)),
        under = {
            if (room != null) SmoothBar(room.used / room.all.toFloat(), Modifier.padding(top = Space.xs))
        },
        end = if (hasItems) ({ all() }) else null,
    )
}

@Composable
internal fun usedText(room: Room) = stringResource(R.string.used_of, sizeText(room.used), sizeText(room.all))

@Composable
private fun UpIcon() =
    Box {
        KindIcon(Kind.FOLDER)
        val colors = MaterialTheme.colorScheme
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(Space.xs, -Space.xs)
                .size(Size.mark)
                .background(colors.tertiary, CircleShape),
            Alignment.Center,
        ) { Icon(painterResource(R.drawable.ic_up), null, Modifier.padding(Space.hair), colors.onTertiary) }
    }
