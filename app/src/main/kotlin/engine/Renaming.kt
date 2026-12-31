package com.cleanzip.app.engine

import java.io.File

/** All of the archive is in [Contents.file]. The parts of a split one belong together by their names. */
val Contents.isOneFile get() = if (Names.holdsTar(file.name)) !Names.isPart(file.name) else file.length() == weight

/** Gives [file], or a folder, a new name before its ending. With a number when the name exists. Throws a [Problem]. */
fun rename(
    file: File,
    bare: String,
): File {
    val target = file.resolveSibling(SafeName.of(bare.trim() + file.ending))
    if (target == file) return file
    val free = SafeName.freeArchive(target)
    if (!file.renameTo(free)) throw Problem.CannotWrite()
    return free
}

/** With its dot. A folder has none, whatever its name looks like. */
val File.ending get() = if (isDirectory) "" else Names.endingOf(name)
