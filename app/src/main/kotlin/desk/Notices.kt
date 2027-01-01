package com.cleanfolder.app.desk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.R
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.ui.popsIn
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

@Composable
internal fun NoticeLine(notice: Notice) {
    val isCalm =
        notice is Notice.Stopped ||
            notice is Notice.Unfinished ||
            notice is Notice.Changed ||
            notice is Notice.Saved ||
            notice is Notice.SavedAs ||
            notice is Notice.Restored ||
            notice is Notice.Freed ||
            notice is Notice.OnlyWords ||
            notice is Notice.LockChanged ||
            notice is Notice.TakeOutFirst ||
            (notice is Notice.Hidden && notice.left == 0) ||
            (notice is Notice.Carried && notice.left == 0) ||
            (notice is Notice.PutBack && notice.left == 0) ||
            (notice is Notice.Deleted && notice.left == 0) ||
            (notice is Notice.Tested && notice.broken == 0)
    val colors = MaterialTheme.colorScheme
    val isDone =
        isCalm &&
            notice !is Notice.Stopped &&
            notice !is Notice.Unfinished &&
            notice !is Notice.Restored &&
            notice !is Notice.OnlyWords &&
            notice !is Notice.TakeOutFirst
    val (icon, tint) =
        when {
            isDone -> R.drawable.ic_check to colors.tertiary
            isCalm -> R.drawable.ic_info to colors.onSurfaceVariant
            else -> R.drawable.ic_error to colors.error
        }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.popsIn(notice).size(Size.iconSmall), tint)
        Text(
            textOf(notice),
            Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
            if (isCalm) colors.onSurfaceVariant else colors.error,
        )
    }
}

@Composable
internal fun textOf(notice: Notice): String =
    when (notice) {
        is Notice.Failed -> {
            val text = textOf(notice.problem)
            if (notice.name == null) text else stringResource(R.string.named, short(notice.name), text)
        }
        is Notice.Stopped ->
            if (notice.files == 0) {
                stringResource(R.string.stopped)
            } else {
                pluralStringResource(R.plurals.stopped_with, notice.files, notice.files)
            }
        is Notice.Partly ->
            listOfNotNull(
                notice.broken.takeIf { it > 0 }?.let {
                    pluralStringResource(if (notice.isKept) R.plurals.kept_broken else R.plurals.broken_files, it, it)
                },
                notice.refused.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.refused_files, it, it) },
            ).joinToString(" ")
        is Notice.Tested -> stringResource(R.string.named, short(notice.name), testedText(notice))
        is Notice.Mended -> pluralStringResource(R.plurals.lost_files, notice.lost, notice.lost)
        is Notice.Changed ->
            if (notice.added > 0) {
                pluralStringResource(R.plurals.added_items, notice.added, notice.added)
            } else {
                pluralStringResource(R.plurals.deleted_files, notice.deleted, notice.deleted)
            }
        is Notice.Deleted ->
            listOfNotNull(
                when {
                    notice.isInBin -> pluralStringResource(R.plurals.now_in_bin, notice.files, notice.files)
                    // Only empty folders
                    notice.files == 0 && notice.left == 0 -> stringResource(R.string.deleted_all)
                    else -> pluralStringResource(R.plurals.deleted_files, notice.files, notice.files)
                },
                notice.left.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.not_deleted, it, it) },
            ).joinToString(" ")
        is Notice.PutBack ->
            listOfNotNull(
                pluralStringResource(R.plurals.put_back_items, notice.files, notice.files),
                notice.left.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.not_put_back, it, it) },
            ).joinToString(" ")
        is Notice.Carried -> carriedText(notice)
        is Notice.Hidden ->
            listOfNotNull(
                pluralStringResource(R.plurals.hidden_items, notice.files, notice.files),
                notice.left.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.left_behind, it, it) },
            ).joinToString(" ")
        Notice.LockChanged -> stringResource(R.string.lock_changed)
        Notice.TakeOutFirst -> stringResource(R.string.take_out_first)
        is Notice.Unfinished -> stringResource(R.string.unfinished, short(notice.name))
        Notice.NoApp -> stringResource(R.string.no_app)
        Notice.TickFirst -> stringResource(R.string.tick_first)
        is Notice.SavedAs -> stringResource(R.string.saved_as_file, short(notice.name))
        is Notice.Saved -> stringResource(R.string.saved_as, short(notice.name))
        Notice.Restored -> stringResource(R.string.restored)
        is Notice.Freed ->
            if (notice.bytes < WORTH_TELLING) {
                stringResource(R.string.cache_cleared)
            } else {
                stringResource(R.string.cache_freed, sizeText(notice.bytes))
            }
        Notice.LockedPdf -> stringResource(R.string.locked_pdf)
        Notice.LockedOffice -> stringResource(R.string.locked_office)
        Notice.OnlyWords -> stringResource(R.string.only_words)
        Notice.TooMuch -> stringResource(R.string.too_much)
        Notice.CannotChange -> stringResource(R.string.cannot_change)
        Notice.WrongPlace -> stringResource(R.string.wrong_place)
    }

@Composable
private fun carriedText(carried: Notice.Carried): String {
    val went =
        when {
            carried.isBack -> R.plurals.moved_back
            carried.isMove -> R.plurals.moved_files
            else -> R.plurals.copied_files
        }
    return listOfNotNull(
        pluralStringResource(went, carried.files, carried.files),
        carried.left.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.left_behind, it, it) },
    ).joinToString(" ")
}

@Composable
private fun testedText(tested: Notice.Tested): String {
    if (tested.broken == 0) return pluralStringResource(R.plurals.fine_files, tested.files, tested.files)
    return pluralStringResource(R.plurals.are_broken, tested.broken, tested.broken)
}

@Composable
internal fun textOf(problem: Problem): String =
    when (problem) {
        is Problem.NeedsPassword -> stringResource(R.string.open_locked)
        is Problem.TooHuge -> stringResource(R.string.open_huge, sizeText(problem.size))
        is Problem.TooMany -> stringResource(R.string.too_many_files)
        is Problem.WrongPassword -> stringResource(R.string.wrong_password)
        is Problem.Unreadable -> stringResource(R.string.unreadable)
        is Problem.MissingPart -> stringResource(R.string.missing_part, short(problem.name))
        is Problem.NoSpace -> stringResource(R.string.no_space, sizeText(problem.missing))
        is Problem.CannotWrite -> stringResource(R.string.cannot_write)
        is Problem.TooBig -> stringResource(R.string.too_big)
        is Problem.CannotRead -> stringResource(R.string.cannot_read, short(problem.name))
        is Problem.HasBroken -> pluralStringResource(R.plurals.has_broken, problem.count, problem.count)
        is Problem.ZipPassword -> stringResource(R.string.zip_password)
        is Problem.Changed -> stringResource(R.string.changed_meanwhile)
        is Problem.SamePlace -> stringResource(R.string.same_place)
        is Problem.IntoItself -> stringResource(R.string.into_itself)
        is Problem.NameTaken -> stringResource(R.string.name_taken)
        is Problem.BadName -> stringResource(R.string.bad_name)
        is Problem.TooLong -> stringResource(R.string.text_too_long)
        is Problem.NoText -> stringResource(R.string.no_text, short(problem.name))
        is Problem.OtherLetters -> stringResource(R.string.other_letters)
        is Problem.NotMade -> stringResource(R.string.not_made)
    }

/** Other apps write all the time, so less than this says nothing. */
private const val WORTH_TELLING = 1_000_000L
