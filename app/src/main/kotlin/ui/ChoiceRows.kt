package com.cleanzip.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.cleanzip.app.R
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** One of a few. In a dialog, which has its own edge, the [inset] is none. */
@Composable
fun RadioRow(
    text: String,
    isChosen: Boolean,
    about: String? = null,
    inset: Dp = Space.l,
    onChoose: () -> Unit,
) = WithMark(
    text,
    about,
    inset,
    Modifier.selectable(isChosen, role = Role.RadioButton, onClick = onChoose),
) {
    val colors = MaterialTheme.colorScheme
    RadioButton(isChosen, null, colors = RadioButtonDefaults.colors(colors.secondary, colors.onSurfaceVariant))
}

/** Yes or no, as a box. */
@Composable
fun TickRow(
    text: String,
    isOn: Boolean,
    about: String? = null,
    inset: Dp = Space.l,
    onTurn: (Boolean) -> Unit,
) = WithMark(text, about, inset, Modifier.toggleable(isOn, role = Role.Checkbox, onValueChange = onTurn)) {
    Checkbox(isOn, null, colors = checkColors())
}

@Composable
internal fun checkColors() =
    MaterialTheme.colorScheme.run {
        CheckboxDefaults.colors(secondary, uncheckedColor = onSurfaceVariant, checkmarkColor = background)
    }

@Composable
private fun WithMark(
    text: String,
    about: String?,
    inset: Dp,
    modifier: Modifier,
    mark: @Composable () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = Size.touchMin).padding(inset, Space.s),
    Arrangement.spacedBy(Space.l),
    Alignment.CenterVertically,
) {
    Box(Modifier.size(Size.icon), Alignment.Center) { mark() }
    Column(Modifier.weight(1f)) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (about != null) {
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            Text(about, color = quiet, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Some things that are on or off. They count at once. */
class Tick(
    val text: String,
    val isOn: Boolean,
    val onTurn: (Boolean) -> Unit,
)

@Composable
fun TicksDialog(
    title: String,
    ticks: List<Tick>,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ticks.forEach { TickRow(it.text, it.isOn, inset = Space.none, onTurn = it.onTurn) }
        }
    },
    confirmButton = { QuietButton(stringResource(R.string.done), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)
