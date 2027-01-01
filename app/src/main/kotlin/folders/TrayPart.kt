package com.cleanfolder.app.folders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.Tray
import com.cleanfolder.app.desk.canPut
import com.cleanfolder.app.desk.trayJob
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.OnCircle
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.popsIn
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space

/** What a person can do with the files that come along. */
class TrayActions(
    val onPut: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onLeave: () -> Unit = {},
)

/** Comes up from below with the files in it, and stays while the person looks for their new place. */
@Composable
internal fun ColumnScope.TrayPart(
    state: DeskState,
    actions: TrayActions,
    /** The button of its work, while it runs. */
    working: @Composable (Job) -> Unit,
) {
    val tray = state.tray
    var last by remember { mutableStateOf(state) } // why: what was in it is still seen while it goes down
    if (tray != null) last = state
    AnimatedVisibility(
        tray != null,
        enter = expandVertically(Motion.soft(), Alignment.Top),
        exit = shrinkVertically(Motion.calm(), Alignment.Top),
    ) { last.tray?.let { InTray(it, last, actions, working) } }
}

@Composable
private fun InTray(
    tray: Tray,
    state: DeskState,
    actions: TrayActions,
    working: @Composable (Job) -> Unit,
) = Column {
    val job = state.trayJob
    if (job?.isOpen == true) return@Column Buttons { working(job) }
    val isDone = job != null
    Row(
        Modifier.fillMaxWidth().padding(Space.l, Space.s, Space.xs, Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isDone) {
            OnCircle(R.drawable.ic_check, Modifier.popsIn(), MaterialTheme.colorScheme.tertiary)
        } else {
            Pile(tray.files)
        }
        Column(Modifier.weight(1f).padding(horizontal = Space.m).semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(titleOf(tray, job), style = MaterialTheme.typography.titleMedium)
            tray.weight?.let {
                Text(
                    sizeText(it),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        val text = if (isDone) R.string.hide else R.string.cancel
        IconAction(R.drawable.ic_close, stringResource(text), onClick = actions.onLeave)
    }
    nextFor(tray, state, job, actions)?.let { Buttons { WorkButton(it) } }
}

@Composable
private fun titleOf(
    tray: Tray,
    job: Job?,
): String {
    val count = tray.files.size
    return when {
        job == null -> pluralStringResource(R.plurals.items, count, count)
        else -> {
            val folder =
                job.file.parentFile
                    ?.name
                    .orEmpty()
            pluralStringResource(R.plurals.are_in, count, count, short(folder))
        }
    }
}

@Composable
private fun nextFor(
    tray: Tray,
    state: DeskState,
    job: Job?,
    actions: TrayActions,
): ButtonJob? {
    val icon = if (tray.isMove) R.drawable.ic_move else R.drawable.ic_copy
    return when {
        job != null ->
            ButtonJob(
                stringResource(R.string.undo),
                R.drawable.ic_undo,
                onPress = actions.onUndo,
            ).takeIf { tray.isMove }
        state.canPut -> {
            val text = if (tray.isMove) R.string.move_here else R.string.copy_here
            ButtonJob(stringResource(text), icon, onPress = actions.onPut)
        }
        // Gray, and it says why
        else -> ButtonJob(stringResource(R.string.open_their_folder), icon, isOn = false) {}
    }
}
