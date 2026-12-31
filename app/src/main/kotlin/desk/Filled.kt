package com.cleanzip.app.desk

import com.cleanzip.app.files.AppUse
import com.cleanzip.app.files.Fill
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Spare
import com.cleanzip.app.files.Stuffing
import com.cleanzip.app.files.Twins
import com.cleanzip.app.files.isAsCounted
import java.io.File

/** A line that opens. */
sealed interface FillLine {
    /** It stands in [Free], which is open as long as this one is. */
    sealed interface InFree : FillLine

    /** One kind of file. */
    data class Of(
        val kind: Stuffing,
    ) : FillLine

    data object Huge : FillLine

    data object Apps : FillLine

    /** What can go: more lines are in it. */
    data object Free : FillLine

    data object Doubles : InFree

    data class Can(
        val spare: Spare,
    ) : InFree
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
    /** Null: the person did not allow to see it. */
    val apps: List<AppUse>? = null,
) {
    /** The apps are on the phone, not on a card. */
    val isPhone get() = fill.storage == storages.firstOrNull()
    val isFreeing get() = open == FillLine.Free || open is FillLine.InFree

    /** Null: not known. */
    val cache get() = apps?.sumOf { it.cache }?.takeIf { isPhone }

    /** What the open line holds. */
    val items get() = itemsOf(open)
    val ticked get() = items.filter { it.file in chosen }

    fun itemsOf(line: FillLine?): List<Item> =
        when (line) {
            null, FillLine.Free, FillLine.Apps -> emptyList()
            is FillLine.Of -> fill.biggest[line.kind].orEmpty()
            is FillLine.Can -> fill.spare[line.spare].orEmpty()
            FillLine.Huge -> fill.huge
            FillLine.Doubles -> twins.orEmpty().flatMap { it.items }
        }

    /** What can go without a second thought. Each file is counted once. */
    val free: Long
        get() {
            val spare = Spare.entries.filter { it.isSafe }.flatMap { fill.spare[it].orEmpty() }
            val all = (spare + twins.orEmpty().flatMap { it.items.drop(1) }).distinctBy { it.file }
            return all.sumOf { it.amount ?: 0 } + fill.bin + (cache ?: 0)
        }

    /** What can go of the open line. Of double files the oldest stays. */
    internal val spare: List<Item>
        get() = if (open == FillLine.Doubles) twins.orEmpty().flatMap { it.items.drop(1) } else items

    /** It could have been changed since it was counted, or the same file that stays could be gone. */
    internal fun canGo(item: Item): Boolean {
        if (open !is FillLine.InFree) return true
        val stays = { twins: Twins -> twins.items.any { it.file !in chosen && it.isAsCounted() } }
        return item.isAsCounted() && (open != FillLine.Doubles || twins.orEmpty().any { item in it.items && stays(it) })
    }
}
