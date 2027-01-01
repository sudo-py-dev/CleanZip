package com.cleanfolder.app.engine

import java.io.File
import java.io.IOException

/** Which text a draft belongs to. [stamp] is of the file, or of the archive around it: another one is another text. */
class Origin(
    val place: String,
    val stamp: Stamp,
) {
    override fun toString() = "${place.replace('\n', ' ')} ${stamp.length} ${stamp.time}"
}

/** What was written and not saved. It lies in the private [home], so it is there again after the app was closed. */
class Drafts(
    private val home: File,
    private val now: () -> Long = System::currentTimeMillis,
) {
    @Synchronized
    fun keep(
        origin: Origin,
        text: String,
    ) {
        try {
            home.mkdirs()
            val new = home.resolve("new")
            new.writeText("$origin\n$text")
            new.renameTo(placeOf(origin))
        } catch (_: IOException) {
            // The phone is full. What is written is still on the page
        }
    }

    /** Null when there is none, or when the text is another one by now. */
    @Synchronized
    fun find(origin: Origin): String? =
        try {
            val all = placeOf(origin).takeIf { it.isFile }?.readText()
            all?.removePrefix("$origin\n")?.takeIf { it != all }
        } catch (_: IOException) {
            null
        }

    @Synchronized
    fun drop(origin: Origin) {
        placeOf(origin).delete()
    }

    /** Nobody comes back for these. */
    @Synchronized
    fun clean() =
        home
            .listFiles()
            .orEmpty()
            .filter { now() - it.lastModified() > MONTH }
            .forEach { it.delete() }

    private fun placeOf(origin: Origin) = home.resolve("${origin.place.hashCode()}-${origin.place.length}")

    private companion object {
        const val MONTH = 30 * 24 * 60 * 60 * 1_000L
    }
}
