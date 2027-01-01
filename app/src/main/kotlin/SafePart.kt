package com.cleanfolder.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanfolder.app.crash.Place
import com.cleanfolder.app.desk.Desk
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Guarded
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.passwords.rememberFinger
import com.cleanfolder.app.safe.CodeScreen
import com.cleanfolder.app.safe.LockActions
import com.cleanfolder.app.safe.LockScreen
import com.cleanfolder.app.safe.NewPasswordScreen
import com.cleanfolder.app.safe.SafeActions
import com.cleanfolder.app.safe.SafeScreen
import com.cleanfolder.app.ui.Stage

/** The safe folder: made, locked, or open. */
@Composable
internal fun SafePart(
    desk: Desk,
    state: DeskState,
    track: Track,
    askForNotes: () -> Unit,
) {
    val guarding = desk.guarding
    val start = (LocalContext.current.applicationContext as CleanFolderApp).folders::start
    val safe by guarding.state.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf<SafeStep?>(null) } // why: Compose keeps it in here
    SideEffect { Place.screen = "safe" }
    // The finger can be new or gone
    LifecycleResumeEffect(Unit) {
        guarding.look()
        onPauseOrDispose {}
    }
    LaunchedEffect(safe.isOpen) { step = null }
    val leave = { if (!guarding.walking.back()) track.back() }
    val keepFinger = rememberFinger(stringResource(R.string.finger_on), guarding::keepFinger)
    val turnOn: () -> Unit = { guarding.forFinger(isNew = true)?.let(keepFinger) }
    val code = safe.code
    val close = { step = null }
    val page = listOf(safe.isMade, safe.isOpen, code, step, safe.way)
    val depth = if (safe.isOpen) safe.way.split('/').count { it.isNotEmpty() } else -1
    Stage(page, depth) {
        when {
            safe.isMade == null -> BackHandler(onBack = track::back)
            safe.isMade == false ->
                NewPassword(
                    R.string.safe_folder,
                    R.string.safe_about,
                    safe,
                    state.notice,
                    desk,
                    track::back,
                ) { _, new ->
                    guarding.make(new)
                }
            !safe.isOpen && step == SafeStep.FORGOTTEN ->
                NewPassword(
                    R.string.forgot_password,
                    R.string.forgot_password_about,
                    safe,
                    state.notice,
                    desk,
                    close,
                    isForgotten = true,
                    onDone = guarding::rescue,
                )
            !safe.isOpen -> Locked(desk, safe, state.notice, track::back) { step = SafeStep.FORGOTTEN }
            code != null -> {
                // The first one has to be written down, or the next time begins with another one
                val back = if (safe.hadCode) guarding::keepOldCode else track::back
                BackHandler(onBack = back)
                CodeScreen(code, {
                    guarding.codeWritten()
                    if (!safe.hadCode && safe.canHaveFinger && !safe.hasFinger) turnOn()
                }, back)
            }
            step == SafeStep.PASSWORD ->
                NewPassword(
                    R.string.change_password,
                    R.string.change_about,
                    safe,
                    state.notice,
                    desk,
                    close,
                ) { _, new ->
                    guarding.changePassword(new)
                    close()
                }
            else -> {
                BackHandler(onBack = leave)
                val actions =
                    SafeActions(
                        onAdd = {
                            guarding.choose()
                            desk.go(start())
                            track.toFolders(null)
                        },
                        onOpen = { if (it.isFolder) guarding.walking.enter(it.way) else desk.look(it) },
                        onTurn = guarding.walking::turn,
                        onTurnAll = guarding.walking::turnAll,
                        onTakeOut = { guarding.working.takeOut().also { askForNotes() } },
                        onDelete = guarding.working::delete,
                        onPassword = { step = SafeStep.PASSWORD },
                        onCode = guarding::newCode,
                        onFinger = { if (safe.hasFinger) guarding.dropFinger() else turnOn() },
                        onBack = leave,
                    )
                SafeScreen(safe, state.notice, actions, nextJob(desk, state, track))
            }
        }
    }
    safe.taking?.let { TakingDialog(it, guarding.walking::stop) }
}

private enum class SafeStep { FORGOTTEN, PASSWORD }

/** The question for the finger comes by itself, once. */
@Composable
private fun Locked(
    desk: Desk,
    safe: Guarded,
    notice: Notice?,
    onBack: () -> Unit,
    onForgotten: () -> Unit,
) {
    val guarding = desk.guarding
    val ask = rememberFinger(stringResource(R.string.open_safe)) { guarding.unlock(it) }
    val touch: () -> Unit = { guarding.forFinger(isNew = false)?.let(ask) }
    // Not at each resume: some phones pause the app for the question itself, and it would never end
    LifecycleStartEffect(safe.hasFinger) {
        if (safe.hasFinger && !safe.isBusy) touch()
        onStopOrDispose {}
    }
    BackHandler(onBack = onBack)
    LockScreen(safe, notice, LockActions(guarding::unlock, touch, onForgotten, guarding::clearWrong, onBack))
}

@Composable
private fun NewPassword(
    title: Int,
    about: Int,
    safe: Guarded,
    notice: Notice?,
    desk: Desk,
    onBack: () -> Unit,
    isForgotten: Boolean = false,
    onDone: (String, String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val clear = desk.guarding::clearWrong
    NewPasswordScreen(
        stringResource(title),
        stringResource(about),
        safe,
        notice,
        isForgotten,
        clear,
        onDone,
        onBack,
    )
}
