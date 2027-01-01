package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Benchmark
import com.cleanfolder.app.engine.Eyes
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Speed
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as Coroutine

/** What the screen of the benchmark shows. */
data class Measured(
    val isRunning: Boolean = false,
    /** How fast each moment was, in bytes a second: first compressing, then extracting. */
    val rays: List<Long> = emptyList(),
    /** Null until it has ended well. */
    val speed: Speed? = null,
    /** The run before this one, or null. */
    val last: Speed? = null,
    val hasFailed: Boolean = false,
)

/** The result of the last run, which stays on this phone. */
interface LastSpeed {
    var speed: Speed? // why: it is the store itself
}

/** For who does not want to keep it. */
internal object Forgotten : LastSpeed {
    override var speed: Speed? // why: the store asks for it
        get() = null
        set(_) = Unit
}

/** How fast this phone is. */
class Benchmarking internal constructor(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val kept: LastSpeed,
    private val measure: (Eyes) -> Speed? = { Benchmark().run(it) },
) {
    private val now = MutableStateFlow(Measured())
    val state: StateFlow<Measured> = now.asStateFlow()

    private var measuring: Coroutine? = null // why: there is only one at a time

    /** The screen was opened: it begins with what was measured last. */
    fun open() = now.update { if (it.isRunning) it else Measured(last = kept.speed) }

    fun start() {
        if (measuring?.isActive == true) return
        now.update { Measured(isRunning = true, last = kept.speed) }
        measuring =
            scope.launch(io) {
                val work = this
                val eyes =
                    object : Eyes {
                        override val isStopped get() = !work.isActive

                        override fun onRay(speed: Long) =
                            now.update { if (work.isActive) it.copy(rays = it.rays + speed) else it }
                    }
                val speed =
                    try {
                        measure(eyes)
                    } catch (_: Problem) {
                        null
                    }
                if (!isActive) return@launch
                now.update { it.copy(isRunning = false, speed = speed, hasFailed = speed == null) }
                if (speed != null) kept.speed = speed
            }
    }

    fun stop() {
        measuring?.cancel()
        now.update { it.copy(isRunning = false) }
    }
}
