package com.cleanfolder.app.office

import java.io.File

/** The files of src/test/resources/office. make.py there makes them. */
internal object OfficeSamples {
    fun file(name: String): File = File("src/test/resources/office", name)

    fun open(name: String) = OfficeFiles.open(file(name))
}

/** As words, so that a test can read it: "# " is a heading, and the mark stands before a line. */
internal fun Part.say(): String =
    when (this) {
        is Part.Line ->
            (if (level > 0) "#".repeat(level) + " " else "") +
                (mark?.let { "${" ".repeat(depth)}$it " } ?: "") +
                text
        is Part.Table ->
            rows.joinToString("\n") { row ->
                row.joinToString(" | ") { cell ->
                    cell.parts.joinToString(" ") { it.say() } +
                        if (cell.span > 1) "<${cell.span}>" else ""
                }
            }
        is Part.Shot -> "[$way]"
    }
