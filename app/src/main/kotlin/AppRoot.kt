package com.cleanzip.app

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.access.AccessScreen
import com.cleanzip.app.access.asksInSettings
import com.cleanzip.app.access.canUseFiles
import com.cleanzip.app.access.openAccessPage
import com.cleanzip.app.access.tryToOpen
import com.cleanzip.app.crash.Place
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.QuestionActions
import com.cleanzip.app.desk.QuestionDialog
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.pathOf
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.FoldersScreen
import com.cleanzip.app.folders.MOST_LINES
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.inside.InsideScreen
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import java.io.File

/** Connects the screens with the app and with Android. */
@Composable
fun AppRoot(desk: Desk) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.canUseFiles()) } // why: Android does not tell when it changes
    LifecycleResumeEffect(Unit) {
        isAllowed = context.canUseFiles()
        if (isAllowed) desk.refresh()
        onPauseOrDispose { }
    }
    if (isAllowed) Files(desk) else Access { isAllowed = context.canUseFiles().also { if (it) desk.refresh() } }
}

@Composable
private fun Access(onAnswer: () -> Unit) {
    val context = LocalContext.current
    var hasNoPage by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the answer of Android in here
    val question =
        rememberLauncherForActivityResult(RequestMultiplePermissions()) { answers ->
            // After two times No Android never asks again, and only the settings are left
            if (answers.values.any { !it }) hasNoPage = !context.openAccessPage()
            onAnswer()
        }
    SideEffect { Place.screen = "access" }
    AccessScreen(hasNoPage) {
        if (asksInSettings) {
            hasNoPage = !context.openAccessPage()
        } else {
            question.launch(arrayOf(READ_EXTERNAL_STORAGE, WRITE_EXTERNAL_STORAGE))
        }
    }
}

@Composable
private fun Files(desk: Desk) {
    val context = LocalContext.current
    val state by desk.state.collectAsStateWithLifecycle()
    var inside by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it over a turn of the phone
    val picker =
        rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
            val place = uri?.let(context::pathOf)
            if (place != null) {
                desk.extract(place)
            } else if (uri != null) {
                desk.say(Notice.WrongPlace)
            }
        }
    val actions =
        FoldersActions(
            onItem = { if (!desk.tap(it)) context.show(it, desk) },
            onChoose = desk::choose,
            onInside = { inside = it.path },
            onExtract = desk::extract,
            onOtherPlace = { picker.launch(null) },
            onStop = desk::stop,
            onFresh = { state.fresh?.let { desk.go(it.folder) } },
            onUp = if (canGoUp(state)) ({ desk.back() }) else null,
        )
    val isWorking = state.opened?.work != null
    LaunchedEffect(state.opened == null) { if (state.opened == null) inside = null }
    Box(if (isWorking) Modifier.keepScreenOn() else Modifier) {
        val shown = inside
        val node = state.opened?.inside?.let { all -> shown?.let { Tree.find(all.root, it) } }
        val opened = state.opened
        SideEffect { Place.screen = if (node != null) "inside" else "folders" }
        if (opened != null && node != null) {
            val up = { inside = above(node.path, start = opened.inside?.start) }
            BackHandler(onBack = up)
            InsideScreen(node, opened, actions, up)
        } else {
            BackHandler(state.opened != null && !isWorking || canGoUp(state)) { desk.back() }
            FoldersScreen(wayTo(state.folder), state, actions)
        }
        state.question?.let {
            QuestionDialog(it, QuestionActions(desk::unlock, desk::extractHuge, desk::stop, desk::leaveQuestion))
        }
    }
}

/** Null: out of the archive, back to the list, which shows the start itself when that is short. */
internal fun above(
    path: String,
    start: Node?,
): String? {
    if (start == null || path == start.path) return null
    val up = path.substringBeforeLast('/', "")
    return up.takeUnless { it == start.path && start.children.size <= MOST_LINES }
}

@Composable
private fun canGoUp(state: DeskState): Boolean {
    val app = LocalContext.current.applicationContext as CleanZipApp
    return remember(state.folder) { app.folders.canGoUp(state.folder) }
}

/** Another app shows the file. It may read this one file, and nothing else. */
private fun Context.show(
    item: Item,
    desk: Desk,
) {
    val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.file.extension.lowercase()) ?: "*/*"
    val uri = shared(item.file)
    val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (uri == null || !tryToOpen(view)) desk.say(Notice.NoApp)
}

private fun Context.shared(file: File) =
    try {
        FileProvider.getUriForFile(this, "$packageName.files", file)
    } catch (_: IllegalArgumentException) {
        null // a storage in a place that Android does not usually use
    }
