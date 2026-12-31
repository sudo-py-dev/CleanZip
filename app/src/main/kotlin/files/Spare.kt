package com.cleanzip.app.files

import java.io.File
import java.nio.file.Path

/** What can go. */
enum class Spare {
    /** APK files of apps that are on the phone already. */
    INSTALLERS,
    LEFTOVERS,

    /** These two only a person can decide, one by one. */
    DOWNLOADS,
    OLD,
    ;

    val isSafe get() = this == INSTALLERS || this == LEFTOVERS
}

/** Finds it on the way through all folders of a [storage]. */
internal class SpareFinder(
    private val storage: File,
    private val now: Long,
) {
    /** One folder on the way down. [hasFiles]: something is in it or below it. */
    private class Step(
        val folder: File,
        val time: Long,
        val before: Int,
    ) {
        var hasFiles = false // why: it is known at the end of the folder
        var size = 0L // why: it counts
    }

    private val found = Spare.entries.associateWith { ArrayList<Item>() }
    private val way = ArrayDeque<Step>()
    private val download = storage.resolve(DOWNLOAD).toPath()
    private val closed = storage.resolve(ANDROID).toPath()

    fun enter(
        folder: Path,
        time: Long,
    ) = way.addLast(Step(folder.toFile(), time, found.getValue(Spare.LEFTOVERS).size))

    /** Something that is no file for people, or that nobody may look into. */
    fun touch() {
        way.lastOrNull()?.hasFiles = true
    }

    fun file(item: Item) {
        val folder = way.lastOrNull() ?: return
        folder.hasFiles = true
        val size = item.amount ?: 0
        folder.size += size
        if (folder.folder.name == PREVIEWS) return
        val path = item.file.toPath()
        if (path.startsWith(closed)) return
        val age = now - item.time
        val ending =
            item.file.name
                .substringAfterLast('.', "")
                .lowercase()
        when {
            ending in broken && age > DAY -> found.getValue(Spare.LEFTOVERS) += item
            path.startsWith(download) && age > SEASON -> found.getValue(Spare.DOWNLOADS) += item
            size >= WORTH && age > YEAR && item.time > 0 -> found.getValue(Spare.OLD) += item
        }
        if (ending == "apk") found.getValue(Spare.INSTALLERS) += item
    }

    /** Of folders in an empty folder only the outer one is told. */
    fun leave() {
        val step = way.removeLastOrNull() ?: return
        val above = way.lastOrNull() ?: return
        if (step.hasFiles) above.hasFiles = true
        val leftovers = found.getValue(Spare.LEFTOVERS)
        val item = Item(step.folder, Kind.FOLDER, step.size, step.time)
        when {
            step.folder.toPath().startsWith(closed) -> Unit
            step.folder.name == PREVIEWS && step.size > 0 -> leftovers += item
            !step.hasFiles && now - step.time > DAY && !step.folder.isUsual() -> {
                while (leftovers.size > step.before) leftovers.removeLast()
                leftovers += item
            }
            !step.hasFiles -> above.hasFiles = true // this one stays, so the outer one is not empty
        }
    }

    private fun File.isUsual() = parentFile == storage && name.lowercase() in usual

    /** The biggest first. */
    fun all(): Map<Spare, List<Item>> =
        found.mapValues { (_, items) -> items.sortedByDescending { it.amount }.take(MOST) }

    companion object {
        /** Android makes them again when it needs them. */
        const val PREVIEWS = ".thumbnails"
        private const val DOWNLOAD = "Download"
        private const val ANDROID = "Android"
        private const val DAY = 24 * 60 * 60 * 1_000L
        private const val SEASON = 90 * DAY
        private const val YEAR = 365 * DAY
        private const val WORTH = 10_000_000L
        private const val MOST = 200

        private val broken = setOf("crdownload", "opdownload", "part", "partial", "tmp")

        /** Android has these on every phone. */
        private val usual =
            (
                "alarms android audiobooks dcim documents download movies music notifications pictures podcasts " +
                    "recordings ringtones .cleanfolder"
            ).split(' ').toSet()
    }
}

/** It is still what it was when it was counted: the same file, or a folder without one. */
internal fun Item.isAsCounted() =
    when {
        !isFolder -> file.length() == amount && file.lastModified() == time
        file.name == SpareFinder.PREVIEWS -> file.isDirectory
        else -> file.isDirectory && file.walk().all { it.isDirectory }
    }
