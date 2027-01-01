package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R

/** Hidden, until the eye is pressed. The keyboard learns nothing from it. */
@Composable
fun PasswordField(
    typed: TextFieldState,
    hint: String?,
    isWrong: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.password),
    /** Not where a lock stands above it already. */
    hasLock: Boolean = true,
) {
    var isShown by remember { mutableStateOf(false) } // why: Compose keeps it in here
    OutlinedSecureTextField(
        typed,
        modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = if (hasLock) ({ Icon(painterResource(R.drawable.ic_lock), null) }) else null,
        trailingIcon = {
            val icon = if (isShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility
            val name = stringResource(if (isShown) R.string.hide_password else R.string.show_password)
            IconAction(icon, name) { isShown = !isShown }
        },
        supportingText = hint?.let { { Text(it) } },
        isError = isWrong,
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        onKeyboardAction = { onDone() },
        shape = ControlShape,
        colors = fieldColors(),
    )
}
