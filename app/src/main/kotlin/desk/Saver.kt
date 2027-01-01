package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Origin
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Stamp
import com.cleanfolder.app.engine.Texts
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Brings a text to where it belongs. Each function throws a Problem, and gives the page as it is then. */
internal class Saver(
    private val texts: Texts,
    private val viewed: Viewed,
    private val folders: Folders,
    private val changing: Changing,
    private val io: CoroutineDispatcher,
) {
    /** Null: it is not in the archive, and the person knows it already. */
    suspend fun save(
        written: Written,
        text: String,
        isForced: Boolean,
        isWide: Boolean,
    ): Written? =
        when (val goal = written.goal) {
            is Goal.OnPhone -> {
                val paper = withContext(io) { texts.write(goal.file, text, written.paper, isForced, isWide) }
                written.copy(paper = paper, goal = Goal.OnPhone(goal.file, Origin(goal.file.path, paper.stamp)))
            }
            is Goal.InArchive -> put(written, text, goal)
        }

    private suspend fun put(
        written: Written,
        text: String,
        goal: Goal.InArchive,
    ): Written? {
        val (file, paper) = withContext(io) { texts.writeNew(viewed.placeFor(goal.name), text, written.paper) }
        val isIn = suspendCoroutine { done -> changing.put(goal.archive, file, goal.folder, done::resume) }
        if (!isIn) return null
        val origin = Origin(goal.origin.place, Stamp(goal.archive))
        return written.copy(file = file, paper = paper, goal = Goal.InArchive(goal.archive, goal.way, true, origin))
    }

    /** Beside the file, or beside the archive. From then on the copy is the open one. */
    suspend fun copy(
        written: Written,
        text: String,
    ): Written {
        val beside =
            when (val goal = written.goal) {
                is Goal.OnPhone -> goal.file
                is Goal.InArchive -> (folders.besides(goal.archive) ?: throw Problem.CannotWrite()).resolve(goal.name)
            }
        val (file, paper) = withContext(io) { texts.writeNew(beside, text, written.paper) }
        return written.copy(file = file, paper = paper, goal = Goal.OnPhone(file, Origin(file.path, paper.stamp)))
    }
}
