package com.cleanfolder.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.Group
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.RadioRow
import com.cleanfolder.app.ui.TickRow
import com.cleanfolder.app.ui.theme.Space

class ExtractingActions(
    val onChange: (Extracting) -> Unit = {},
    /** Android's page for a folder. */
    val onFolder: () -> Unit = {},
    val onHistory: (Boolean) -> Unit = {},
    /** Null: there is nothing to clear. */
    val onClear: (() -> Unit)? = null,
    val onBack: () -> Unit = {},
)

/** Where files go when archives are extracted, and what is kept about it. */
@Composable
fun ExtractingScreen(
    extracting: Extracting,
    /** The way to the chosen folder, or empty. */
    folder: String,
    hasHistory: Boolean,
    actions: ExtractingActions,
    /** Files cannot go into the folder that was chosen. */
    isWrong: Boolean = false,
) = Page(stringResource(R.string.extracting_page), onBack = actions.onBack) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState())) {
        Group(stringResource(R.string.extract_to)) {
            Column(Modifier.selectableGroup()) {
                ExtractTo.entries.forEach { to ->
                    val isSame = to == ExtractTo.SAME
                    val about = if (isSame) folder.ifEmpty { null } else null
                    // The folder can be chosen anew by a touch on the line that is chosen already
                    val choose = if (isSame) actions.onFolder else ({ actions.onChange(extracting.copy(to = to)) })
                    RadioRow(stringResource(to.label), extracting.to == to, about, onChoose = choose)
                }
            }
            if (isWrong) {
                val color = MaterialTheme.colorScheme.error
                Text(stringResource(R.string.wrong_place), Modifier.padding(Space.l, Space.s), color)
            }
        }
        Group(stringResource(R.string.when_extracting)) {
            val own = stringResource(R.string.own_folder_about)
            TickRow(stringResource(R.string.own_folder), extracting.hasOwnFolder, own) {
                actions.onChange(extracting.copy(hasOwnFolder = it))
            }
            TickRow(stringResource(R.string.show_when_done), extracting.showsFiles) {
                actions.onChange(extracting.copy(showsFiles = it))
            }
            TickRow(stringResource(R.string.ask_options), extracting.asks, stringResource(R.string.ask_options_about)) {
                actions.onChange(extracting.copy(asks = it))
            }
        }
        Group(stringResource(R.string.history)) {
            TickRow(stringResource(R.string.keep_history), hasHistory, onTurn = actions.onHistory)
            actions.onClear?.let { clear ->
                PressRow(R.drawable.ic_delete, stringResource(R.string.clear_history), control = {}, onClick = clear)
            }
        }
    }
}
