package com.cleanzip.app.tools

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.engine.ending
import com.cleanzip.app.ui.ControlShape
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.fieldColors
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.together
import java.io.File

/** The ending stays, because it says what kind of archive it is. */
@Composable
fun RenameDialog(
    file: File,
    onRename: (String) -> Unit,
    onClose: () -> Unit,
) {
    val name = rememberTextFieldState(file.name.removeSuffix(file.ending))
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            // The other kind of field, with a value, never comes to rest in a dialog and would empty the battery
            OutlinedTextField(
                name,
                Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text(stringResource(R.string.name)) },
                supportingText = file.ending.takeIf { it.isNotEmpty() }?.let { { Text(together(it)) } },
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = ControlShape,
                colors = fieldColors(),
            )
        },
        confirmButton = {
            QuietButton(stringResource(R.string.rename), {
                if (name.text.isNotBlank()) {
                    onClose()
                    onRename(name.text.toString())
                }
            })
        },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}
