package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import com.cleanfolder.app.R

/** The keyboard is there at once, unless something is already written. */
@Composable
fun SearchField(
    text: String,
    label: String = stringResource(R.string.part_of_name),
    onType: (String) -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    // why: the cursor stands at the end after a turn of the phone, and the field needs a place to keep it
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val write = { new: TextFieldValue ->
        val isOther = new.text != field.text
        field = new
        if (isOther) onType(new.text)
    }
    OutlinedTextField(
        field,
        write,
        Modifier.focusRequester(focus).fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        trailingIcon = {
            if (field.text.isNotEmpty()) {
                IconAction(R.drawable.ic_close, stringResource(R.string.clear)) { write(TextFieldValue()) }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = ControlShape,
        colors = fieldColors(),
    )
}
