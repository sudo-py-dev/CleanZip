package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Names
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.inside.Node
import com.cleanzip.app.inside.Tree
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * What a person does with folders and archives. It lives as long as the app, so work goes on when the screen turns or
 * closes. Every function is called on the main thread.
 */
class Desk(
    private val folders: Folders,
    private val archives: Archives,
    private val worker: Worker,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    private val now = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = now.asStateFlow()

    private var opening: Job? = null // why: the same for an archive
    private var password: String? = null // why: it is asked once for as long as the archive is open

    private val shelf = Shelf(folders, now, scope, io, ::go)
    private val extracting = Extracting(now, worker, scope, ::failed, ::ended)

    private val isWorking get() = now.value.opened?.work != null

    /** Where storage access was just given, or when the person comes back to the app. */
    fun refresh() = if (now.value.folder == null) go(folders.start()) else shelf.read(now.value.folder)

    fun go(folder: File?) {
        now.update { it.copy(folder = folder, items = null, notice = null, fresh = null) }
        if (!isWorking) close()
        shelf.read(folder)
    }

    /** False when there is nothing to go back from, and Android may close the screen. */
    fun back(): Boolean {
        val state = now.value
        if (state.opened != null && !isWorking) return true.also { close() }
        val folder = state.folder?.takeIf(folders::canGoUp) ?: return false
        go(folders.parentOf(folder))
        return true
    }

    /** False when it is a file for another app. */
    fun tap(item: Item): Boolean {
        now.update { it.copy(notice = null, fresh = null) }
        when {
            item.isFolder -> go(item.file)
            now.value.opened?.item == item.file -> if (!isWorking) close()
            item.kind != Kind.ARCHIVE -> return false
            isWorking -> now.update { it.copy(notice = Notice.Busy) }
            else -> open(item.file)
        }
        return true
    }

    fun say(notice: Notice) = now.update { it.copy(notice = notice) }

    private fun open(file: File) {
        close()
        now.update { it.copy(opened = Opened(file)) }
        look(file)
    }

    private fun look(file: File) {
        opening =
            scope.launch {
                try {
                    val inside = withContext(io) { inside(file) }
                    now.change(file) { it.copy(inside = inside) }
                    worker.pictures(inside, password) { shot ->
                        now.change(file) { it.copy(pictures = it.pictures + shot) }
                    }
                } catch (problem: Problem) {
                    failed(file, problem)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed(file, Problem.Unreadable()) // whatever a strange file does, the app goes on
                }
            }
    }

    private fun inside(file: File): Inside {
        val contents = archives.open(Names.firstPart(file), password)
        val root = Tree.of(contents)
        return Inside(contents, root, Tree.startOf(root))
    }

    private fun failed(
        file: File,
        problem: Problem,
    ) {
        if (now.value.opened?.item != file) return
        when (problem) {
            is Problem.NeedsPassword -> now.ask(Question.Password(wasWrong = false))
            is Problem.WrongPassword -> now.ask(Question.Password(wasWrong = true))
            else -> {
                if (now.value.opened?.inside == null) close()
                say(Notice.Failed(problem))
            }
        }
    }

    /** The person typed it. It is tried at once. */
    fun unlock(typed: String) {
        password = typed
        val opened = now.value.opened ?: return
        now.update { it.copy(question = null) }
        if (opened.inside == null) look(opened.item) else begin(isHugeFine = true)
    }

    /** No password, no huge archive: back to the list. */
    fun leaveQuestion() {
        now.update { it.copy(question = null) }
        if (now.value.opened?.inside == null) close()
    }

    /** All files of [node] at once, or none of them. */
    fun choose(node: Node) {
        val opened = now.value.opened ?: return
        if (opened.work != null) return
        val files = node.files.toSet()
        val chosen = if (opened.chosen.containsAll(files)) opened.chosen - files else opened.chosen + files
        now.change(opened.item) { it.copy(chosen = chosen) }
    }

    /** Into [place], or beside the archive. */
    fun extract(place: File? = null) {
        val item = now.value.opened?.item ?: return
        extracting.into = (place ?: item.parentFile ?: return).resolve(Names.folderFor(item.name))
        begin(isHugeFine = false)
    }

    fun extractHuge() {
        now.update { it.copy(question = null) }
        begin(isHugeFine = true)
    }

    private fun begin(isHugeFine: Boolean) {
        if (extracting.begin(password, isHugeFine)) opening?.cancel()
    }

    /** Some files can be there also when it gave up, and then the archive stays open for the next try. */
    private fun ended(isDone: Boolean) {
        if (isDone) close()
        shelf.read(now.value.folder)
    }

    fun stop() {
        worker.stop()
        now.update { if (it.question is Question.SameName) it.copy(question = null) else it }
    }

    private fun close() {
        opening?.cancel()
        password = null
        extracting.into = null
        val file =
            now.value.opened
                ?.inside
                ?.contents
                ?.file
        now.update { it.copy(opened = null, question = null) }
        if (file != null) scope.launch(io) { archives.forget(file) }
    }
}
