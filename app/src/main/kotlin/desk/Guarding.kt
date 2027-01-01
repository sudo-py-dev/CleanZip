package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.RescueCode
import com.cleanfolder.app.engine.Safe
import com.cleanfolder.app.engine.SafeKey
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.passwords.Finger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.crypto.Cipher

/** What a person does with the safe folder. The key is only in here, and only until the person leaves. */
class Guarding internal constructor(
    private val now: MutableStateFlow<DeskState>,
    jobs: Jobs,
    private val safe: Safe,
    private val finger: Finger,
    private val viewed: Viewed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    onEnd: (Job) -> Unit,
    /** Nothing that came out of it stays on the screen. */
    private val closeViews: () -> Unit,
) {
    private val shown = MutableStateFlow(Guarded())
    val state: StateFlow<Guarded> = shown.asStateFlow()
    private var key: SafeKey? = null // why: null is the lock itself

    /** Brings files out of it, or deletes them. */
    val working =
        SafeWork(now, shown, jobs, safe, { key }) { job ->
            onEnd(job)
            key?.let { scope.launch { read(it) } }
        }

    /** Goes through its folders, and looks into its files. */
    val walking = Walking(now, shown, safe, viewed, scope, io) { key }

    /** It came out of here, and only this app may see it. */
    fun owns(file: File) = viewed.isSecret(file)

    fun look() {
        scope.launch {
            val isMade = withContext(io) { safe.isMade }
            shown.update {
                it.copy(isMade = isMade, hasFinger = isMade && finger.isOn, canHaveFinger = finger.isReady)
            }
        }
    }

    fun make(password: String) = tryKey { safe.lock.make(password) }

    fun unlock(password: String) = tryKey { safe.lock.open(password) }

    /** The old password is forgotten, so a new one comes with it. */
    fun rescue(
        code: String,
        password: String,
    ) = tryKey { safe.lock.openWithCode(code)?.also { safe.lock.changePassword(it, password) } }

    /** Android has seen the finger. */
    fun unlock(cipher: Cipher) =
        tryKey {
            finger.open(cipher)?.takeIf { safe.lock.fits(it) }.also { if (it == null) finger.forget() }
        }

    private fun tryKey(work: () -> SafeKey?) {
        if (shown.value.isBusy || key != null) return
        now.update { it.copy(notice = null) }
        shown.update { it.copy(isBusy = true, isWrong = false) }
        scope.launch {
            try {
                val (new, hasCode) = withContext(io) { work() to safe.lock.hasCode }
                // Locked meanwhile: then it stays so
                if (!shown.value.isBusy) return@launch
                key = new
                val code = if (new != null && !hasCode) RescueCode.new() else null
                shown.update { it.copy(isMade = safe.isMade, isWrong = new == null, code = code) }
                if (new != null) opened(new)
            } catch (problem: Problem) {
                say(Notice.Failed(problem))
            }
            shown.update { it.copy(isBusy = false, hasFinger = finger.isOn) }
        }
    }

    private suspend fun opened(key: SafeKey) {
        val kept = withContext(io) { safe.all(key) }
        if (this.key !== key) return
        shown.update { it.copy(kept = kept) }
        val waiting = shown.value.waiting
        if (waiting.isNotEmpty()) put(waiting)
    }

    fun clearWrong() = shown.update { it.copy(isWrong = false) }

    /** The person has the code on paper. Before that it does not count, and another one comes the next time. */
    fun codeWritten() {
        val code = shown.value.code ?: return
        change({ safe.lock.keepCode(it, code) }) { it.copy(code = null) }
    }

    /** The old one opens it until the new one is written down. */
    fun newCode() = shown.update { it.copy(code = RescueCode.new(), hadCode = true) }

    fun keepOldCode() = shown.update { it.copy(code = null) }

    fun changePassword(password: String) =
        change({ safe.lock.changePassword(it, password) }) { it.also { say(Notice.LockChanged) } }

    private fun change(
        work: (SafeKey) -> Unit,
        then: (Guarded) -> Guarded,
    ) {
        val key = key ?: return
        scope.launch {
            try {
                withContext(io) { work(key) }
                shown.update(then)
            } catch (problem: Problem) {
                say(Notice.Failed(problem))
            }
        }
    }

    /** For Android to ask for the finger with. Null: only the password opens it. */
    fun forFinger(isNew: Boolean): Cipher? {
        val cipher = if (isNew) finger.toClose() else finger.toOpen()
        if (cipher == null) dropFinger()
        return cipher
    }

    fun keepFinger(cipher: Cipher) {
        key?.let { finger.keep(it, cipher) }
        shown.update { it.copy(hasFinger = finger.isOn) }
    }

    fun dropFinger() {
        finger.forget()
        shown.update { it.copy(hasFinger = false) }
    }

    /** The person leaves it, and nothing waits for it any more. */
    fun leave() {
        lock()
        shown.update { it.copy(waiting = emptyList()) }
    }

    /** The app is not in front any more. */
    fun lock() {
        key = null
        walking.stop()
        if (shown.value.isOpen) closeViews()
        shown.update {
            Guarded(it.isMade, waiting = it.waiting, hasFinger = it.hasFinger, canHaveFinger = it.canHaveFinger)
        }
        scope.launch(io) { viewed.forgetSecrets() }
    }

    /** From now on files are chosen for it. */
    fun choose() = now.update { it.rested().copy(picked = emptySet(), isHiding = true) }

    /** At once, or as soon as it is open. */
    fun put(files: List<File>) {
        if (shown.value.isMade == null) look()
        now.update { it.copy(picked = null, isHiding = false) }
        val key = key
        if (key == null || files.isEmpty()) return shown.update { it.copy(waiting = files) }
        shown.update { it.copy(waiting = emptyList()) }
        working.put(files, key)
    }

    private suspend fun read(key: SafeKey) {
        val kept = withContext(io) { safe.all(key) }
        if (this.key !== key) return
        shown.update { old ->
            val ways = kept.mapTo(HashSet()) { it.way }
            // The folder that is open can be empty now
            val way =
                generateSequence(old.way) { it.substringBeforeLast('/', "") }
                    .first { way -> way.isEmpty() || ways.any { it.startsWith("$way/") } }
            old.copy(kept = kept, chosen = old.chosen intersect ways, way = way)
        }
    }

    private fun say(notice: Notice) = now.update { it.copy(notice = notice) }
}
