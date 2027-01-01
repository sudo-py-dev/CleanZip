package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Names
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.inside.Tree
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Opens an archive in the list, asks for its password, and closes it again. */
internal class Opening(
    private val now: MutableStateFlow<DeskState>,
    private val archives: Archives,
    private val borrowed: Borrowed,
    private val jobs: Jobs,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onFailed: () -> Unit,
    private val onFits: (File, String) -> Unit,
    private val onOpened: (File) -> Unit,
) {
    private var looking: Job? = null // why: another archive makes the last look useless

    /** It is asked once for as long as the archive is open. */
    var password: String? = null

    /** The person wants to keep the password of this archive, once it is known to be right. */
    private var keeping: Pair<File, String>? = null // why: the archive can be closed before that is known

    /** What to do once the password is typed. */
    var again: () -> Unit = {} // why: each work has another way to begin

    fun open(
        file: File,
        known: String? = null,
    ) {
        close()
        password = known
        now.update { it.copy(opened = Opened(file)).with(jobs.all.value) }
        onOpened(file)
        look(file)
    }

    /** Also when it has changed. What was read before is shown until then. */
    fun look(file: File) {
        rest()
        looking =
            scope.launch {
                try {
                    val inside = withContext(io) { inside(file) }
                    if (password != null) fits(file)
                    now.change(file) { opened ->
                        // What was chosen has other numbers after a change
                        val chosen = opened.chosen.takeIf { opened.work != null }.orEmpty()
                        opened.copy(inside = inside, chosen = chosen)
                    }
                    archives.pictures(inside, password, io) { shot ->
                        now.change(file) { it.copy(pictures = it.pictures + shot) }
                    }
                } catch (problem: Problem) {
                    failed(file, problem)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed(file, Problem.Unreadable()) // whatever a strange file does, the app goes on
                } catch (_: OutOfMemoryError) {
                    failed(file, Problem.TooMany()) // why: this phone has less memory than others
                }
            }
    }

    private fun inside(file: File): Inside {
        val contents = archives.open(Names.firstPart(file), password)
        val root = Tree.of(contents)
        return Inside(contents, root, Tree.startOf(root))
    }

    /** The question is answered. An archive that is not open yet opens, and any other work begins again. */
    fun goOn(opened: Opened) = if (opened.inside == null) look(opened.item) else again()

    /** It may become as big as it wants. */
    fun allow() {
        val opened = now.value.opened ?: return
        archives.allow(Names.firstPart(opened.item))
        goOn(opened)
    }

    fun failed(
        file: File,
        problem: Problem,
    ) {
        if (now.value.opened?.item != file) return
        keeping = null
        when (problem) {
            is Problem.NeedsPassword -> now.ask(Question.Password(wasWrong = false))
            is Problem.TooHuge -> now.ask(Question.Huge(problem.size))
            is Problem.WrongPassword -> now.ask(Question.Password(wasWrong = true))
            else -> {
                if (now.value.opened?.inside == null) close()
                now.update { it.copy(notice = Notice.Failed(problem)) }
                onFailed()
            }
        }
    }

    fun keep(
        archive: File,
        password: String,
    ) {
        keeping = archive to password
    }

    /** Some work with this archive was done, so its password is right. */
    fun fits(archive: File) {
        val (file, right) = keeping ?: return
        if (file != archive) return
        keeping = null
        onFits(file, right)
    }

    /** No more photos, because the files themselves come now. */
    fun rest() {
        looking?.cancel()
    }

    fun close() {
        rest()
        password = null
        val opened = now.value.opened ?: return
        now.update { it.copy(opened = null, asked = null) }
        letGo(opened.item)
    }

    /** What was unpacked only to read it, once neither a person nor a job needs it. */
    fun letGo(archive: File) {
        val isNeeded = now.value.opened?.item == archive || jobs.all.value.any { it.needs(archive) }
        if (isNeeded) return
        scope.launch(io) {
            archives.forget(Names.firstPart(archive))
            borrowed.forget(archive)
        }
    }
}
