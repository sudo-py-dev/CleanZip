package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Progress
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.inside.Node
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** A file that is out of its archive, and waits to be opened. */
class View(
    val file: File,
    /** The person wants to say with which app. */
    val asks: Boolean,
    /** Where it stands in the archive. */
    val way: String,
)

/** Opens one file of the open archive without extracting the archive. */
class Viewing internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val opening: Opening,
    private val viewed: Viewed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onArchive: (File) -> Unit,
) {
    private var taking: Job? = null // why: another file makes the last one useless

    fun open(
        node: Node,
        asks: Boolean = false,
    ) {
        val opened = now.value.opened ?: return
        val contents = opened.inside?.contents ?: return
        val entry = contents.files.find { it.index == node.files.singleOrNull() } ?: return
        val password = opening.password
        stop()
        opening.again = { open(node, asks) }
        now.update { it.copy(taking = Coming(node.name, 0f), notice = null, fresh = null) }
        taking =
            scope.launch {
                val work = this
                val progress =
                    object : Progress {
                        override val isStopped get() = !work.isActive

                        override fun onProgress(
                            part: Float,
                            reached: Int,
                        ) {
                            if (work.isActive) now.update { it.copy(taking = it.taking?.copy(part = part)) }
                        }
                    }
                val result = withContext(io) { runCatching { viewed.take(contents, entry, password, progress) } }
                // Stopped, and perhaps the next one is on its way already
                if (!isActive) return@launch
                now.update { it.copy(taking = null) }
                val problem = result.exceptionOrNull()
                if (problem != null) opening.failed(opened.item, problem as? Problem ?: Problem.CannotRead(node.name))
                val file = result.getOrNull() ?: return@launch
                opening.fits(opened.item)
                if (Kind.within(file) == Kind.ARCHIVE && !asks) return@launch onArchive(file)
                now.update { it.copy(view = View(file, asks, entry.way)) }
            }
    }

    /** It was opened. */
    fun seen() = now.update { it.copy(view = null) }

    fun stop() {
        taking?.cancel()
        now.update { it.copy(taking = null) }
    }
}
