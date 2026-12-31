package com.cleanzip.app.desk

import com.cleanzip.app.engine.Problem
import com.cleanzip.app.engine.Progress
import com.cleanzip.app.engine.Speed
import com.cleanzip.app.engine.SpeedTest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as Coroutine

/** [part] is null while it does not measure. [speed] is of the last time. */
data class Measured(
    val part: Float? = null,
    val speed: Speed? = null,
    val hasFailed: Boolean = false,
)

/** How fast this phone is. */
class Speeding internal constructor(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val measure: (Progress) -> Speed? = { SpeedTest().run(it) },
) {
    private val now = MutableStateFlow(Measured())
    val state: StateFlow<Measured> = now.asStateFlow()

    private var measuring: Coroutine? = null // why: there is only one at a time

    fun start() {
        if (measuring?.isActive == true) return
        now.update { Measured(part = 0f) }
        measuring =
            scope.launch(io) {
                val work = this
                val progress =
                    object : Progress {
                        override val isStopped get() = !work.isActive

                        override fun onProgress(
                            part: Float,
                            reached: Int,
                        ) = now.update { if (work.isActive) it.copy(part = part) else it }
                    }
                val speed =
                    try {
                        measure(progress)
                    } catch (_: Problem) {
                        null
                    }
                if (isActive) now.update { Measured(speed = speed, hasFailed = speed == null) }
            }
    }

    fun stop() {
        measuring?.cancel()
        now.update { it.copy(part = null) }
    }
}
