package com.cleanfolder.app

import com.cleanfolder.app.quick.Jump

/** What a long press on the icon offers. The notification leads to [JOBS] too. */
object Jumps {
    val OPEN = Jump("open", R.string.open_archive, R.drawable.ic_archive)
    val COMPRESS = Jump("compress", R.string.compress_files, R.drawable.ic_compress)
    val JOBS = Jump("jobs", R.string.jobs, R.drawable.ic_checklist)
    val all = listOf(OPEN, COMPRESS, JOBS)
}
