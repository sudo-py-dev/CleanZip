package com.cleanzip.app.folders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.cleanzip.app.R
import com.cleanzip.app.ui.PressRow
import com.cleanzip.app.ui.RowsCard
import com.cleanzip.app.ui.Sheet
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

class MoreActions(
    val onInfo: () -> Unit = {},
    val onTest: () -> Unit = {},
    val onAdd: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onConvert: () -> Unit = {},
    val onRepair: () -> Unit = {},
    val onRename: () -> Unit = {},
    val onFavorites: () -> Unit = {},
    val onJobs: () -> Unit = {},
    val onSpeed: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

/** What can be done with the open archive. */
class Usable(
    val name: String,
    /** So many files in it are chosen. */
    val chosen: Int,
    /** Another app only lent it, so it stays as it is. */
    val isLent: Boolean,
    /** Files go in and out of it. Otherwise into a ZIP copy. */
    val canChange: Boolean,
    val canRepair: Boolean,
    val canRename: Boolean,
)

/** What is needed less often than the one button. */
@Composable
fun MoreSheet(
    actions: MoreActions,
    archive: Usable? = null,
    onClose: () -> Unit,
) = Sheet(onClose) {
    val then = { act: () -> Unit ->
        {
            onClose()
            act()
        }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        if (archive != null) {
            Text(
                together(archive.name),
                Modifier.semantics { heading() },
                overflow = TextOverflow.MiddleEllipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleLarge,
            )
            RowsCard { ArchiveRows(archive, actions, then) }
        }
        RowsCard {
            PressRow(R.drawable.ic_star, stringResource(R.string.favorites), onClick = then(actions.onFavorites))
            PressRow(R.drawable.ic_checklist, stringResource(R.string.jobs), onClick = then(actions.onJobs))
            PressRow(R.drawable.ic_speed, stringResource(R.string.speed_test), onClick = then(actions.onSpeed))
            PressRow(R.drawable.ic_settings, stringResource(R.string.settings), onClick = then(actions.onSettings))
        }
    }
}

@Composable
private fun ArchiveRows(
    archive: Usable,
    actions: MoreActions,
    then: (() -> Unit) -> () -> Unit,
) {
    PressRow(R.drawable.ic_info, stringResource(R.string.info), onClick = then(actions.onInfo))
    val test = stringResource(R.string.test)
    PressRow(R.drawable.ic_verified, test, value = stringResource(R.string.test_about), onClick = then(actions.onTest))
    if (!archive.isLent) {
        val copy = if (archive.canChange) null else stringResource(R.string.makes_copy)
        PressRow(R.drawable.ic_add, stringResource(R.string.add_files), value = copy, onClick = then(actions.onAdd))
        val count = archive.chosen
        if (count == 0) {
            // Which ones, is said in the archive itself
            val how = stringResource(R.string.choose_first)
            PressRow(R.drawable.ic_delete, stringResource(R.string.delete_files), value = how, onClick = then {})
        } else {
            val text = pluralStringResource(R.plurals.delete_chosen, count, count)
            PressRow(R.drawable.ic_delete, text, value = copy, onClick = then(actions.onDelete))
        }
    }
    val kinds = stringResource(R.string.convert_about)
    PressRow(R.drawable.ic_convert, stringResource(R.string.convert), value = kinds, onClick = then(actions.onConvert))
    if (archive.canRepair) {
        val about = stringResource(R.string.repair_about)
        PressRow(R.drawable.ic_heal, stringResource(R.string.repair), value = about, onClick = then(actions.onRepair))
    }
    if (archive.canRename) {
        PressRow(R.drawable.ic_edit, stringResource(R.string.rename), onClick = then(actions.onRename))
    }
}
