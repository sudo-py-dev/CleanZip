package com.cleanzip.app.desk

import com.cleanzip.app.files.Fill
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Stuffing
import com.cleanzip.app.files.Twins
import com.cleanzip.app.files.fillOf
import com.cleanzip.app.files.twinsOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.Job as Coroutine

/** A line that opens: one kind of file, or one of the two searches for waste. */
sealed interface FillLine {
    data class Of(
        val kind: Stuffing,
    ) : FillLine

    data object Huge : FillLine

    data object Doubles : FillLine
}

/** What the page shows of one storage. */
data class Filled(
    val fill: Fill,
    /** All that there are, to change between them. */
    val storages: List<File>,
    val open: FillLine? = null,
    val chosen: Set<File> = emptySet(),
    /** Null: nobody looked for them yet. */
    val twins: List<Twins>? = null,
    /** How far the look for them is. */
    val part: Float? = null,
) {
    /** What the open line holds. */
    val items: List<Item>
        get() =
            when (open) {
                null -> emptyList()
                is FillLine.Of -> fill.biggest[open.kind].orEmpty()
                FillLine.Huge -> fill.huge
                FillLine.Doubles -> twins.orEmpty().flatMap { it.items }
            }
    val ticked get() = items.filter { it.file in chosen }
}

/** Shows what a storage is full of, and makes room on it. */
class Filling internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val picking: Picking,
    private val folders: Folders,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    private val shown = MutableStateFlow<Filled?>(null)
    val state: StateFlow<Filled?> = shown.asStateFlow()
    private var counting: Coroutine? = null // why: a newer count makes the one before useless
    private var comparing: Coroutine? = null // why: the same

    /** Who comes back sees the last count at once, and it is counted again behind it. */
    fun open() {
        now.update { it.rested() }
        if (shown.value != null) again() else folders.storages().firstOrNull()?.let(::show)
    }

    /** From the start, as the first time. */
    fun show(storage: File) {
        comparing?.cancel()
        shown.value = Filled(Fill(storage, space = null), folders.storages())
        count(storage) { fill -> shown.update { it?.copy(fill = fill) } }
    }

    private fun again() {
        val storage = shown.value?.fill?.storage ?: return
        scope.launch(io) { shown.update { it?.present() } }
        count(storage) {}
    }

    private fun Filled.present(): Filled {
        val there = twins?.map { all -> Twins(all.items.filter { it.file.exists() }) }?.filter { it.items.size > 1 }
        return copy(
            fill = fill.present(),
            twins = there,
            chosen = chosen.filterTo(HashSet()) { it.exists() },
        )
    }

    private fun count(
        storage: File,
        onStep: (Fill) -> Unit,
    ) {
        counting?.cancel()
        counting =
            scope.launch(io) {
                val fill = fillOf(storage, { !isActive }) { if (isActive) onStep(it) } ?: return@launch
                shown.update { if (isActive && it?.fill?.storage == storage) it.copy(fill = fill) else it }
            }
    }

    fun leave() {
        counting?.cancel()
        comparing?.cancel()
        shown.value = null
    }

    /** One is open at a time. What was ticked in another one is forgotten, so nothing unseen is deleted. */
    fun turn(line: FillLine) {
        now.update { it.rested() }
        shown.update { it?.copy(open = line.takeIf { new -> new != it.open }, chosen = emptySet()) }
        val filled = shown.value ?: return
        if (filled.open == FillLine.Doubles && filled.twins == null && filled.part == null) compare(filled.fill)
    }

    private fun compare(fill: Fill) {
        shown.update { it?.copy(part = 0f) }
        comparing =
            scope.launch(io) {
                val twins =
                    twinsOf(fill.alike, { !isActive }) { part ->
                        if (isActive) shown.update { it?.copy(part = part) }
                    } ?: return@launch
                shown.update { if (isActive) it?.copy(twins = twins, part = null) else it }
            }
    }

    fun chooseNone() = shown.update { it?.copy(chosen = emptySet()) }

    /** Of the same files one always stays. */
    fun tick(file: File) {
        now.update { it.rested() }
        shown.update { filled ->
            if (filled == null) return@update null
            val chosen = if (file in filled.chosen) filled.chosen - file else filled.chosen + file
            val isLast =
                filled.open == FillLine.Doubles &&
                    filled.twins.orEmpty().any { twins -> twins.items.all { it.file in chosen } }
            if (isLast) filled else filled.copy(chosen = chosen)
        }
    }

    /** All but the oldest of each. */
    fun tickDoubles() =
        shown.update { filled ->
            val rest =
                filled
                    ?.twins
                    .orEmpty()
                    .flatMap { it.items.drop(1) }
                    .mapTo(HashSet()) { it.file }
            filled?.copy(chosen = if (filled.chosen == rest) emptySet() else rest)
        }

    /** It asks if they go into the bin, or for good. */
    fun delete() {
        val filled = shown.value ?: return
        val items = filled.ticked.filter { filled.open != FillLine.Doubles || filled.isStillDouble(it) }
        if (items.isEmpty()) return again()
        picking.delete(items, canBeForGood = true, onEnd = ::again) { shown.update { it?.copy(chosen = emptySet()) } }
    }

    /** It could have been changed since it was compared, or the one that stays could be gone. */
    private fun Filled.isStillDouble(item: Item): Boolean {
        val twins = twins.orEmpty().find { item in it.items } ?: return false
        return item.isAsCounted && twins.items.any { it.file !in chosen && it.isAsCounted }
    }

    private val Item.isAsCounted get() = file.length() == amount && file.lastModified() == time
}
