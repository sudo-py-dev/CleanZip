package com.cleanzip.app.desk

import com.cleanzip.app.engine.Contents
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

    /** So much from so little is no usual archive. Some are made to fill a phone. */
    val isHuge = size > HUGE && size / contents.weight.coerceAtLeast(1) > MOST_TIMES

    private companion object {
        const val HUGE = 1_000_000_000L
        const val MOST_TIMES = 100
    }
}
