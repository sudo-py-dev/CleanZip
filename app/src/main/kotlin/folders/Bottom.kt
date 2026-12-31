package com.cleanzip.app.folders

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.jobs.JobStrip
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.together

/** What happened, what runs beside it, and the one button. */
@Composable
internal fun Bottom(
    state: DeskState,
    actions: FoldersActions,
) {
    state.notice?.let { NoticeLine(it) }
    state.otherJob?.let { job ->
        val waiting = state.jobs.count { it.isOpen } - 1
        JobStrip(job, waiting, actions.onJobs) { actions.onStopJob(job) }
    }
    val isReading = state.opened != null && state.opened.inside == null
    if (!isReading) WorkButton(jobFor(state, actions))
}

@Composable
private fun jobFor(
    state: DeskState,
    actions: FoldersActions,
): ButtonJob {
    val opened = state.opened
    val fresh = state.fresh
    val picked = state.picked
    return when {
        opened?.inside != null -> extractJob(opened, actions)
        fresh != null -> freshJob(fresh.first.name, isFolder = fresh.isFolder, actions)
        picked == null ->
            ButtonJob(
                stringResource(R.string.compress),
                R.drawable.ic_compress,
                onPress = actions.onPicking,
            )
        picked.isEmpty() -> ButtonJob(stringResource(R.string.choose_files), R.drawable.ic_compress, isOn = false) {}
        else -> {
            val count = picked.size
            val adding = state.adding
            if (adding == null) {
                val text = pluralStringResource(R.plurals.compress_items, count, count)
                ButtonJob(text, R.drawable.ic_compress, onPress = actions.onCompress)
            } else {
                val text = pluralStringResource(R.plurals.add_items, count, count, together(adding.archive.name))
                ButtonJob(text, R.drawable.ic_add, onPress = actions.onAdd)
            }
        }
    }
}

@Composable
private fun freshJob(
    name: String,
    isFolder: Boolean,
    actions: FoldersActions,
): ButtonJob {
    val text = stringResource(if (isFolder) R.string.open_folder else R.string.share_archive, together(name))
    return ButtonJob(text, if (isFolder) R.drawable.ic_folder else R.drawable.ic_share, onPress = actions.onFresh)
}

/** Extract, and Stop while it runs. The same in the list and inside of the archive. */
@Composable
internal fun extractJob(
    opened: Opened,
    actions: FoldersActions,
): ButtonJob {
    val work = opened.work
    if (work != null) {
        return ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, work.part, onPress = actions.onStop)
    }
    val count = opened.chosen.size
    val text =
        if (count == 0) {
            stringResource(R.string.extract_all)
        } else {
            pluralStringResource(R.plurals.extract_files, count, count)
        }
    val held = stringResource(R.string.other_place) to actions.onOtherPlace
    return ButtonJob(text, R.drawable.ic_archive, held = held, onPress = actions.onExtract)
}
