package com.cleanzip.app.desk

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
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.together

@Composable
internal fun NoticeLine(notice: Notice) {
    val isCalm =
        notice is Notice.Stopped ||
            notice is Notice.Unfinished ||
            notice is Notice.Changed ||
            (notice is Notice.Tested && notice.broken == 0)
    Text(
        textOf(notice),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        if (isCalm) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal fun textOf(notice: Notice): String =
    when (notice) {
        is Notice.Failed -> {
            val text = textOf(notice.problem)
            if (notice.name == null) text else stringResource(R.string.named, together(notice.name), text)
        }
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
        is Notice.Tested -> stringResource(R.string.named, together(notice.name), testedText(notice))
        is Notice.Mended -> pluralStringResource(R.plurals.lost_files, notice.lost, notice.lost)
        is Notice.Changed ->
            if (notice.added > 0) {
                pluralStringResource(R.plurals.added_items, notice.added, notice.added)
            } else {
                pluralStringResource(R.plurals.deleted_files, notice.deleted, notice.deleted)
            }
        is Notice.Unfinished -> stringResource(R.string.unfinished, together(notice.name))
        Notice.NoApp -> stringResource(R.string.no_app)
        Notice.WrongPlace -> stringResource(R.string.wrong_place)
    }

@Composable
private fun testedText(tested: Notice.Tested): String {
    if (tested.broken == 0) return pluralStringResource(R.plurals.fine_files, tested.files, tested.files)
    return pluralStringResource(R.plurals.are_broken, tested.broken, tested.broken)
}

@Composable
internal fun textOf(problem: Problem): String =
    when (problem) {
        is Problem.NeedsPassword, is Problem.WrongPassword -> stringResource(R.string.wrong_password)
        is Problem.Unreadable -> stringResource(R.string.unreadable)
        is Problem.MissingPart -> stringResource(R.string.missing_part, together(problem.name))
        is Problem.NoSpace -> stringResource(R.string.no_space, sizeText(problem.missing))
        is Problem.CannotWrite -> stringResource(R.string.cannot_write)
        is Problem.TooBig -> stringResource(R.string.too_big)
        is Problem.CannotRead -> stringResource(R.string.cannot_read, together(problem.name))
        is Problem.HasBroken -> pluralStringResource(R.plurals.has_broken, problem.count, problem.count)
        is Problem.ZipPassword -> stringResource(R.string.zip_password)
        is Problem.Changed -> stringResource(R.string.changed_meanwhile)
        is Problem.NotMade -> stringResource(R.string.not_made)
    }
