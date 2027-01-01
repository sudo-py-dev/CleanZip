package com.cleanfolder.app.write

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Written
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.ChangingIcon
import com.cleanfolder.app.ui.ControlShape
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** Comes when something can be saved, and goes when it is. */
@Composable
internal fun SaveButton(
    written: Written,
    onSave: () -> Unit,
) = AnimatedVisibility(
    written.isChanged,
    enter = fadeIn(Motion.calm()) + expandHorizontally(Motion.calm()),
    exit = fadeOut(Motion.calm()) + shrinkHorizontally(Motion.calm()),
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onSave,
        Modifier.heightIn(min = Size.touchMin).padding(vertical = Space.xs),
        enabled = !written.isSaving,
        shape = ControlShape,
        color = colors.primary,
        contentColor = colors.onPrimary,
    ) {
        Row(
            Modifier.padding(horizontal = Space.m),
            Arrangement.spacedBy(Space.xs),
            Alignment.CenterVertically,
        ) {
            val icon = if (written.isSaving) R.drawable.ic_schedule else R.drawable.ic_check
            ChangingIcon(icon, null, Modifier.size(Size.iconSmall))
            Text(stringResource(R.string.save), maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun WriteMenu(
    written: Written,
    look: TextLook,
    actions: WriteActions,
    onSearch: () -> Unit,
) = DotsMenu { then ->
    MenuLine(R.drawable.ic_search, R.string.search, then(onSearch))
    actions.onCopy?.let { MenuLine(R.drawable.ic_copy, R.string.save_copy, then(it)) }
    actions.onSend?.let { MenuLine(R.drawable.ic_share, R.string.send, then(it)) }
    actions.onOpenWith?.let { MenuLine(R.drawable.ic_apps, R.string.open_with, then(it)) }
    // The clean page has its own sizes
    if (written.canTurn && written.isReading) return@DotsMenu
    HorizontalDivider()
    if (written.paper.canWrite) {
        val name = if (look.wraps) R.string.long_lines else R.string.wrap_lines
        MenuLine(R.drawable.ic_wrap, name, then { actions.onLook(look.copy(wraps = !look.wraps)) })
    }
    SizeLine("${look.letters}", { actions.onLook(look.smaller()) }, { actions.onLook(look.bigger()) })
}

/** It stays open, because the right size takes some touches. */
@Composable
internal fun SizeLine(
    size: String,
    onSmaller: () -> Unit,
    onBigger: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = Space.m), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_letters), null, tint = MaterialTheme.colorScheme.secondary)
        Text(size, Modifier.weight(1f).padding(start = Space.m))
        IconAction(R.drawable.ic_remove, stringResource(R.string.smaller), onClick = onSmaller)
        IconAction(R.drawable.ic_add, stringResource(R.string.bigger), onClick = onBigger)
    }
}

/** What a keyboard of a phone hides, right above it. */
@Composable
internal fun SignRow(
    script: Script,
    /** Goes up when the script changes. */
    pulse: Int,
    signs: List<Sign>,
    onTouched: () -> Unit,
) = Row(
    Modifier.fillMaxWidth().heightIn(min = Size.touchMin).padding(horizontal = Space.xs),
    if (signs.isEmpty()) Arrangement.Center else Arrangement.Start,
    Alignment.CenterVertically,
) {
    val act = { what: Script.() -> Unit -> script.what().also { onTouched() } }
    // why: the script is no state of Compose, and the pulse says when to look again
    val (canUndo, canRedo) = pulse.let { script.canUndo to script.canRedo }
    StepIcon(R.drawable.ic_undo, R.string.undo, canUndo) { act(Script::undo) }
    StepIcon(R.drawable.ic_redo, R.string.redo, canRedo) { act(Script::redo) }
    if (signs.isEmpty()) return@Row
    VerticalDivider(Modifier.height(Size.icon))
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        signs.forEach { sign ->
            val name = stringResource(sign.label)
            IconButton({ act { press(sign) } }, Modifier.size(Size.touchMin).semantics { contentDescription = name }) {
                if (sign.icon != null) {
                    Icon(painterResource(sign.icon), null)
                } else {
                    val (open, close) = sign.around ?: return@IconButton
                    Text(open + close, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun StepIcon(
    icon: Int,
    name: Int,
    isOn: Boolean,
    onClick: () -> Unit,
) = IconButton(onClick, Modifier.size(Size.touchMin), enabled = isOn) {
    Icon(painterResource(icon), stringResource(name))
}
