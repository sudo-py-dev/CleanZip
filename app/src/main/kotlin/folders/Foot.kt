package com.cleanfolder.app.folders

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.jobs.JobButton
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.ComesUp
import com.cleanfolder.app.ui.Tool
import com.cleanfolder.app.ui.ToolRow
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.short

/** Below the list: what happened, and then one thing. The tools, the work that runs, or what comes next. */
@Composable
internal fun ColumnScope.Foot(
    state: DeskState,
    actions: FoldersActions,
) {
    state.notice?.let { Buttons { NoticeLine(it) } }
    val tools = toolsFor(state, actions)
    ComesUp(tools) { ToolRow(it) }
    TrayPart(state, actions.tray) { JobNow(it, state, actions) }
    val job = state.nextJob?.takeIf { it.id != state.tray?.job }
    when {
        tools != null -> Unit
        job != null -> Buttons { JobNow(job, state, actions) }
        state.tray == null -> nextFor(state, actions)?.let { Buttons { WorkButton(it) } }
    }
}

@Composable
private fun JobNow(
    job: Job,
    state: DeskState,
    actions: FoldersActions,
) = JobButton(job, state.jobs.count { it.isOpen } - 1, actions.more.onJobs) { actions.onStopJob(job) }

/** Null: nothing is chosen, or it is chosen for something else. */
@Composable
private fun toolsFor(
    state: DeskState,
    actions: FoldersActions,
): List<Tool>? {
    if (state.ticked == 0 || state.isGathering) return null
    val extract = Tool(R.drawable.ic_extract, stringResource(R.string.extract), actions.onExtract)
    val delete = Tool(R.drawable.ic_delete, stringResource(R.string.delete), actions.onDelete)
    if (state.opened != null) return listOfNotNull(extract, delete.takeUnless { state.isGuest })
    return listOfNotNull(
        extract.takeIf { state.pickedArchives.size == state.ticked },
        Tool(R.drawable.ic_compress, stringResource(R.string.compress), actions.onAdd),
        Tool(R.drawable.ic_copy, stringResource(R.string.copy)) { actions.onTake(false) },
        Tool(R.drawable.ic_move, stringResource(R.string.move)) { actions.onTake(true) },
        delete,
    )
}

/** Only when one thing is clearly next: the files for an archive, what was just made, or what is in an archive. */
@Composable
private fun nextFor(
    state: DeskState,
    actions: FoldersActions,
): ButtonJob? {
    val adding = state.adding
    val fresh = state.fresh
    val count = state.picked.orEmpty().size
    return when {
        state.isGathering && count == 0 ->
            ButtonJob(stringResource(R.string.choose_files), R.drawable.ic_add, isOn = false) {}
        state.isHiding -> {
            val text = pluralStringResource(R.plurals.hide_items, count, count)
            ButtonJob(text, R.drawable.ic_lock, onPress = actions.onPut)
        }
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
        state.opened?.inside != null ->
            ButtonJob(stringResource(R.string.extract), R.drawable.ic_extract, onPress = actions.onExtract)
        else -> null
    }
}
