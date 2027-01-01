package com.cleanfolder.app.engine

import java.io.File
import java.nio.file.Files

/** How deleting ended. [left] could not be deleted. */
class Removed(
    val files: Int,
    val left: List<String>,
    val isStopped: Boolean,
)

/** Deletes files and folders of the phone, with all that is in them. There is no way back. */
class Remover {
    fun remove(
        chosen: List<File>,
        progress: Progress,
    ): Removed {
        val all = chosen.flatMap(::below)
        val left = ArrayList<String>()
        var files = 0 // why: it counts what is really gone
        all.forEachIndexed { at, file ->
            if (progress.isStopped) return Removed(files, left, isStopped = true)
            val isFolder = file.isDirectory && !file.isLink()
            // A folder that still holds something was named by that already
            if (file.delete()) {
                if (!isFolder) files++
            } else if (!isFolder || file.list().isNullOrEmpty()) {
                left += file.name
            }
            progress.onProgress((at + 1f) / all.size, 0)
        }
        return Removed(files, left, isStopped = false)
    }

    /** What is inside comes before its folder. A link goes, and never what it leads to. */
    private fun below(file: File): List<File> {
        val inside = if (file.isLink()) null else file.listFiles()
        return inside.orEmpty().flatMap(::below) + file
    }

    private fun File.isLink() = Files.isSymbolicLink(toPath())
}
