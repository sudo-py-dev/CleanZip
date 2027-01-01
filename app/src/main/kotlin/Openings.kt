package com.cleanfolder.app

import android.content.Context
import androidx.compose.material3.Text
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.opening.Apps
import com.cleanfolder.app.opening.Asked
import com.cleanfolder.app.opening.Opener
import com.cleanfolder.app.opening.OpenerApp
import com.cleanfolder.app.opening.Remembered
import com.cleanfolder.app.opening.Step
import com.cleanfolder.app.opening.endingOf
import com.cleanfolder.app.opening.typeByName
import com.cleanfolder.app.settings.SettingsStore
import com.cleanfolder.app.ui.Ask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
                Step.Office -> study(context, file)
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

    /** Here, and with another app only when nobody can read it here. */
    fun study(
        context: Context,
        file: File,
    ) = desk().studying.open(file) { open(context, file, asks = true) }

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
