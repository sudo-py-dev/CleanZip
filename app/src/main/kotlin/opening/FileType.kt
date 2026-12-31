package com.cleanzip.app.opening

import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/** What Android calls an archive. We open it ourselves. */
internal const val ARCHIVE = "application/zip"
internal const val TEXT = "text/plain"

/** pdf. Null when there is none, or when it is only a part of a name with a dot. */
fun endingOf(name: String): String? =
    name
        .substringAfterLast('.', "")
        .lowercase()
        .takeIf { it.length in 1..LONGEST && it.all(Char::isLetterOrDigit) }

/** What the ending says. Null when Android does not know it. */
fun typeByName(name: String): String? =
    endingOf(name)
        ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        ?.takeUnless { it == "application/octet-stream" }

/** What the first bytes of the file say. Null when nobody knows them. */
fun typeByContent(file: File): String? =
    try {
        val head = ByteArray(HEAD)
        val count = file.inputStream().use { it.read(head) }.coerceAtLeast(0)
        typeByContent(head.copyOf(count))
    } catch (_: IOException) {
        null
    }

internal fun typeByContent(head: ByteArray): String? {
    val known = signs.firstOrNull { sign -> sign.fits(head) }?.type
    return known ?: if (isText(head)) TEXT else null
}

/** These letters stand at this place in each file of this type. */
private class Sign(
    val type: String,
    letters: String,
    private val at: Int = 0,
) {
    private val bytes = letters.toByteArray(Charsets.ISO_8859_1)

    fun fits(head: ByteArray) = head.size >= at + bytes.size && bytes.indices.all { head[at + it] == bytes[it] }
}

private val signs =
    listOf(
        Sign("application/pdf", "%PDF-"),
        Sign("image/png", "\u0089PNG"),
        Sign("image/jpeg", "\u00FF\u00D8\u00FF"),
        Sign("image/gif", "GIF8"),
        Sign("image/webp", "WEBP", 8),
        Sign("audio/x-wav", "WAVE", 8),
        Sign("video/x-msvideo", "AVI ", 8),
        Sign("image/heic", "ftyphei", 4),
        Sign("image/heic", "ftypmif1", 4),
        Sign("audio/mp4", "ftypM4A", 4),
        Sign("video/mp4", "ftyp", 4),
        Sign("video/x-matroska", "\u001AE\u00DF\u00A3"),
        Sign("audio/mpeg", "ID3"),
        Sign("audio/mpeg", "\u00FF\u00FB"),
        Sign("audio/ogg", "OggS"),
        Sign("audio/flac", "fLaC"),
        Sign("audio/midi", "MThd"),
        Sign("text/rtf", "{\\rtf"),
        Sign("text/html", "<!DOCTYPE html"),
        Sign("text/html", "<html"),
        Sign(ARCHIVE, "PK\u0003\u0004"),
        Sign(ARCHIVE, "Rar!\u001A\u0007"),
        Sign(ARCHIVE, "7z\u00BC\u00AF\u0027\u001C"),
    )

/** All of it can be read, and nothing in it only a machine understands. An empty file is a text too. */
private fun isText(head: ByteArray): Boolean {
    val reader =
        Charsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
    val text = CharBuffer.allocate(head.size + 1)
    // The last letter can be cut in two, and that is no mistake
    if (reader.decode(ByteBuffer.wrap(head), text, false).isError) return false
    text.flip()
    return text.none { it < ' ' && it !in "\n\r\t\u000C\u001B" }
}

private const val HEAD = 4_096
private const val LONGEST = 10
