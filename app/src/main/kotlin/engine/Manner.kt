package com.cleanfolder.app.engine

/** How files come out. The usual way asks, keeps the folders, and leaves broken files out. */
data class Manner(
    /** What to do with a file that is already there. Null: ask. */
    val clash: Choice? = null,
    val keepsBroken: Boolean = false,
    /** All files side by side. */
    val isFlat: Boolean = false,
)
