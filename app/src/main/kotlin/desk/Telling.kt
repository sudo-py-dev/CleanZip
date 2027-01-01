package com.cleanfolder.app.desk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** How a job ended. Green where it was made, when the person is still there. Who does something else is not disturbed. */
internal fun MutableStateFlow<DeskState>.tell(job: Job) =
    update { state ->
        val isHere = state.opened == null && state.picked == null && state.folder == job.file.parentFile
        val made = job.ending?.made.orEmpty()
        val isNew = isHere && made.isNotEmpty()
        val notice =
            when (val ending = job.ending) {
                is Ending.Failed ->
                    Notice.Failed(
                        ending.problem,
                        (job.archive ?: job.file).name.takeUnless { job.isSecret },
                    )
                is Ending.Stopped -> Notice.Stopped(ending.files)
                is Ending.Done -> ending.note
                null -> null
            }
        state.copy(
            notice = notice ?: state.notice,
            fresh =
                if (isNew) {
                    Fresh(
                        made,
                        if (job.isCarrying) made.first() else job.beside,
                        job.kind == JobKind.EXTRACT,
                    )
                } else {
                    state.fresh
                },
        )
    }
