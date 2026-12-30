package com.cleanzip.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.ui.theme.Corner

/** Hidden, until the eye is pressed. The keyboard learns nothing from it. */
@Composable
fun PasswordField(
    typed: TextFieldState,
    error: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isShown by remember { mutableStateOf(false) } // why: Compose keeps it in here
    val colors = MaterialTheme.colorScheme
    OutlinedSecureTextField(
        typed,
        modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.password)) },
        trailingIcon = {
            val icon = if (isShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility
            val name = stringResource(if (isShown) R.string.hide_password else R.string.show_password)
            IconAction(icon, name) { isShown = !isShown }
        },
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        onKeyboardAction = { onDone() },
        shape = RoundedCornerShape(Corner.control),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.secondary,
                focusedLabelColor = colors.secondary,
                cursorColor = colors.secondary,
            ),
    )
}
