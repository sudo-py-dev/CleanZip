package com.cleanfolder.app.pdf

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Read
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.QuietRoom
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.write.FindBar

class PdfActions(
    /** The person is on another page now. */
    val onPage: (Int) -> Unit = {},
    val onLink: (String) -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onDark: (Boolean) -> Unit = {},
    val onSavePage: (Int) -> Unit = {},
    val onSendPage: (Int) -> Unit = {},
    /** It is out of the safe folder, and nobody else gets it. */
    val isSecret: Boolean = false,
    /** Null: this one cannot be printed. */
    val onPrint: (() -> Unit)? = null,
    val onSend: () -> Unit = {},
    val onOpenWith: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** All pages below each other. A touch leaves nothing but them on the screen. */
@Composable
fun PdfScreen(
    read: Read,
    isDark: Boolean,
    notice: Notice?,
    actions: PdfActions,
) {
    val leaves = read.leaves
    val list = rememberLazyListState(read.start)
    val near = rememberSaveable(list, saver = Nearness.saver(list)) { Nearness(list) }
    val page by remember(list) { derivedStateOf { list.pageNow() } }
    LaunchedEffect(page) { actions.onPage(page) }
    var showsTools by rememberSaveable { mutableStateOf(true) } // why: Compose keeps it over a turn of the phone
    var word by rememberSaveable { mutableStateOf<String?>(null) } // why: the same
    var at by rememberSaveable(word) { mutableIntStateOf(0) } // why: the same
    var isPulling by remember { mutableStateOf(false) } // why: Compose keeps it in here
    var barHeight by remember { mutableIntStateOf(0) } // why: it is known when the bar was measured
    val choice = rememberChoice(leaves)
    val hunt by rememberHunt(leaves, word) { list.pageNow() }
    val hit = hunt.hits.getOrNull(at)
    val closeSearch = { word = null }
    BackHandler {
        when {
            choice.chosen != null -> choice.leave()
            word != null -> closeSearch()
            else -> actions.onBack()
        }
    }
    QuietRoom(showsTools, isBlack = false)
    val back = if (isDark) MaterialTheme.colorScheme.scrim else MaterialTheme.colorScheme.surfaceVariant
    val ink = remember(isDark) { LeafInk(isDark) }
    BoxWithConstraints(Modifier.fillMaxSize().background(back)) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val high = constraints.maxHeight.toFloat()
        LaunchedEffect(hit) {
            if (hit == null) return@LaunchedEffect
            val size = leaves.size(hit.page) ?: return@LaunchedEffect
            near.showAt(hit.page, hit.areas.first().center * near.scale * (width / size.width))
        }
        val touch =
            LeafTouch(
                onTap = { link ->
                    when {
                        choice.chosen != null -> choice.leave()
                        link?.address != null -> actions.onLink(link.address)
                        link != null -> near.goTo(link, width, leaves)
                        word == null -> showsTools = !showsTools
                    }
                },
                onTwice = { it, place -> near.turn(place + Offset(0f, list.topOf(it)), width) },
                onChoose = { it, from, to -> if (leaves.hasWords) choice.choose(it, from, to) },
            )
        Paper(leaves, near, width, with(density) { barHeight.toDp() }) {
            Leaf(leaves, it, near, width, ink, hunt.on(it), hit, choice.on(it), touch)
        }
        Tools(showsTools, Alignment.TopCenter) {
            Column(Modifier.onSizeChanged { barHeight = it.height }) {
                PdfBar(read, page, isDark, actions) { word = "" }
                // why: what was searched last stays while the bar goes
                val last = remember { arrayOf("") }.also { all -> word?.let { all[0] = it } }
                AnimatedVisibility(word != null) {
                    Box(Modifier.background(MaterialTheme.colorScheme.surface)) {
                        FindBar(last[0], hunt.hits.size, at, { word = it }, { at = it }, closeSearch, hunt.isDone)
                    }
                }
            }
        }
        if (leaves.count > 1) {
            val isMoving = list.isScrollInProgress || isPulling
            Tools((showsTools && word == null) || isMoving, Alignment.TopEnd) {
                val low = with(density) { Size.bar.toPx() * 2 }
                PageHandle(
                    page,
                    leaves.count,
                    { list.part() },
                    { high - barHeight - low },
                    { isPulling = it },
                    { list.requestScrollToItem(it) },
                    Modifier.offset { IntOffset(0, barHeight) },
                )
            }
        }
        Tools(choice.chosen != null || (notice != null && showsTools), Alignment.BottomCenter) {
            PdfFoot(choice.last, choice.chosen != null, notice, {
                actions.onCopy(it)
                choice.leave()
            }, choice::leave)
        }
    }
}

@Composable
private fun BoxScope.Tools(
    isShown: Boolean,
    place: Alignment,
    content: @Composable () -> Unit,
) = AnimatedVisibility(isShown, Modifier.align(place), fadeIn(Motion.calm()), fadeOut(Motion.calm())) { content() }
