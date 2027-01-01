package com.cleanfolder.app.tools

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.textOf
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.ending
import com.cleanfolder.app.engine.problemWith
import com.cleanfolder.app.ui.Ask
import com.cleanfolder.app.ui.ControlShape
import com.cleanfolder.app.ui.QuietButton
import com.cleanfolder.app.ui.fieldColors
import com.cleanfolder.app.ui.together
import java.io.File

/** The ending stays, because it says what kind of archive it is. */
@Composable
fun RenameDialog(
    file: File,
    onRename: (String) -> Unit,
    onClose: () -> Unit,
) = NameDialog(R.drawable.ic_edit, R.string.rename, onRename, onClose, file.name.removeSuffix(file.ending), file.ending)

/** A name that cannot be is said while it is written. */
@Composable
fun FolderDialog(
    into: File,
    onMake: (String) -> Unit,
    onClose: () -> Unit,
) = NameDialog(R.drawable.ic_folder_new, R.string.new_folder, onMake, onClose, button = R.string.make) {
    problemWith(it, into)
}

@Composable
private fun NameDialog(
    @DrawableRes icon: Int,
    title: Int,
    onName: (String) -> Unit,
    onClose: () -> Unit,
    start: String = "",
    ending: String = "",
    button: Int = title,
    problemOf: (String) -> Problem? = { null },
) {
    val name = rememberTextFieldState(start)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val now = name.text.toString()
    val problem = remember(now) { if (now.isBlank()) null else problemOf(now) }
    val send = {
        if (now.isNotBlank() && problem == null) {
            onClose()
            onName(now)
        }
    }
    val below = problem?.let { textOf(it) } ?: ending.takeIf { it.isNotEmpty() }?.let(::together)
    Ask(
        icon,
        stringResource(title),
        onClose,
        { QuietButton(stringResource(button), send) },
        { QuietButton(stringResource(R.string.cancel), onClose) },
    ) {
        // The other kind of field, with a value, never comes to rest in a dialog and would empty the battery
        OutlinedTextField(
            name,
            Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(stringResource(R.string.name)) },
            supportingText = below?.let { { Text(it) } },
            isError = problem != null,
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = ControlShape,
            colors = fieldColors(),
        )
    }
}
