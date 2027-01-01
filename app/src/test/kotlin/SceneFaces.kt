package com.cleanfolder.app

import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Face
import com.cleanfolder.app.opening.Faces
import java.io.File

/** Drawn pictures in place of what is in the files. */
object SceneFaces : Faces {
    override fun known(
        name: String,
        file: File,
    ) = null

    override suspend fun find(
        name: String,
        file: File,
        isBig: Boolean,
    ) = when (Kind.of(name)) {
        Kind.PICTURE, Kind.MOVIE -> Face(Scene.opened.pictures[name.length % 4].picture, true)
        else -> null
    }
}
