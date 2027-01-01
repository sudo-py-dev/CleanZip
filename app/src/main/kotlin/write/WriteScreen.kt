package com.cleanfolder.app.write

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.desk.Written
import com.cleanfolder.app.files.TextKind
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WriteActions(
    val onTouched: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onTurn: () -> Unit = {},
    /** Null in this and the next two: it is out of the safe folder. */
    val onCopy: (() -> Unit)? = {},
    val onSend: (() -> Unit)? = {},
    val onOpenWith: (() -> Unit)? = {},
    val onLook: (TextLook) -> Unit = {},
    val onLink: (String) -> Unit = {},
    val onTooMuch: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** A text, to write or to read clean. [place] is where it lies. */
@Composable
fun WriteScreen(
    written: Written,
    look: TextLook,
    notice: Notice?,
    actions: WriteActions,
) {
    var word by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
    var at by rememberSaveable(word) { mutableIntStateOf(0) } // why: the same
    val script = written.script
    val canWrite = written.paper.canWrite
    val places by rememberFound(word, written.pulse) { if (canWrite) script.text else written.paper.text }
    val found = Found(places, word.orEmpty().length, at.coerceIn(0, (places.size - 1).coerceAtLeast(0)))
    val closeSearch = { word = null }
    BackHandler { if (word != null) closeSearch() else actions.onBack() }
    val turn = { closeSearch().also { actions.onTurn() } }
    val signs =
        when {
            written.kind == TextKind.MARKDOWN -> Sign.forMarkdown
            written.kind.isCode -> Sign.forCode
            else -> emptyList()
        }
    Page(
        short(written.goal.name),
        onBack = actions.onBack,
        end = {
            SaveButton(written, actions.onSave)
            if (written.canTurn) {
                val (icon, name) =
                    if (written.isReading) {
                        R.drawable.ic_edit to R.string.write
                    } else {
                        R.drawable.ic_visibility to R.string.read
                    }
                IconAction(icon, stringResource(name), onClick = turn)
            }
            WriteMenu(written, look, actions) {
                // Each word can be found only where all signs are
                if (written.isReading && written.canTurn) turn()
                word = ""
            }
        },
        foot = {
            val line = Modifier.fillMaxWidth().padding(Space.l, Space.m)
            if (notice != null) Column(line) { NoticeLine(notice) }
            when {
                !canWrite -> {
                    val why = if (written.paper.isFixed) R.string.only_read_safe else R.string.only_read
                    Text(stringResource(why), line)
                }
                written.isReading -> Unit
                else -> SignRow(script, written.pulse, signs, actions.onTouched)
            }
        },
        isWide = true,
    ) { modifier ->
        Column(modifier) {
            // why: what was searched last stays while the bar goes
            val last = remember { arrayOf("") }.also { all -> word?.let { all[0] = it } }
            AnimatedVisibility(word != null) {
                FindBar(last[0], found.places.size, found.now, { word = it }, { at = it }, closeSearch)
            }
            Crossfade(written.isReading, Modifier.weight(1f), Motion.calm(), "page") { isReading ->
                val whole = Modifier.fillMaxSize()
                when {
                    !canWrite -> LongPage(written.paper.text, found, look.letters, whole)
                    !isReading -> WritePage(written, found, look, whole, actions)
                    written.kind == TextKind.WEB -> Web(written, whole, actions)
                    else -> Clean(written, whole, actions)
                }
            }
        }
    }
}

@Composable
private fun Web(
    written: Written,
    modifier: Modifier,
    actions: WriteActions,
) = AndroidView(
    { WebPage.view(it, actions.onLink, actions.onTurn) },
    modifier,
    onRelease = { if (it is WebView) it.destroy() },
    update = { view -> written.pulse.let { WebPage.show(view, written.script.text) } },
)

@Composable
private fun Clean(
    written: Written,
    modifier: Modifier,
    actions: WriteActions,
) {
    val script = written.script
    val blocks by produceState<List<Block>?>(null, written.pulse) {
        val text = script.text
        value = withContext(Dispatchers.Default) { Markdown.read(text) }
    }
    val all = blocks ?: return
    ReadPage(all, script.top, modifier, { script.top = it }, {
        script.tick(it)
        actions.onTouched()
    }, actions.onLink)
}
