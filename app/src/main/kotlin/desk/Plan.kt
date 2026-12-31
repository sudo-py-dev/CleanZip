package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Problem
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
