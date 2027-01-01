package com.cleanfolder.app.desk

import java.io.File

/** Where a person was. The side menu knows it. */
class Traces(
    /** An archive was opened, or files came into this folder. */
    val onPlace: (File) -> Unit = {},
)
