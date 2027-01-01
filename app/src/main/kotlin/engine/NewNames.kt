package com.cleanfolder.app.engine

import java.io.File
import java.time.Instant
import java.time.ZoneId

/** What stands behind the name that all of them share. */
enum class Numbering { PLAIN, PADDED, DATE }

/** [problem] says why [to] cannot be. */
data class NewName(
    val from: File,
    val to: File,
    val problem: Problem? = null,
)

/** The oldest is number 1. Each keeps its ending. With an empty [bare] all of them stay as they are. */
fun newNames(
    files: List<File>,
    bare: String,
    numbering: Numbering,
    zone: ZoneId = ZoneId.systemDefault(),
): List<NewName> {
    val sorted = files.map { it to it.lastModified() }.sortedWith(compareBy({ it.second }, { it.first.name }))
    if (bare.isBlank()) return sorted.map { (file) -> NewName(file, file) }
    val old = files.map { it.key }.toSet()
    val digits = maxOf(2, files.size.toString().length)
    val used = HashSet<String>()
    return sorted.mapIndexed { at, (file, time) ->
        val number =
            when (numbering) {
                Numbering.PLAIN -> "${at + 1}"
                Numbering.PADDED -> "${at + 1}".padStart(digits, '0')
                Numbering.DATE ->
                    Instant
                        .ofEpochMilli(time)
                        .atZone(zone)
                        .toLocalDate()
                        .toString()
            }
        val start = "${bare.trim()} $number"
        // Two of one day
        val name =
            generateSequence(1) { it + 1 }
                .map { if (it == 1) start + file.ending else "$start ($it)${file.ending}" }
                .first { it.lowercase() !in used }
        used += name.lowercase()
        val to = file.resolveSibling(name)
        val problem =
            when {
                SafeName.of(name) != name -> Problem.BadName()
                to.exists() && to.key !in old -> Problem.NameTaken()
                else -> null
            }
        NewName(file, to, problem)
    }
}

/** A phone does not tell big and small letters apart in a name. */
private val File.key get() = path.lowercase()

/**
 * All of them, or none: when one cannot be renamed, the ones before it get their old names back. Every name on the way
 * can be read too, so nothing is hidden when the phone turns off in the middle. Throws a [Problem].
 */
fun renameAll(names: List<NewName>) {
    names.firstNotNullOfOrNull { it.problem }?.let { throw it }
    val done = ArrayList<Pair<File, File>>()

    fun move(
        from: File,
        to: File,
    ) {
        val isOwn = from.key == to.key // only a letter becomes big or small
        val isGood = (isOwn || !to.exists()) && from.renameTo(to)
        if (isGood) {
            done += from to to
        } else {
            done.asReversed().forEach { (old, new) -> new.renameTo(old) }
            throw Problem.CannotWrite()
        }
    }
    // The one in the way goes first. Where they stand in a circle, one steps aside
    val waiting = names.filter { it.from != it.to }.map { it.from to it.to }.toMutableList()
    while (waiting.isNotEmpty()) {
        val old = waiting.map { it.first.key }.toSet()
        val next = waiting.indexOfFirst { (from, to) -> to.key == from.key || to.key !in old }
        if (next >= 0) {
            waiting.removeAt(next).let { (from, to) -> move(from, to) }
        } else {
            val (from, to) = waiting.first()
            val aside = SafeName.free(to)
            move(from, aside)
            waiting[0] = aside to to
        }
    }
}
