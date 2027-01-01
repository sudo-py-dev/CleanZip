package com.cleanfolder.app.engine

import java.io.File
import java.io.IOException

/** What the first bytes of a file say about an archive. A name can say anything, these cannot. */
object Heads {
    /** So many bytes are enough. The sign of a TAR is the last one. */
    const val SIZE = 4_096

    private val signs =
        listOf(
            "PK\u0003\u0004" to 0,
            "PK\u0005\u0006" to 0, // a ZIP without files
            "Rar!\u001A\u0007" to 0,
            "7z\u00BC\u00AF\u0027\u001C" to 0,
            "\u001F\u008B\u0008" to 0,
            "\u00FD7zXZ\u0000" to 0,
            "BZh" to 0,
            "\u0028\u00B5\u002F\u00FD" to 0,
            "MSCF\u0000\u0000\u0000\u0000" to 0,
            "MSWIM\u0000\u0000\u0000" to 0,
            "!<arch>\n" to 0,
            "\u00ED\u00AB\u00EE\u00DB" to 0,
            "070701" to 0,
            "ustar" to 257,
        ).map { (letters, at) -> letters.toByteArray(Charsets.ISO_8859_1) to at }

    fun isArchive(head: ByteArray) =
        signs.any { (sign, at) -> head.size >= at + sign.size && sign.indices.all { head[at + it] == sign[it] } }

    fun isArchive(file: File) = of(file)?.let(::isArchive) == true

    /** Null when it cannot be read. */
    fun of(file: File): ByteArray? =
        try {
            val head = ByteArray(SIZE)
            val count = file.inputStream().use { it.read(head) }.coerceAtLeast(0)
            head.copyOf(count)
        } catch (_: IOException) {
            null
        }
}
