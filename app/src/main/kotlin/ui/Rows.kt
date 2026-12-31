package com.cleanzip.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.cleanzip.app.R
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** Rows that belong together, in one card under their name. */
@Composable
fun Group(
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) = Column {
    Text(
        title,
        Modifier.padding(start = Space.l, top = Space.l, bottom = Space.s).semantics { heading() },
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.titleSmall,
    )
    RowsCard(rows)
}

@Composable
fun RowsCard(rows: @Composable ColumnScope.() -> Unit) =
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(Corner.card), MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(vertical = Space.xs), content = rows)
    }

/** A whole row to press. [value] is what is chosen now. [end] says where it leads: into the app, or out of it. */
@Composable
fun PressRow(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    control: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) = Surface(onClick, modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(
        Modifier.heightIn(min = Size.row).padding(horizontal = Space.l, vertical = Space.s),
        Arrangement.spacedBy(Space.l),
        Alignment.CenterVertically,
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(icon), null, Modifier.size(Size.icon), MaterialTheme.colorScheme.secondary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (value != null) Text(value, color = quiet, style = MaterialTheme.typography.bodyMedium)
        }
        if (control != null) control() else Icon(painterResource(end), null, Modifier.size(Size.iconSmall), quiet)
    }
}

/** On or off. The whole row is the switch. */
@Composable
fun SwitchRow(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    isOn: Boolean,
    onTurn: (Boolean) -> Unit,
) {
    val feel = rememberFeel()
    val state =
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(isOn)
        }
    PressRow(icon, title, state, about, control = { Switch(isOn, onCheckedChange = null) }) {
        feel.turned(!isOn)
        onTurn(!isOn)
    }
}

/** One of a few. A touch chooses and closes. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
            choices.forEach { (value, name) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Size.touchMin)
                        .selectable(value == chosen, role = Role.RadioButton) {
                            onClose()
                            onChoose(value)
                        },
                    Arrangement.spacedBy(Space.m),
                    Alignment.CenterVertically,
                ) {
                    RadioButton(value == chosen, onClick = null)
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    },
    confirmButton = { QuietButton(stringResource(R.string.cancel), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)
