package com.cleanfolder.app.write

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import com.cleanfolder.app.desk.Written
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.theme.LocalInk
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The page with all signs. */
@Composable
internal fun WritePage(
    written: Written,
    found: Found,
    look: TextLook,
    modifier: Modifier,
    actions: WriteActions,
) {
    val script = written.script
    val now by rememberUpdatedState(actions)
    var pen by remember(script) { mutableStateOf<Pen?>(null) } // why: Android makes it
    val colors = MaterialTheme.colorScheme
    val space = with(LocalDensity.current) { Space.s.roundToPx() }
    val looks =
        PenLook(
            colors.onSurface.toArgb(),
            colors.onSurfaceVariant.toArgb(),
            colors.secondary.toArgb(),
            LocalInk.current,
            look,
            space,
        )
    AndroidView(
        { context ->
            Pen(context, script, written.kind.isCode, { now.onTouched() }, { now.onTooMuch() }).also { pen = it }
        },
        modifier,
        // why: the pulse is read, so this runs again after each change of the script
        update = { view ->
            written.pulse.let { view.look(looks) }
            view.follow()
            view.paint.found = found
        },
    )
    // A moment after the last letter, away from the keyboard
    LaunchedEffect(pen, written.pulse) {
        val page = pen ?: return@LaunchedEffect
        if (written.pulse > 0) delay(WAIT_MILLIS)
        val text = script.text
        val tints = withContext(Dispatchers.Default) { tint(text, written.kind) }
        page.paint.show(tints)
    }
    LaunchedEffect(
        pen,
        found.span,
    ) { found.span?.let { pen?.showLine((script.lineAt(it.from) - ABOVE).coerceAtLeast(0)) } }
}

private const val WAIT_MILLIS = 120L
private const val ABOVE = 3
