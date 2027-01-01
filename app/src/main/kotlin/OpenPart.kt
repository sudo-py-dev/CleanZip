package com.cleanfolder.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.desk.Coming
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.canBeShown
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.office.OfficeFiles
import com.cleanfolder.app.opening.OpenActions
import com.cleanfolder.app.opening.OpenSheet
import com.cleanfolder.app.ui.Ask
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.SmoothBar
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.delay

/** The question with which app, and a file that comes out of an archive to be opened. */
@Composable
internal fun OpenPart(
    desk: Desk,
    state: DeskState,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val openings = app.openings
    val asked by openings.asked.collectAsStateWithLifecycle()
    LaunchedEffect(state.view) {
        val view = state.view ?: return@LaunchedEffect
        desk.viewing.seen()
        val isOurs = !view.asks && app.isOurs(view.file)
        when {
            isOurs && Kind.of(view.file.name).canBeShown -> desk.showing.openAlone(view.file)
            isOurs && Kind.of(view.file.name) == Kind.PDF -> openings.read(context, view.file)
            isOurs && OfficeFiles.knows(view.file.name) -> openings.study(context, view.file)
            isOurs -> openings.write(context, view.file, view.way)
            else -> openings.open(context, view.file, view.asks, way = view.way)
        }
    }
    asked?.let { now ->
        val actions =
            OpenActions(
                { app, isAlways -> openings.choose(context, now, app, isAlways) },
                { type -> now.file?.let { openings.open(context, it, type = type) } },
                { openings.other(now) },
                openings::leave,
            )
        OpenSheet(now, actions)
    }
    state.taking?.let { TakingDialog(it, desk.viewing::stop) }
}

/** Most files are out at once. Only a longer way is worth a window. */
@Composable
internal fun TakingDialog(
    taking: Coming,
    onStop: () -> Unit,
) {
    val isLong by produceState(false, taking.name) {
        delay(Motion.PATIENCE_MILLIS)
        value = true
    }
    if (isLong) Taking(taking, onStop)
}

@Composable
internal fun Taking(
    taking: Coming,
    onStop: () -> Unit,
) = Ask(
    R.drawable.ic_extract,
    short(taking.name),
    {},
    { QuietButton(stringResource(R.string.stop), onStop) },
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
        Text(stringResource(R.string.taking_out))
        SmoothBar(taking.part ?: 0f)
    }
}
