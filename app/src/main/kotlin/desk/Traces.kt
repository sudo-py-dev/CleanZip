package com.cleanzip.app.desk

import java.io.File

/** Where a person was. The side menu and the next start know it. */
class Traces(
    val onFolder: (File) -> Unit = {},
    /** An archive was opened, or files came into this folder. */
    val onPlace: (File) -> Unit = {},
)
