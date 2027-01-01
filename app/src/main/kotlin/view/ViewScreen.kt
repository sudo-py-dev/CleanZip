package com.cleanfolder.app.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Shown
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.popsIn
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.QuietRoom
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.launch

class ViewActions(
    val onTurn: (Int) -> Unit = {},
    /** Null, as "open with": it is out of the safe folder. */
    val onSend: (() -> Unit)? = {},
    val onRename: () -> Unit = {},
    val onMove: () -> Unit = {},
    val onCopy: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onOpenWith: (() -> Unit)? = {},
    val onBack: () -> Unit = {},
)

/** Photos and videos on the whole screen. A swipe brings the next one, and a touch leaves only the picture. */
@Composable
fun ViewScreen(
    shown: Shown,
    notice: Notice?,
    actions: ViewActions,
) {
    val items = shown.items
    val count = rememberUpdatedState(items.size)
    val pager = rememberPagerState(shown.at) { count.value }
    val scope = rememberCoroutineScope()
    val onTurn by rememberUpdatedState(actions.onTurn)
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onTurn(it) } }
    var showsTools by rememberSaveable { mutableStateOf(true) } // why: Compose keeps it over a turn of the phone
    val at = pager.currentPage.coerceIn(items.indices)
    val item = items[at]
    val film = rememberFilm(item.file).takeIf { item.kind == Kind.MOVIE }
    QuietRoom(showsTools)
    CompositionLocalProvider(LocalContentColor provides KindColors.onShade) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                pager,
                Modifier.fillMaxSize().popsIn(),
                beyondViewportPageCount = 1,
                pageSpacing = Space.l,
                key = { items.getOrNull(it)?.file?.path ?: it },
            ) { page ->
                val one = items.getOrNull(page) ?: return@HorizontalPager
                val onTouch = { showsTools = !showsTools }
                if (one.kind == Kind.MOVIE) {
                    FilmPage(one, film.takeIf { page == at }, showsTools, onTouch, actions.onOpenWith)
                } else {
                    BigPhoto(one, page == at, onTouch, actions.onOpenWith)
                }
            }
            Tools(showsTools, Alignment.TopCenter) { ViewBar(item, at, items.size, shown.canChange, actions) }
            Tools(showsTools, Alignment.BottomCenter) {
                ViewFoot(shown.canChange, notice, actions) {
                    if (film != null && film.length > 0) FilmTime(film.position, film.length, film::seek)
                    if (items.size > 1) {
                        Shots(
                            items,
                            at,
                        ) { scope.launch { pager.animateScrollToPage(it, animationSpec = Motion.soft()) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Tools(
    isShown: Boolean,
    place: Alignment,
    content: @Composable () -> Unit,
) = AnimatedVisibility(isShown, Modifier.align(place), fadeIn(Motion.calm()), fadeOut(Motion.calm())) { content() }
