package com.cleanfolder.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** Rows that belong together, under their name. */
@Composable
fun Group(
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
    Part(title)
    rows()
}

/** The name of what stands below it. The words [link] can be pressed, and end where the page does. */
@Composable
fun Part(
    title: String,
    link: String? = null,
    onLink: () -> Unit = {},
) = Row(
    Modifier.fillMaxWidth().heightIn(min = Size.touchMin).padding(horizontal = Space.l),
    Arrangement.spacedBy(Space.m),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    if (link != null) {
        Box(
            Modifier.sizeIn(Size.touchMin, Size.touchMin).clickable(role = Role.Button, onClick = onLink),
            Alignment.CenterEnd,
        ) { Text(link, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge) }
    }
}

/** Over what was found, because the field is in the place of the title. */
@Composable
fun ChosenPart(
    count: Int,
    onLeave: () -> Unit,
) {
    if (count == 0) return
    Part(pluralStringResource(R.plurals.are_chosen, count, count), stringResource(R.string.leave_choosing), onLeave)
}

/** The same without a name. */
@Composable
fun RowsCard(rows: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(vertical = Space.xs), content = rows)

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
) = Pressed(icon, end, control, modifier, onClick) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    if (value != null) About(value)
}

/** A row for a file or folder that the person named. Its [name] and its [place] take one line each, however long. */
@Composable
fun NameRow(
    @DrawableRes icon: Int,
    name: String,
    control: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    place: String? = null,
    value: String? = null,
    onClick: () -> Unit,
) = Pressed(icon, R.drawable.ic_chevron_right, control, modifier, onClick) {
    NameLine(name)
    if (place != null) PlaceOf(place)
    if (value != null) About(value)
}

@Composable
private fun About(text: String) =
    AnimatedContent(
        text,
        transitionSpec = { (fadeIn() + slideInVertically { it / 2 }) togetherWith fadeOut() },
        label = "value",
    ) { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }

@Composable
private fun Pressed(
    @DrawableRes icon: Int,
    @DrawableRes end: Int,
    control: (@Composable () -> Unit)?,
    modifier: Modifier,
    onClick: () -> Unit,
    texts: @Composable ColumnScope.() -> Unit,
) = Surface(onClick, modifier.fillMaxWidth(), color = Color.Transparent) {
    Row(
        Modifier.heightIn(min = Size.rowSmall).padding(horizontal = Space.l, vertical = Space.s),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        Box(Modifier.width(Size.lead)) { PlainIcon(icon, MaterialTheme.colorScheme.secondary) }
        Column(Modifier.weight(1f), content = texts)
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
    @DrawableRes icon: Int,
    title: String,
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
    onClose: () -> Unit,
) = Ask(icon, title, onClose, { QuietButton(stringResource(R.string.cancel), onClose) }) {
    Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
        choices.forEach { (value, name) ->
            RadioRow(name, value == chosen, inset = Space.none) {
                onClose()
                onChoose(value)
            }
        }
    }
}
