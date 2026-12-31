package com.cleanzip.app.folders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.jobs.JobStrip
import com.cleanzip.app.live.Live
import com.cleanzip.app.live.Stage
import com.cleanzip.app.live.stage
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Buttons
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** Below the list: what happened, what runs, what comes next, and where the person is. */
@Composable
internal fun ColumnScope.Foot(
    path: String,
    state: DeskState,
    actions: FoldersActions,
    live: Live,
) {
    state.notice?.let { Said(it) }
    // Only what the bar does not show
    state.nextJob?.takeIf { live.stage(state) != Stage.WORKING && it.id != state.tray?.job }?.let { job ->
        val waiting = state.jobs.count { it.isOpen } - 1
        JobStrip(job, waiting, actions.more.onJobs) { actions.onStopJob(job) }
    }
    TrayPart(state, actions.tray, actions.onStopJob)
    if (state.tray == null) nextFor(state, actions)?.let { Buttons { WorkButton(it) } }
    Box(Modifier.fillMaxWidth().heightIn(min = Size.choice).padding(horizontal = Space.l), Alignment.CenterStart) {
        PlaceOf(path)
    }
}

@Composable
private fun Said(notice: Notice) =
    Box(Modifier.fillMaxWidth().lineBelow().padding(Space.l, Space.m), Alignment.Center) { NoticeLine(notice) }

/** Only when one thing is clearly next: the files for an archive, or what was just made. */
@Composable
private fun nextFor(
    state: DeskState,
    actions: FoldersActions,
): ButtonJob? {
    val adding = state.adding
    val fresh = state.fresh
    val count = state.picked.orEmpty().size
    return when {
        adding != null && count == 0 ->
            ButtonJob(stringResource(R.string.choose_files), R.drawable.ic_add, isOn = false) {}
        adding != null -> {
            val text = pluralStringResource(R.plurals.add_items, count, count, short(adding.archive.name))
            ButtonJob(text, R.drawable.ic_add, onPress = actions.onPut)
        }
        fresh?.isFolder == true ->
            ButtonJob(
                stringResource(R.string.open_folder),
                R.drawable.ic_folder,
                onPress = actions.onFresh,
            )
        // A thing that only has another name stands beside itself
        fresh != null && fresh.first != fresh.beside ->
            ButtonJob(
                stringResource(R.string.share_archive),
                R.drawable.ic_share,
                onPress = actions.onFresh,
            )
        else -> null
    }
}
