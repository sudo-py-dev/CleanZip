package com.cleanfolder.app.office

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.desk.Study
import com.cleanfolder.app.folders.DotsMenu
import com.cleanfolder.app.folders.MenuLine
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.write.FindBar
import com.cleanfolder.app.write.SizeLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class OfficeActions(
    /** The person is at another part of the text, or on another sheet. */
    val onPlace: (Int) -> Unit = {},
    val onLink: (String) -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onDark: (Boolean) -> Unit = {},
    val onNear: (Float) -> Unit = {},
    /** Null: there is no printer service here. */
    val onPrint: ((Press) -> Unit)? = null,
    /** It is out of the safe folder, and nobody else gets it. */
    val isSecret: Boolean = false,
    val onSend: () -> Unit = {},
    val onOpenWith: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** A file of Word or Excel, only to read. */
@Composable
fun OfficeScreen(
    study: Study,
    look: TextLook,
    notice: Notice?,
    actions: OfficeActions,
) = when (val office = study.office) {
    is Story -> StoryScreen(study, office, look, notice, actions)
    is Book -> BookScreen(study, office, look, notice, actions)
    // Slides have the page of a PDF
    is Show -> Unit
}

/** What is searched, and which place is shown. */
internal class Searching(
    private val typed: () -> String?,
    private val onType: (String?) -> Unit,
    private val index: () -> Int,
    private val onIndex: (Int) -> Unit,
) {
    var word: String?
        get() = typed()
        set(new) = onType(new)
    var at: Int
        get() = index()
        set(new) = onIndex(new)
}

@Composable
internal fun rememberSearching(): Searching {
    var word by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
    var at by rememberSaveable { mutableIntStateOf(0) } // why: the same
    return remember {
        Searching({ word }, {
            word = it
            at = 0
        }, { at }, { at = it })
    }
}

/** Null while it still looks. */
@Composable
internal fun <T> rememberHits(
    key: Any,
    word: String?,
    find: (String) -> List<T>,
): List<T>? {
    val hits by produceState<List<T>?>(emptyList(), key, word) {
        value = if (word.isNullOrBlank()) emptyList() else null
        if (word.isNullOrBlank()) return@produceState
        delay(WAIT_MILLIS)
        value = withContext(Dispatchers.Default) { find(word) }
    }
    return hits
}

/** The bar, the search and the three dots are the same for a text and for a table. */
@Composable
internal fun OfficeFrame(
    study: Study,
    look: TextLook,
    notice: Notice?,
    actions: OfficeActions,
    searching: Searching,
    count: Int?,
    onPrint: () -> Press,
    /** How big the letters are, when this can be changed. */
    near: Nearer? = null,
    foot: @Composable ColumnScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    val word = searching.word
    BackHandler { if (word != null) searching.word = null else actions.onBack() }
    Page(
        short(study.file.name),
        onBack = actions.onBack,
        end = {
            IconAction(R.drawable.ic_search, stringResource(R.string.search)) { searching.word = "" }
            DotsMenu { then ->
                val paper = if (look.hasDarkPaper) R.string.light_paper else R.string.dark_paper
                MenuLine(R.drawable.ic_dark, paper, then { actions.onDark(!look.hasDarkPaper) })
                if (!actions.isSecret) {
                    MenuLine(R.drawable.ic_share, R.string.send, then(actions.onSend))
                    actions.onPrint?.let { MenuLine(R.drawable.ic_print, R.string.print, then { it(onPrint()) }) }
                    MenuLine(R.drawable.ic_apps, R.string.open_with, then(actions.onOpenWith))
                }
                if (near == null) return@DotsMenu
                HorizontalDivider()
                SizeLine("${(near.now * 100).toInt()}%", { near.step(-1) }, { near.step(1) })
            }
        },
        foot = {
            if (notice != null) Column(Modifier.fillMaxWidth().padding(Space.l, Space.m)) { NoticeLine(notice) }
            foot()
        },
        isWide = true,
    ) { modifier ->
        Column(modifier) {
            // why: what was searched last stays while the bar goes
            val last = remember { arrayOf("") }.also { all -> word?.let { all[0] = it } }
            AnimatedVisibility(word != null) {
                FindBar(
                    last[0],
                    count ?: 0,
                    searching.at,
                    { searching.word = it },
                    { searching.at = it },
                    { searching.word = null },
                    count != null,
                )
            }
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

private const val WAIT_MILLIS = 200L
