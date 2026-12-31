package com.cleanzip.app.files

import java.io.File

/** A line in the list. [amount] is the size of a file, or how many things are in a folder. Null: not known. */
data class Item(
    val file: File,
    val kind: Kind,
    val amount: Long?,
    /** When it was changed last. */
    val time: Long = 0,
) {
    val isFolder get() = kind == Kind.FOLDER || kind == Kind.PHONE || kind == Kind.CARD
}

/** The storages of this phone, and what is in their folders. */
class Folders(
    /** A folder that holds only an archive from another app. */
    val isGuest: (File?) -> Boolean = { false },
    private val look: () -> Look = { Look() },
    /** Where the app begins. Null, or a folder that is gone: at [start]. */
    private val first: () -> File? = { null },
    /** The inner storage first, then memory cards. */
    val storages: () -> List<File>,
) {
    /** Null in front of all storages, when there is more than one. */
    fun parentOf(folder: File): File? =
        if (folder in
            storages()
        ) {
            null
        } else if (isGuest(folder)) {
            start()
        } else {
            folder.parentFile
        }

    /** From one storage to the list of all, too, when there are more. */
    fun canGoUp(folder: File?) = folder != null && (parentOf(folder) != null || storages().size > 1)

    fun start(): File? {
        val main = storages().firstOrNull() ?: return null
        return main.resolve("Download").takeIf { it.isDirectory } ?: main
    }

    /** What the app shows first. */
    fun home(): File? = first()?.takeIf { it.isDirectory } ?: start()

    /** Where the files of [archive] go. One from another app has nothing beside it. */
    fun besides(archive: File): File? = archive.parentFile?.let { if (isGuest(it)) start() else it }

    /** The inner storage has a number for a name, so a screen gives it another one. */
    fun storageOf(folder: File) = storages().firstOrNull { folder == it || folder.path.startsWith("${it.path}/") }

    fun isMain(storage: File) = storage == storages().firstOrNull()

    /** Null when the folder is gone or closed. Without [folder] the storages. */
    fun list(folder: File?): List<Item>? {
        if (folder == null) return storages().map { Item(it, if (isMain(it)) Kind.PHONE else Kind.CARD, null) }
        val files = folder.listFiles() ?: return null
        val shown = look()
        if (isGuest(folder)) return files.map { Item(it, Kind.ARCHIVE, it.length()) } // whatever its name says
        return files
            .filter { shown.shows(it.name) }
            .map { file ->
                val time = file.lastModified()
                if (file.isDirectory) {
                    Item(file, Kind.FOLDER, null, time)
                } else {
                    Item(file, Kind.of(file), file.length(), time)
                }
            }.sortedWith(shown.order)
    }

    /** Takes a moment in a big folder, so the list is shown without it first. */
    fun counted(items: List<Item>) =
        items.map { item ->
            if (item.kind == Kind.OTHER) return@map item.copy(kind = Kind.within(item.file))
            if (item.kind != Kind.FOLDER) return@map item
            item.copy(
                amount =
                    item.file
                        .list()
                        ?.count(look()::shows)
                        ?.toLong(),
            )
        }
}

/** Part 2 comes before part 10, as people count. */
object Natural : Comparator<String> {
    private val pieces = Regex("\\d+|\\D+")

    override fun compare(
        a: String,
        b: String,
    ): Int {
        val one = pieces.findAll(a.lowercase()).map { it.value }.toList()
        val two = pieces.findAll(b.lowercase()).map { it.value }.toList()
        val order = one.zip(two).firstNotNullOfOrNull { (x, y) -> piece(x, y).takeIf { it != 0 } }
        return order ?: (one.size - two.size).takeIf { it != 0 } ?: a.compareTo(b)
    }

    private fun piece(
        a: String,
        b: String,
    ): Int {
        if (!a.first().isDigit() || !b.first().isDigit()) return a.compareTo(b)
        val one = a.trimStart('0')
        val two = b.trimStart('0')
        return (one.length - two.length).takeIf { it != 0 } ?: one.compareTo(two)
    }
}
