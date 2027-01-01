package com.cleanfolder.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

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
        // With big text one word can need two lines, and then its neighbor grows along
        Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(Space.s)) {
            val size = Modifier.weight(1f).fillMaxHeight()
            line.forEach { (value, text) -> OneChip(text, value == chosen, { onChoose(value) }, size) }
        }
    }
}

/** As many as there are, in one line that moves to the side and reaches the edges. */
@Composable
fun <T> ChipLine(
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
) = Row(
    Modifier.horizontalScroll(rememberScrollState()).selectableGroup().padding(Space.l, Space.xs),
    Arrangement.spacedBy(Space.s),
) {
    choices.forEach { (value, text) -> OneChip(text, value == chosen, { onChoose(value) }, sides = Space.l) }
}

@Composable
private fun OneChip(
    text: String,
    isChosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sides: Dp = Space.xs,
) {
    val colors = MaterialTheme.colorScheme
    val touch = remember { MutableInteractionSource() }
    val color = if (isChosen) colors.primary else colors.secondaryContainer
    val ink = if (isChosen) colors.onPrimary else colors.onSecondaryContainer
    Surface(
        isChosen,
        onClick,
        modifier.givesWay(touch).semantics { role = Role.RadioButton },
        shape = ControlShape,
        color = animateColorAsState(color, Motion.calm(), label = "chip").value,
        contentColor = animateColorAsState(ink, Motion.calm(), label = "word").value,
        interactionSource = touch,
    ) {
        Row(
            Modifier.heightIn(min = Size.choice).padding(sides, Space.s),
            Arrangement.Center,
            Alignment.CenterVertically,
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** The box at the end of a line. With [onPress] it can be pressed by itself, and then it needs a [name]. */
@Composable
fun RowCheck(
    state: ToggleableState,
    name: String,
    onPress: (() -> Unit)? = null,
) {
    val press =
        if (onPress == null) {
            Modifier
        } else {
            Modifier
                .triStateToggleable(state, role = Role.Checkbox, onClick = onPress)
                .semantics { contentDescription = name }
        }
    Box(Modifier.size(Size.touchMin).then(press), Alignment.Center) {
        TriStateCheckbox(state, onClick = null, colors = checkColors())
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
