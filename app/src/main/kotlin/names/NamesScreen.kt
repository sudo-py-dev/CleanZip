package com.cleanfolder.app.names

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.textOf
import com.cleanfolder.app.engine.NewName
import com.cleanfolder.app.engine.Numbering
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.Chips
import com.cleanfolder.app.ui.ComesUp
import com.cleanfolder.app.ui.LineField
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.RowInk
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.rowInk
import com.cleanfolder.app.ui.theme.Space

/** What was typed and chosen until now, and the names that come out of it. */
class Naming(
    val bare: String,
    val numbering: Numbering,
    val names: List<NewName>,
)

class NamingActions(
    val onType: (String) -> Unit = {},
    val onNumbering: (Numbering) -> Unit = {},
    val onRename: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** One name for many files. All new names are shown before anything happens. */
@Composable
fun NamesScreen(
    naming: Naming,
    actions: NamingActions,
) {
    val names = naming.names
    val problem = names.firstNotNullOfOrNull { it.problem }
    val count = names.size
    val title = pluralStringResource(R.plurals.rename_items, count, count)
    val isGood = naming.bare.isNotBlank() && problem == null && names.any { it.from != it.to }
    Page(
        title,
        onBack = actions.onBack,
        foot = {
            ComesUp(title.takeIf { isGood }) {
                Buttons { WorkButton(ButtonJob(it, R.drawable.ic_edit, onPress = actions.onRename)) }
            }
        },
        isWide = true,
    ) { modifier ->
        LazyColumn(modifier) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(Space.l),
                    Arrangement.spacedBy(Space.m),
                ) {
                    LineField(
                        naming.bare,
                        actions.onType,
                        stringResource(R.string.new_name),
                        hint = problem?.let { textOf(it) },
                        isWrong = problem != null,
                    )
                    val kinds =
                        listOf(
                            Numbering.PLAIN to "1, 2, 3",
                            Numbering.PADDED to "01, 02, 03",
                            Numbering.DATE to stringResource(R.string.date),
                        )
                    Chips(kinds, naming.numbering, actions.onNumbering)
                    Text(
                        stringResource(R.string.oldest_first),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(names, key = { it.from.path }) { NameRow(it, Modifier.animateItem()) }
        }
    }
}

/** The new name, and the old one below it. */
@Composable
private fun NameRow(
    name: NewName,
    modifier: Modifier,
) {
    val file = name.from
    val kind = if (file.isDirectory) Kind.FOLDER else Kind.of(file)
    val face = if (kind == Kind.FOLDER || kind == Kind.ARCHIVE) null else faceOf(file.name, file)
    val problem = name.problem
    val error = MaterialTheme.colorScheme.error
    val old = file.name.takeIf { name.to != file }
    ThingRow(
        { FaceIcon(kind, face) },
        name.to.name,
        if (problem == null) old else textOf(problem),
        modifier,
        if (problem == null) rowInk() else RowInk(error, error),
    )
}
