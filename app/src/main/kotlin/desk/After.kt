package com.cleanzip.app.desk

import kotlinx.coroutines.flow.MutableStateFlow

/** What the screens show when a job is over. */
internal class After(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val opening: Opening,
    private val visiting: Visiting,
    private val shelf: Shelf,
    private val showMade: (Job) -> Unit,
) {
    fun ended(job: Job) {
        val archive = job.archive
        val isInFront = archive != null && now.value.opened?.item == archive
        val ending = job.ending
        if (ending is Ending.Done && archive != null) opening.fits(archive)
        when {
            // It is told right here, and the next try is a job of its own. The archive stays open for it
            ending is Ending.Failed && isInFront -> {
                jobs.forget(job.id)
                opening.failed(archive, ending.problem)
            }
            // Nothing new is beside it, so it stays open. Perhaps other files are in it now
            job.kind == JobKind.TEST || job.kind == JobKind.CHANGE -> {
                if (isInFront && job.kind == JobKind.CHANGE) opening.look(archive)
                now.tell(job)
            }
            else -> {
                // Who has walked on or does something else is not taken away from it
                val isHere = now.value.run { folder == job.file.parentFile && opened == null && picked == null }
                val shows = job.showsFiles && ending is Ending.Done && (isInFront || isHere)
                if (isInFront) opening.close()
                if ((isInFront && visiting.isOut(job)) || shows) {
                    showMade(job) // for a lent archive always, because it is not beside them
                } else {
                    now.tell(job)
                    visiting.leave()
                }
            }
        }
        if (archive != null) opening.letGo(archive)
        shelf.read(now.value.folder)
    }
}
