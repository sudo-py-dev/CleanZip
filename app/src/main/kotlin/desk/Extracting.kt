package com.cleanzip.app.desk

import com.cleanzip.app.engine.Answer
import com.cleanzip.app.engine.Outcome
import com.cleanzip.app.engine.Problem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/** Takes the files out of the open archive, and tells how it ended. */
internal class Extracting(
    private val now: MutableStateFlow<DeskState>,
    private val worker: Worker,
    private val scope: CoroutineScope,
    private val onProblem: (File, Problem) -> Unit,
    private val onEnd: (isDone: Boolean) -> Unit,
) {
    /** The new folder. It is kept here, because a question can come between. */
    var into: File? = null // why: each archive has another one

    /** False when nothing began. */
    fun begin(
        password: String?,
        isHugeFine: Boolean,
    ): Boolean {
        val opened = now.value.opened ?: return false
        val inside = opened.inside ?: return false
        val folder = into ?: return false
        if (opened.work != null) return false
        val plan = Plan(inside.contents, opened.chosen, folder, password)
        if (plan.isHuge && !isHugeFine) {
            now.ask(Question.Huge(plan.size))
            return false
        }
        now.update { it.copy(notice = null) }
        now.change(opened.item) { it.copy(work = Work(plan.size)) }
        scope.launch {
            try {
                val outcome =
                    worker.extract(
                        plan,
                        ::askName,
                    ) { work -> now.change(opened.item) { it.copy(work = work) } }
                ended(opened.item, outcome)
            } catch (problem: Problem) {
                gaveUp(opened.item, problem)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                gaveUp(opened.item, Problem.Unreadable())
            }
        }
        return true
    }

    private fun gaveUp(
        file: File,
        problem: Problem,
    ) {
        now.change(file) { it.copy(work = null) }
        onProblem(file, problem)
        onEnd(false)
    }

    private fun askName(
        name: String,
        answer: (Answer) -> Unit,
    ) = now.ask(
        Question.SameName(name) { given ->
            now.update { it.copy(question = null) }
            answer(given)
        },
    )

    private fun ended(
        archive: File,
        outcome: Outcome,
    ) {
        val fresh = Fresh(outcome.folder, archive, outcome.files).takeIf { it.folder.isDirectory }
        val notice =
            when {
                outcome.isStopped -> Notice.Stopped(outcome.files)
                outcome.broken.isNotEmpty() || outcome.refused.isNotEmpty() ->
                    Notice.Partly(outcome.broken.size, outcome.refused.size)
                else -> null
            }
        onEnd(true)
        now.update { it.copy(notice = notice, fresh = fresh) }
    }
}
