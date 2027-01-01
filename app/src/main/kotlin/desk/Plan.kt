package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Contents
import com.cleanfolder.app.engine.Problem
import java.io.File

/** What is to be extracted. Without [chosen] everything. */
class Plan(
    val contents: Contents,
    chosen: Set<Int>,
    val target: File,
    val password: String?,
) {
    val entries = if (chosen.isEmpty()) contents.entries else contents.files.filter { it.index in chosen }
    val size = entries.sumOf { it.size ?: 0 }

    /** Then the person is asked first. */
    fun isHugeFor(archives: Archives) =
        archives.limit(contents.file, contents.weight, target).problemWith(size) is Problem.TooHuge
}
