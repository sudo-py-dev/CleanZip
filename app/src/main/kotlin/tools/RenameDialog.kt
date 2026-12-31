package com.cleanzip.app.tools

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.LineField
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.together
import java.io.File

/** The ending stays, because it says what kind of archive it is. */
@Composable
fun RenameDialog(
    archive: File,
    onRename: (String) -> Unit,
    onClose: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(archive.nameWithoutExtension) } // why: Compose keeps it over a turn
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.rename)) },
        text = {
            val label = stringResource(R.string.name)
            LineField(name, { name = it }, label, Modifier.focusRequester(focus), together(".${archive.extension}"))
        },
        confirmButton = {
            QuietButton(stringResource(R.string.rename), {
                if (name.isNotBlank()) {
                    onClose()
                    onRename(name)
                }
            })
        },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}
