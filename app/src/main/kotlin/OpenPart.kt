package com.cleanzip.app

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.desk.Coming
import com.cleanzip.app.desk.Desk
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.canBeShown
import com.cleanzip.app.files.Kind
import com.cleanzip.app.opening.Apps
import com.cleanzip.app.opening.Asked
import com.cleanzip.app.opening.OpenActions
import com.cleanzip.app.opening.OpenSheet
import com.cleanzip.app.opening.Opener
import com.cleanzip.app.opening.OpenerApp
import com.cleanzip.app.opening.Remembered
import com.cleanzip.app.opening.Step
import com.cleanzip.app.opening.endingOf
import com.cleanzip.app.opening.typeByName
import com.cleanzip.app.settings.SettingsStore
import com.cleanzip.app.ui.Ask
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Opens files with other apps, and keeps the question with which one while the phone turns. */
class Openings(
    private val apps: Apps,
    private val settings: SettingsStore,
    private val desk: () -> Desk,
    private val scope: CoroutineScope,
) {
    private val opener = Opener(apps) { settings.state.value.openers }
    private val now = MutableStateFlow<Asked?>(null)
    val asked: StateFlow<Asked?> = now.asStateFlow()

    /** [asks]: the person wants to choose the app. [type] is what the person says that it is. */
    fun open(
        context: Context,
        file: File,
        asks: Boolean = false,
        type: String? = null,
        /** Where it stands in the open archive. */
        way: String? = null,
    ) {
        now.value = null
        scope.launch {
            when (val step = withContext(Dispatchers.IO) { opener.stepFor(file, asks, type) }) {
                is Step.Start -> if (!context.show(file, step.type, step.app)) open(context, file, true, type)
                is Step.Ask -> now.value = Asked(file.name, file, step.type, step.apps, chosen = chosenFor(file.name))
                is Step.Unknown -> now.value = Asked(file.name, file, hasNoApp = step.hasNoApp)
                Step.Text -> write(context, file, way, type)
                Step.Pdf -> read(context, file, type)
                Step.Archive -> desk().showFound(file)
            }
        }
    }

    /** Here, and with another app only when it is no text. */
    fun write(
        context: Context,
        file: File,
        way: String? = null,
        type: String? = null,
    ) = desk().writing.open(file, way) { open(context, file, asks = true, type) }

    /** Here, and with another app only when this phone cannot show it. */
    fun read(
        context: Context,
        file: File,
        type: String? = null,
    ) = desk().reading.open(file) { open(context, file, asks = true, type) }

    /** In Settings, for all files with this [ending]. */
    fun change(ending: String) {
        val name = "a.$ending"
        scope.launch {
            val type = typeByName(name) ?: return@launch
            val all = withContext(Dispatchers.IO) { apps.all(type) }
            if (all.isNotEmpty()) now.value = Asked(name, null, type, all, chosen = chosenFor(name))
        }
    }

    fun choose(
        context: Context,
        asked: Asked,
        app: OpenerApp,
        isAlways: Boolean,
    ) {
        now.value = null
        val ending = endingOf(asked.name)
        if (ending != null && isAlways) settings.change { it.copy(openers = it.openers + (ending to app.name)) }
        // The tick was taken away
        if (ending != null && !isAlways && asked.chosen != null) forget(ending)
        if (asked.file == null || asked.type == null) return
        if (!context.show(asked.file, asked.type, app.name)) desk().say(Notice.NoApp)
    }

    fun other(asked: Asked) {
        now.value = asked.copy(apps = emptyList())
    }

    fun forget(ending: String) = settings.change { it.copy(openers = it.openers - ending) }

    fun leave() {
        now.value = null
    }

    fun remembered(all: Map<String, String>) = all.map { (ending, name) -> Remembered(ending, apps.find(name)) }

    private fun chosenFor(name: String) = endingOf(name)?.let { settings.state.value.openers[it] }
}

/** The question with which app, and a file that comes out of an archive to be opened. */
@Composable
internal fun OpenPart(
    desk: Desk,
    state: DeskState,
) {
    val context = LocalContext.current
    val app = context.applicationContext as CleanFolderApp
    val openings = app.openings
    val asked by openings.asked.collectAsStateWithLifecycle()
    LaunchedEffect(state.view) {
        val view = state.view ?: return@LaunchedEffect
        desk.viewing.seen()
        val isOurs = !view.asks && app.isOurs(view.file)
        when {
            isOurs && Kind.of(view.file.name).canBeShown -> desk.showing.openAlone(view.file)
            isOurs && Kind.of(view.file.name) == Kind.PDF -> openings.read(context, view.file)
            isOurs -> openings.write(context, view.file, view.way)
            else -> openings.open(context, view.file, view.asks, way = view.way)
        }
    }
    asked?.let { now ->
        val actions =
            OpenActions(
                { app, isAlways -> openings.choose(context, now, app, isAlways) },
                { type -> now.file?.let { openings.open(context, it, type = type) } },
                { openings.other(now) },
                openings::leave,
            )
        OpenSheet(now, actions)
    }
    state.taking?.let { TakingDialog(it, desk.viewing::stop) }
}

/** Most files are out at once. Only a longer way is worth a window. */
@Composable
private fun TakingDialog(
    taking: Coming,
    onStop: () -> Unit,
) {
    val isLong by produceState(false, taking.name) {
        delay(Motion.PATIENCE_MILLIS)
        value = true
    }
    if (isLong) Taking(taking, onStop)
}

@Composable
internal fun Taking(
    taking: Coming,
    onStop: () -> Unit,
) = Ask(
    R.drawable.ic_extract,
    short(taking.name),
    {},
    { QuietButton(stringResource(R.string.stop), onStop) },
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
        Text(stringResource(R.string.taking_out))
        SmoothBar(taking.part ?: 0f)
    }
}
