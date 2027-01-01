package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Safe
import com.cleanfolder.app.engine.SafeKey
import com.cleanfolder.app.engine.Viewed
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Job as Coroutine

/** Goes through the folders of the safe folder, chooses in them, and looks into one file. */
class Walking internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val shown: MutableStateFlow<Guarded>,
    private val safe: Safe,
    private val viewed: Viewed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val key: () -> SafeKey?,
) {
    private var taking: Coroutine? = null // why: another file makes the last one useless

    fun enter(way: String) {
        rest()
        shown.update { it.copy(way = way) }
    }

    /** False when there is nothing to go back from inside of it. */
    fun back(): Boolean {
        rest()
        val guarded = shown.value
        when {
            guarded.chosen.isNotEmpty() -> chooseNone()
            guarded.way.isNotEmpty() -> enter(guarded.way.substringBeforeLast('/', ""))
            else -> return false
        }
        return true
    }

    fun chooseNone() = shown.update { it.copy(chosen = emptySet()) }

    /** A folder with all that is in it. */
    fun turn(line: SafeLine) {
        rest()
        val ways = line.all.map { it.way }.toSet()
        shown.update { it.copy(chosen = if (it.chosen.containsAll(ways)) it.chosen - ways else it.chosen + ways) }
    }

    /** All that is in the open folder, or none when all is chosen already. */
    fun turnAll() {
        rest()
        shown.update { old ->
            val all =
                old.lines
                    .flatMap { it.all }
                    .map { it.way }
                    .toSet()
            old.copy(chosen = if (old.chosen.containsAll(all)) emptySet() else all)
        }
    }

    /** It comes into a private place, and [onReady] shows it. That place is empty again when the folder is locked. */
    fun view(
        line: SafeLine,
        onReady: (File) -> Unit,
    ) {
        val kept = line.all.singleOrNull() ?: return
        val key = key() ?: return
        stop()
        rest()
        shown.update { it.copy(taking = Coming(kept.name, 0f)) }
        taking =
            scope.launch {
                val work = this
                val place =
                    withContext(io) {
                        viewed.forgetSecrets()
                        var came = 0L // why: it counts while the bytes come
                        try {
                            viewed.placeForSecret(kept.name).takeIf { place ->
                                safe.open(kept, key, place) { count ->
                                    came += count
                                    val part = if (kept.size > 0) came.toFloat() / kept.size else 1f
                                    if (work.isActive) shown.update { it.copy(taking = it.taking?.copy(part = part)) }
                                    work.isActive
                                }
                            }
                        } catch (_: IOException) {
                            null
                        }
                    }
                if (!isActive) return@launch
                shown.update { it.copy(taking = null) }
                if (place != null) return@launch onReady(place)
                now.update { it.copy(notice = Notice.Failed(Problem.CannotRead(kept.name))) }
            }
    }

    fun stop() {
        taking?.cancel()
        shown.update { it.copy(taking = null) }
    }

    private fun rest() = now.update { it.copy(notice = null) }
}
