package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Texts
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Opens a text to read and to write, and saves it when the person says so. */
class Writing internal constructor(
    private val desk: MutableStateFlow<DeskState>,
    changing: Changing,
    texts: Texts,
    viewed: Viewed,
    folders: Folders,
    private val drafts: Drafts,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    /** Another size stands in the list now. */
    private val onSaved: () -> Unit,
) {
    private val saver = Saver(texts, viewed, folders, changing, io)
    private val look = FirstLook(texts, drafts, folders) { desk.value.opened }
    private val now = MutableStateFlow<Written?>(null)
    val state: StateFlow<Written?> = now.asStateFlow()
    private var reading: Job? = null // why: another file makes the last one useless
    private var keeping: Job? = null // why: the next letter comes before the last one is kept

    /** The person pressed Save in the question before leaving. */
    private var isLeaving = false // why: saving can take a while, or need another answer

    /** [way] is where it stands in the open archive. [isFixed]: only to read. [onNoText]: this app cannot show it, but another one may. */
    fun open(
        file: File,
        way: String? = null,
        isFixed: Boolean = false,
        onNoText: () -> Unit = {},
    ) {
        reading?.cancel()
        isLeaving = false
        desk.update { it.copy(notice = null) }
        reading =
            scope.launch {
                try {
                    val (written, isRestored) = withContext(io) { look.read(file, way, isFixed) }
                    now.value = written
                    if (isRestored) say(Notice.Restored)
                } catch (problem: Problem) {
                    say(Notice.Failed(problem))
                    if (problem !is Problem.CannotRead) onNoText()
                } catch (_: OutOfMemoryError) {
                    say(Notice.Failed(Problem.TooLong())) // why: this phone has less memory than others
                    onNoText()
                }
            }
    }

    /** Something has changed the script. */
    fun touched() {
        now.update { it?.copy(pulse = it.pulse + 1) }
        if (desk.value.notice != null) desk.update { it.copy(notice = null) }
        keeping?.cancel()
        keeping =
            scope.launch {
                delay(KEEP_MILLIS)
                keep()
            }
    }

    /** What is not saved goes to a safe place. The app can end at any time. */
    fun keep() {
        keeping?.cancel()
        val written = now.value ?: return
        val origin = written.goal.origin
        val text = written.script.text.takeIf { written.isChanged }
        scope.launch(io) { if (text == null) drafts.drop(origin) else drafts.keep(origin, text) }
    }

    fun turn() = now.update { it?.copy(isReading = !it.isReading) }

    fun save() {
        val written = idle() ?: return
        val goal = written.goal
        when {
            goal is Goal.InArchive -> doubt(if (goal.canSave) Doubt.ARCHIVE else Doubt.COPY)
            else -> save(isForced = false, isWide = false)
        }
    }

    /** The person says yes to what the question is about. */
    fun go() {
        when (now.value?.doubt) {
            Doubt.LEAVING -> {
                isLeaving = true
                doubt(null)
                save()
            }
            Doubt.CHANGED -> save(isForced = true, isWide = false)
            Doubt.LETTERS -> save(isForced = true, isWide = true)
            Doubt.ARCHIVE -> save(isForced = false, isWide = false)
            Doubt.COPY -> copy()
            null -> Unit
        }
    }

    private fun save(
        isForced: Boolean,
        isWide: Boolean,
    ) = work { written, text -> saver.save(written, text, isForced, isWide) }

    /** Beside the file, or beside the archive. */
    fun copy() = work { written, text -> saver.copy(written, text).also { say(Notice.SavedAs(it.goal.name)) } }

    /** One at a time. Whatever goes wrong, what was written stays on the page. */
    private fun work(how: suspend (Written, String) -> Written?) {
        val written = idle() ?: return
        val text = if (written.paper.canWrite) written.script.text else written.paper.text
        now.value = written.copy(isSaving = true, doubt = null)
        desk.update { it.copy(notice = null) }
        scope.launch {
            try {
                val next = how(written, text)
                if (next == null) failed() else saved(written, next, text)
            } catch (_: Problem.Changed) {
                failed(Doubt.CHANGED)
            } catch (_: Problem.OtherLetters) {
                failed(Doubt.LETTERS)
            } catch (problem: Problem) {
                failed()
                say(Notice.Failed(problem))
            }
        }
    }

    private fun failed(doubt: Doubt? = null) {
        if (doubt == null) isLeaving = false
        now.update { it?.copy(isSaving = false, doubt = doubt) }
    }

    private fun saved(
        before: Written,
        next: Written,
        text: String,
    ) {
        before.script.saved(text)
        scope.launch(io) { drafts.drop(before.goal.origin) }
        // More can be written since then
        now.update {
            it?.copy(file = next.file, goal = next.goal, paper = next.paper, isSaving = false, pulse = it.pulse + 1)
        }
        if (isLeaving && now.value?.isChanged == false) leave() else isLeaving = false
        onSaved()
    }

    /** When something is not saved the person is asked first. */
    fun back() {
        val written = idle() ?: return
        if (written.isChanged) doubt(Doubt.LEAVING) else leave()
    }

    /** What was written is given up. */
    fun giveUp() {
        keeping?.cancel()
        now.value?.let { scope.launch(io) { drafts.drop(it.goal.origin) } }
        now.value = null
    }

    /** What is not saved comes back the next time. */
    fun leave() {
        reading?.cancel()
        if (now.value?.isChanged == true) keep()
        now.value = null
    }

    fun stay() {
        isLeaving = false
        doubt(null)
    }

    private fun idle() = now.value?.takeIf { !it.isSaving }

    private fun doubt(doubt: Doubt?) = now.update { it?.copy(doubt = doubt) }

    private fun say(notice: Notice) = desk.update { it.copy(notice = notice) }

    private companion object {
        const val KEEP_MILLIS = 800L
    }
}
