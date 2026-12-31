package com.cleanzip.app

import androidx.compose.material3.DrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.Space
import com.cleanzip.app.files.spaceOf
import com.cleanzip.app.folders.Side
import com.cleanzip.app.folders.SideActions
import com.cleanzip.app.folders.Storage
import com.cleanzip.app.folders.Way
import com.cleanzip.app.folders.WithSide
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.ui.sizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Connects the menu on the side with the phone and with what is kept. */
@Composable
internal fun SidePart(
    drawer: DrawerState,
    desk: Desk,
    state: DeskState,
    onHelp: () -> Unit,
    onBin: () -> Unit,
    onFill: () -> Unit,
    content: @Composable () -> Unit,
) {
    val app = LocalContext.current.applicationContext as CleanFolderApp
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val here = state.folder
    val change = { how: (List<String>) -> List<String> ->
        app.settings.change { it.copy(favorites = how(it.favorites)) }
    }
    val isNew = here != null && here.path !in settings.favorites && !app.folders.isGuest(here)
    val storages = storagesOf(app, drawer.isOpen)
    val room = storages.firstOrNull()?.space
    val side =
        Side(
            storages,
            binText(desk, drawer.isOpen),
            room?.let { stringResource(R.string.is_free, sizeText(it.all - it.used)) },
            settings.favorites.map { File(it) to wayTo(File(it)) },
            if (isNew) wayTo(here) else null,
            if (settings.listing.hasHistory) historyOf(app, drawer.isOpen) else null,
        )
    val actions =
        SideActions(
            onGo = { if (it.isFile) desk.show(it) else desk.go(it) },
            onRefresh = desk::refresh,
            onUp = { if (app.folders.canGoUp(here)) desk.up() },
            onTop = { desk.top() },
            onHelp = onHelp,
            onBin = onBin,
            onFill = onFill,
            onAdd = { if (here != null) change { it + here.path } },
            onRemove = { gone -> change { it - gone.path } },
        )
    WithSide(drawer, side, actions, content)
}

/** Null when nothing is in it. */
@Composable
private fun binText(
    desk: Desk,
    isOpen: Boolean,
): String? {
    val bin by desk.binning.state.collectAsStateWithLifecycle()
    LaunchedEffect(isOpen) { if (isOpen) desk.binning.read() }
    val items = bin.items.orEmpty().ifEmpty { return null }
    return pluralStringResource(R.plurals.items, items.size, items.size) + " \u00B7 " +
        sizeText(items.sumOf { it.size })
}

/** It is counted anew each time the menu opens. */
@Composable
private fun storagesOf(
    app: CleanFolderApp,
    isOpen: Boolean,
): List<Storage> {
    val phone = stringResource(R.string.phone)
    val card = stringResource(R.string.memory_card)
    val all by produceState(emptyList<Pair<Item, Space?>>(), isOpen) {
        value =
            withContext(Dispatchers.IO) {
                app.folders
                    .list(null)
                    .orEmpty()
                    .map { it to spaceOf(it.file) }
            }
    }
    return all.map { (item, space) ->
        val isCard = item.kind == Kind.CARD
        Storage(item.file, if (isCard) card else phone, isCard, space)
    }
}

/** What was deleted meanwhile leads nowhere, so it is not shown. */
@Composable
private fun historyOf(
    app: CleanFolderApp,
    isOpen: Boolean,
): List<Pair<File, Way>> {
    val kept by app.history.places.collectAsStateWithLifecycle()
    val places by produceState(emptyList<File>(), kept, isOpen) {
        value = withContext(Dispatchers.IO) { kept.filter { it.exists() } }
    }
    return places.map { it to wayTo(it) }
}
