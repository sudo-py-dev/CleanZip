package com.cleanfolder.app

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.access.tryToOpen
import com.cleanfolder.app.update.Release
import com.cleanfolder.app.update.UpdateActions
import com.cleanfolder.app.update.UpdateInstaller
import com.cleanfolder.app.update.UpdateJob
import com.cleanfolder.app.update.UpdateRows
import com.cleanfolder.app.update.UpdateSheet
import com.cleanfolder.app.update.Updates
import com.cleanfolder.app.update.download

/** A question over the first screen, only when a new version is there. */
@Composable
fun UpdateNotice(onLink: (String) -> Unit) {
    val updates = rememberUpdates()
    val state by updates.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(updates) {
        updates.lookIfDue()
        UpdateJob.schedule(context, updates)
        UpdateJob.seen(context)
        onPauseOrDispose {}
    }
    state.newer?.let { Update(it, state.isOn && !state.isHidden, onLink, updates::later, updates::ignore) }
}

@Composable
fun UpdateSettings(onLink: (String) -> Unit) {
    val updates = rememberUpdates()
    val state by updates.state.collectAsStateWithLifecycle()
    var isOpen by rememberSaveable { mutableStateOf(false) } // why: Compose keeps in here
    val context = LocalContext.current
    val turn = { isOn: Boolean ->
        updates.turn(isOn)
        UpdateJob.schedule(context, updates)
    }
    UpdateRows(state, turn, updates::look) { isOpen = true }
    state.newer?.let { newer ->
        Update(newer, isOpen, onLink, { isOpen = false }) {
            isOpen = false
            updates.ignore()
        }
    }
}

/** The sheet, connected with Android: its switch for installing, and its question. */
@Composable
private fun Update(
    release: Release,
    isOpen: Boolean,
    onLink: (String) -> Unit,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
) {
    val context = LocalContext.current
    val installer = remember(context) { UpdateInstaller.of(context) }
    val getting by installer.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(installer, release) {
        installer.resume(release)
        onPauseOrDispose {}
    }
    if (!isOpen && getting == null) return
    UpdateSheet(
        release,
        getting,
        UpdateActions(
            onUpdate = { installer.start(release) },
            onAllow = {
                val page = "package:${context.packageName}".toUri()
                val hasPage = context.tryToOpen(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, page))
                if (!hasPage) installer.fail()
            },
            onStop = installer::stop,
            onQuestion = installer::showQuestion,
            onBrowser = {
                installer.stop()
                onLater()
                onLink(release.download)
            },
            onLater = onLater,
            onIgnore = onIgnore,
        ),
    )
}

@Composable
private fun rememberUpdates(): Updates {
    val context = LocalContext.current
    return remember(context) { Updates.of(context) }
}
