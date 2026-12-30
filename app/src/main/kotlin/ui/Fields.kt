package com.cleanzip.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** Choose one of a few short words, equally wide. [inLine] of them side by side, and with big text two. */
@Composable
fun <T> Chips(
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
    inLine: Int = choices.size,
) = Column(Modifier.selectableGroup(), Arrangement.spacedBy(Space.xs)) {
    val most = if (LocalDensity.current.fontScale >= BIG_TEXT) 2 else inLine
    choices.chunked(most).forEach { line ->
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            line.forEach { (value, text) -> OneChip(text, value == chosen, { onChoose(value) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun OneChip(
    text: String,
    isChosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        isChosen,
        onClick,
        modifier.semantics { role = Role.RadioButton },
        shape = ControlShape,
        color = if (isChosen) colors.primary else colors.secondaryContainer,
        contentColor = if (isChosen) colors.onPrimary else colors.onSecondaryContainer,
    ) {
        Row(
            Modifier.heightIn(min = Size.choice).padding(Space.xs, Space.s),
            Arrangement.Center,
            Alignment.CenterVertically,
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** On or off, and what that means. The whole line can be pressed. */
@Composable
fun SwitchRow(
    title: String,
    about: String,
    isOn: Boolean,
    onTurn: (Boolean) -> Unit,
) {
    val feel = rememberFeel()
    val turn = { on: Boolean ->
        feel.turned(on)
        onTurn(on)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = turn)
            .heightIn(min = Size.touchMin),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(isOn, onCheckedChange = null)
    }
}

/** The box at the end of a line. With [onPress] it can be pressed by itself, and then it needs a [name]. */
@Composable
fun RowCheck(
    state: ToggleableState,
    name: String,
    onPress: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val press =
        if (onPress == null) {
            Modifier
        } else {
            Modifier
                .triStateToggleable(state, role = Role.Checkbox, onClick = onPress)
                .semantics { contentDescription = name }
        }
    Box(Modifier.size(Size.touchMin).then(press), Alignment.Center) {
        val ink = CheckboxDefaults.colors(colors.secondary, checkmarkColor = colors.background)
        TriStateCheckbox(state, onClick = null, colors = ink)
    }
}

/** One line to write in. [hint] stands under it, and is red when it [isWrong]. */
@Composable
fun LineField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    isWrong: Boolean = false,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
) = OutlinedTextField(
    value,
    onChange,
    modifier.fillMaxWidth(),
    label = { Text(label) },
    supportingText = hint?.let { { Text(it) } },
    isError = isWrong,
    singleLine = true,
    keyboardOptions = keyboard,
    shape = ControlShape,
    colors = fieldColors(),
)

@Composable
internal fun fieldColors() =
    MaterialTheme.colorScheme.run {
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = secondary,
            focusedLabelColor = secondary,
            cursorColor = secondary,
        )
    }
