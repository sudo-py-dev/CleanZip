package com.cleanzip.app.desk

import android.graphics.Bitmap
import com.cleanzip.app.engine.Answer
import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.files.Item
import com.cleanzip.app.inside.Node
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Everything that the screens show. */
data class DeskState(
    /** Null: in front of all storages. */
    val folder: File? = null,
    /** Null while it is read for the first time. */
    val items: List<Item>? = null,
    val opened: Opened? = null,
    val question: Question? = null,
    val notice: Notice? = null,
    /** What was made last. It is shown until the next touch. */
    val fresh: Fresh? = null,
)

/** The new [folder], and the archive that it came out of. */
class Fresh(
    val folder: File,
    val archive: File,
    val files: Int,
)

/** The archive that is open in the list. */
data class Opened(
    /** The line that was tapped. The archive can start in another part. */
    val item: File,
    /** Null while it is read. */
    val inside: Inside? = null,
    val pictures: List<Shot> = emptyList(),
    /** The numbers of the chosen files. None: everything. */
    val chosen: Set<Int> = emptySet(),
    val work: Work? = null,
)

class Inside(
    val contents: Contents,
    val root: Node,
    /** Where a person starts to look. */
    val start: Node,
)

/** A small picture of the file with this number. */
class Shot(
    val index: Int,
    val picture: Bitmap,
)

data class Work(
    val size: Long,
    val part: Float = 0f,
    /** The number of the file it is at. */
    val reached: Int = 0,
    val secondsLeft: Int? = null,
)

sealed interface Question {
    class Password(
        val wasWrong: Boolean,
    ) : Question

    class SameName(
        val name: String,
        val answer: (Answer) -> Unit,
    ) : Question

    /** A small archive that becomes huge can fill the phone on purpose. */
    class Huge(
        val size: Long,
    ) : Question
}

/** One line for the person, until the next touch. */
sealed interface Notice {
    class Failed(
        val problem: Problem,
    ) : Notice

    /** It is out, but not all of it. */
    class Partly(
        val broken: Int,
        val refused: Int,
    ) : Notice

    class Stopped(
        val files: Int,
    ) : Notice

    data object Busy : Notice

    data object NoApp : Notice

    data object WrongPlace : Notice
}

internal fun MutableStateFlow<DeskState>.change(
    file: File,
    how: (Opened) -> Opened,
) = update { state ->
    val opened = state.opened
    if (opened?.item == file) state.copy(opened = how(opened)) else state
}

internal fun MutableStateFlow<DeskState>.ask(question: Question) = update { it.copy(question = question) }
