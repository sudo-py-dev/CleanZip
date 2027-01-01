package com.cleanzip.app.desk

import com.cleanzip.app.files.Fill
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Installed
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Spare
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

/** Shows what a storage is full of, and makes room on it. */
class Filling internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val picking: Picking,
    private val folders: Folders,
    private val installed: Installed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    private val shown = MutableStateFlow<Filled?>(null)
    val state: StateFlow<Filled?> = shown.asStateFlow()
    private var counting: Coroutine? = null // why: a newer count makes the one before useless
    private var comparing: Coroutine? = null // why: the same
    private var last: Filled? = null // why: the page is full at once when it is opened again

    /** Who comes back sees the last count at once, and it is counted again behind it. */
    fun open(isCleaning: Boolean = false) {
        now.update { it.rested() }
        if (shown.value == null) shown.value = last?.takeIf { it.storages == folders.storages() }
        if (shown.value == null) {
            shown.value =
                folders
                    .storages()
                    .firstOrNull()
                    ?.let(::empty)
                    ?.copy(isCleaning = isCleaning)
            return again(isNew = true)
        }
        shown.update { if (it?.isCleaning == isCleaning) it else it?.copy(open = null, isCleaning = isCleaning) }
        again()
    }

    private fun empty(storage: File) = Filled(Fill(storage, space = null), folders.storages())

    /** From the start, as the first time. */
    fun show(storage: File) {
        comparing?.cancel()
        shown.update { empty(storage).copy(isCleaning = it?.isCleaning == true) }
        again(isNew = true)
    }

    /** Something is different now: files were deleted, or the person allowed to see the apps. */
    fun again(isNew: Boolean = false) {
        val storage = shown.value?.fill?.storage ?: return
        if (isNew) return count(storage) { fill -> shown.update { it?.copy(fill = fill) } }
        scope.launch(io) { shown.update { it?.present() } }
        count(storage) {}
    }

    /** The main screen counted the phone, so these pages begin with that. */
    internal fun keep(fill: Fill): Filled {
        val before = last?.present() ?: Filled(fill, folders.storages())
        return before
            .copy(fill = fill.withoutNeeded(), storages = folders.storages(), apps = installed.sizes())
            .also { last = it }
    }

    private fun count(
        storage: File,
        onStep: (Fill) -> Unit,
    ) {
        counting?.cancel()
        counting =
            scope.launch(io) {
                val fill = fillOf(storage, { !isActive }) { if (isActive) onStep(it) } ?: return@launch
                val apps = if (storage == folders.storages().firstOrNull()) installed.sizes() else null
                val sure = fill.withoutNeeded()
                shown.update { if (isActive && it?.fill?.storage == storage) it.copy(fill = sure, apps = apps) else it }
                if (isActive) shown.value?.let(::compareIfOpen)
            }
    }

    /** An installer stays when its app is not on the phone, or is older there. The others are in no second list. */
    private fun Fill.withoutNeeded(): Fill {
        val apks = spare[Spare.INSTALLERS].orEmpty().filter { installed.has(it.file) }
        val rest = spare.mapValues { (_, items) -> items - apks.toSet() }
        return copy(spare = rest + (Spare.INSTALLERS to apks))
    }

    fun leave() {
        counting?.cancel()
        comparing?.cancel()
        val whole = shown.value?.takeIf { it.fill.isDone && it.isPhone }
        if (whole != null) last = whole.copy(open = null, chosen = emptySet(), part = null, isCleaning = false)
        shown.value = null
    }

    /** One is open at a time. What was ticked in another one is forgotten, so nothing unseen is deleted. */
    fun turn(line: FillLine) {
        now.update { it.rested() }
        shown.update { it?.copy(open = line.takeIf { new -> new != it.open }, chosen = emptySet()) }
    }

    private fun compareIfOpen(filled: Filled) {
        if (!filled.isCleaning || filled.part != null) return
        // What was compared before is not read once more
        if (filled.twins == null || filled.unknown.isNotEmpty()) compare(filled.unknown)
    }

    private fun compare(alike: List<List<Item>>) {
        shown.update { it?.copy(part = 0f) }
        comparing =
            scope.launch(io) {
                val new =
                    twinsOf(alike, { !isActive }) { part ->
                        if (isActive) shown.update { it?.copy(part = part) }
                    } ?: return@launch
                shown.update { if (isActive) it?.with(new, alike.flatten().toSet()) else it }
            }
    }

    private fun Filled.with(
        new: List<Twins>,
        items: Set<Item>,
    ): Filled {
        val old = twins.orEmpty().filter { same -> same.items.none { it in items } }
        return copy(twins = (old + new).sortedByDescending { it.waste }, compared = compared + items, part = null)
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

    /** All that can go of the open line. A second touch takes the ticks away. */
    fun tickAll() =
        shown.update { filled ->
            val all = filled?.spare.orEmpty().mapTo(HashSet()) { it.file }
            filled?.copy(chosen = if (filled.chosen == all) emptySet() else all)
        }

    /** It asks if they go into the bin, or for good. */
    fun delete() {
        val filled = shown.value ?: return
        val items = filled.ticked.filter { filled.canGo(it) }
        if (items.isEmpty()) return again()
        // The question can stand there for long, so it is looked at once more when the person says yes
        picking.delete(items, canBeForGood = true, isSure = { filled.canGo(it) }, onEnd = ::again) {
            shown.update { it?.copy(chosen = emptySet()) }
        }
    }
}
