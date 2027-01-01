package com.cleanfolder.app.engine

import java.io.File
import java.io.IOException

/** One way through the door, and how far it is. */
internal class Pass(
    val key: SafeKey,
    private val watcher: Watcher,
    private val weight: Long,
) {
    val made = ArrayList<File>()
    private val left = ArrayList<String>()
    private var done = 0L // why: it counts while the bytes go

    /** True when it is on the other side. A file that cannot be read stops nobody else. */
    fun step(
        name: String,
        work: () -> File?,
    ): Boolean {
        val new =
            try {
                work()
            } catch (_: IOException) {
                null
            }
        if (new != null) {
            made += new
        } else if (!watcher.isStopped) {
            left += name
        }
        return new != null
    }

    fun read(count: Int): Boolean {
        done += count
        if (weight > 0) watcher.onProgress((done.toFloat() / weight).coerceAtMost(1f), made.size)
        return !watcher.isStopped
    }

    fun end(made: List<File>) = Passed(made, this.made.size, left, watcher.isStopped)
}
