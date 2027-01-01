package com.cleanfolder.app

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Course
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Manner
import com.cleanfolder.app.extract.ExtractActions
import com.cleanfolder.app.extract.ExtractScreen
import com.cleanfolder.app.extract.Goal
import com.cleanfolder.app.extract.Load
import com.cleanfolder.app.files.pathOf
import com.cleanfolder.app.files.spaceOf
import com.cleanfolder.app.folders.wayTo
import com.cleanfolder.app.settings.ExtractTo
import com.cleanfolder.app.settings.Extracting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** As the settings say. A folder that is gone gives way to the one beside the archive. */
internal fun Extracting.course() =
    Course(
        File(folder).takeIf { to == ExtractTo.SAME && it.isDirectory },
        hasOwnFolder,
        showsFiles,
        manner,
    )

/** Android's own page for a folder. [onPlace] gets one that files can really go to. */
@Composable
internal fun rememberFolderPicker(
    onWrong: () -> Unit,
    onPlace: (File) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(OpenDocumentTree()) { uri: Uri? ->
            val place = uri?.let(context::pathOf)
            if (place != null) {
                onPlace(place)
            } else if (uri != null) {
                onWrong()
            }
        }
    return { picker.launch(null) }
}

/** The page before files come out, for the open archive or for the chosen ones. */
@Composable
internal fun ExtractPart(
    desk: Desk,
    state: DeskState,
    onBack: () -> Unit,
    onStarted: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as CleanFolderApp
    val store = app.settings
    val settings by store.state.collectAsStateWithLifecycle()
    val usual = settings.extracting
    // why: Compose keeps what is chosen over a turn of the phone
    var course by rememberSaveable(stateSaver = courseSaver) { mutableStateOf(usual.course()) }
    val load = loadOf(state)
    val first = state.opened?.item ?: state.pickedArchives.firstOrNull()
    if (load == null || first == null) return LaunchedEffect(Unit) { onBack() }
    SideEffect { Place.screen = "extract" }
    BackHandler(onBack = onBack)
    val start = { chosen: Course ->
        desk.extract(chosen)
        onStarted()
    }
    val wrong = { desk.say(Notice.WrongPlace) }
    val browse = rememberFolderPicker(wrong) { course = course.copy(place = it) }
    val ask = rememberFolderPicker(wrong) { start(course.copy(place = it)) }
    val asks = usual.to == ExtractTo.ASK && course.place == null
    val target = if (asks) null else course.folderFor(first, app.folders::besides)
    // Only the name of the archive is missing, when there are more of them
    val shown = if (load.archives > 1) target?.parentFile.takeIf { course.hasOwnFolder } ?: target else target
    val goal = goalOf(shown, app)
    val saved =
        usual.copy(
            to = if (course.place == null) usual.to else ExtractTo.SAME,
            folder = course.place?.path ?: usual.folder,
            showsFiles = course.showsFiles,
            manner = course.manner,
        )
    val actions =
        ExtractActions(
            onCourse = { course = it },
            onBrowse = browse,
            onSave = { store.change { it.copy(extracting = saved) } },
            onStart = { if (asks) ask() else start(course) },
            onBack = onBack,
        )
    ExtractScreen(load, goal, course, isSaved = saved == usual, actions, state.notice)
}

@Composable
private fun goalOf(
    target: File?,
    app: CleanFolderApp,
): Goal {
    if (target == null) return Goal(null)
    val path = wayTo(target).path
    val goal by produceState(Goal(path), target) {
        value =
            withContext(Dispatchers.IO) {
                val space = app.folders.storageOf(target)?.let(::spaceOf)
                Goal(path, !target.exists(), space?.let { it.all - it.used })
            }
    }
    return goal
}

private fun loadOf(state: DeskState): Load? {
    val opened = state.opened
    if (opened != null) {
        val inside = opened.inside ?: return null
        val files = inside.contents.files.filter { opened.chosen.isEmpty() || it.index in opened.chosen }
        return Load(opened.item.name, files = files.size, size = files.sumOf { it.size ?: 0 })
    }
    val archives = state.pickedArchives.ifEmpty { return null }
    return Load(archives.first().name, archives.size, size = archives.sumOf { it.length() })
}

private val courseSaver: Saver<Course, Any> =
    listSaver(
        { it.run { listOf(place?.path, hasOwnFolder, showsFiles, manner.clash, manner.keepsBroken, manner.isFlat) } },
        { saved ->
            val manner = Manner(saved[3] as Choice?, saved[4] as Boolean, saved[5] as Boolean)
            Course((saved[0] as String?)?.let(::File), saved[1] as Boolean, saved[2] as Boolean, manner)
        },
    )
