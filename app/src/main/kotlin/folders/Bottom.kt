package com.cleanzip.app.folders

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.together

/** One line that says what happened, and the one button. Null when there is neither. */
internal fun bottomFor(
    state: DeskState,
    actions: FoldersActions,
): (@Composable () -> Unit)? {
    val hasButton = state.opened?.inside != null || state.fresh != null
    if (!hasButton && state.notice == null) return null
    return {
        state.notice?.let { NoticeLine(it) }
        jobFor(state, actions)?.let { WorkButton(it) }
    }
}

@Composable
private fun jobFor(
    state: DeskState,
    actions: FoldersActions,
): ButtonJob? {
    val opened = state.opened
    val fresh = state.fresh
    return when {
        opened?.inside != null -> extractJob(opened, actions)
        fresh != null -> {
            val text = stringResource(R.string.open_folder, together(fresh.folder.name))
            ButtonJob(text, R.drawable.ic_folder, onPress = actions.onFresh)
        }
        else -> null
    }
}

/** Extract, and Stop while it runs. The same in the list and inside of the archive. */
@Composable
internal fun extractJob(
    opened: Opened,
    actions: FoldersActions,
): ButtonJob {
    val work = opened.work
    if (work !=
        null
    ) {
        return ButtonJob(stringResource(R.string.stop), R.drawable.ic_stop, work.part, onPress = actions.onStop)
    }
    val count = opened.chosen.size
    val text =
        if (count ==
            0
        ) {
            stringResource(R.string.extract_all)
        } else {
            pluralStringResource(R.plurals.extract_files, count, count)
        }
    val held = stringResource(R.string.other_place) to actions.onOtherPlace
    return ButtonJob(text, R.drawable.ic_archive, held = held, onPress = actions.onExtract)
}

@Composable
private fun NoticeLine(notice: Notice) {
    val isCalm = notice is Notice.Stopped || notice is Notice.Busy
    Text(
        textOf(notice),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        if (isCalm) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun textOf(notice: Notice): String =
    when (notice) {
        is Notice.Failed -> textOf(notice.problem)
        is Notice.Stopped ->
            if (notice.files == 0) {
                stringResource(R.string.stopped)
            } else {
                pluralStringResource(R.plurals.stopped_with, notice.files, notice.files)
            }
        is Notice.Partly ->
            listOfNotNull(
                notice.broken.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.broken_files, it, it) },
                notice.refused.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.refused_files, it, it) },
            ).joinToString(" ")
        Notice.Busy -> stringResource(R.string.busy)
        Notice.NoApp -> stringResource(R.string.no_app)
        Notice.WrongPlace -> stringResource(R.string.wrong_place)
    }

@Composable
private fun textOf(problem: Problem): String =
    when (problem) {
        is Problem.NeedsPassword, is Problem.WrongPassword -> stringResource(R.string.wrong_password)
        is Problem.Unreadable -> stringResource(R.string.unreadable)
        is Problem.MissingPart -> stringResource(R.string.missing_part, together(problem.name))
        is Problem.NoSpace -> stringResource(R.string.no_space, sizeText(problem.missing))
        is Problem.CannotWrite -> stringResource(R.string.cannot_write)
        is Problem.TooBig -> stringResource(R.string.too_big)
        is Problem.CannotRead -> stringResource(R.string.cannot_read, together(problem.name))
        is Problem.NotMade -> stringResource(R.string.not_made)
    }
