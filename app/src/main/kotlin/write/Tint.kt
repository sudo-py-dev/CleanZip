package com.cleanfolder.app.write

import com.cleanfolder.app.files.TextKind

/** What a piece of the text is, which gives it its color. */
enum class Ink { WORD, STRING, NUMBER, REMARK }

class Tinted(
    val from: Int,
    val to: Int,
    val ink: Ink,
)

/** The colored pieces, one after the other. It reads the text once, so it needs its own thread but no long time. */
internal fun tint(
    text: String,
    kind: TextKind,
): List<Tinted> =
    when (kind) {
        TextKind.PLAIN -> emptyList()
        TextKind.MARKDOWN -> tintMarkdown(text)
        TextKind.WEB, TextKind.MARKUP -> tintMarkup(text)
        else -> CodeTint(text, kind).all()
    }

private class CodeTint(
    private val text: String,
    private val kind: TextKind,
) {
    private val found = ArrayList<Tinted>()
    private val words = if (kind == TextKind.QUERY) queryWords else codeWords

    fun all(): List<Tinted> {
        var at = 0 // why: one way through the text, as far as each piece reaches
        while (at < text.length) at = next(at)
        return found
    }

    private fun next(at: Int): Int {
        val sign = text[at]
        return when {
            isRemark(at) -> add(at, lineEnd(at), Ink.REMARK)
            kind == TextKind.CODE && text.startsWith("/*", at) -> add(at, after("*/", at + 2), Ink.REMARK)
            sign == '"' || sign == '\'' || sign == '`' -> string(at, sign)
            sign.isDigit() -> add(at, whileIt(at) { it.isLetterOrDigit() || it == '.' }, Ink.NUMBER)
            sign.isLetter() || sign == '_' -> word(at)
            else -> at + 1
        }
    }

    private fun isRemark(at: Int): Boolean {
        val mark = kind.remark ?: return false
        // In https:// and in a#b it is none
        return text.startsWith(mark, at) && (at == 0 || text[at - 1].isWhitespace() || text[at - 1] in ";,{}()")
    }

    private fun string(
        at: Int,
        mark: Char,
    ): Int {
        if (mark == '\'' && at > 0 && text[at - 1].isLetterOrDigit()) return at + 1 // don't
        val long = mark.toString().repeat(LONG)
        if (mark != '`' && text.startsWith(long, at)) return add(at, after(long, at + LONG), Ink.STRING)
        val end = stringEnd(at, mark)
        val isKey = kind == TextKind.DATA && text.startsWith(":", whileIt(end) { it.isWhitespace() })
        return add(at, end, if (isKey) Ink.WORD else Ink.STRING)
    }

    private fun stringEnd(
        at: Int,
        mark: Char,
    ): Int {
        var end = at + 1 // why: a sign after a backslash is skipped
        while (end < text.length && text[end] != mark && (mark == '`' || text[end] != '\n')) {
            end += if (text[end] == '\\') 2 else 1
        }
        return (end + 1).coerceAtMost(text.length)
    }

    private fun word(at: Int): Int {
        val end = whileIt(at) { it.isLetterOrDigit() || it == '_' || (kind == TextKind.CHOICES && it in "-.") }
        val word = text.substring(at, end)
        val next = text.getOrNull(whileIt(end) { it == ' ' })
        val isName = kind == TextKind.CHOICES && isFirst(at) && (next == ':' || next == '=')
        val isKnown = (if (kind == TextKind.QUERY) word.lowercase() else word) in words
        return if (isName || isKnown) add(at, end, Ink.WORD) else end
    }

    /** Only spaces and a dash stand before it in its line. */
    private fun isFirst(at: Int) = text.substring(text.lastIndexOf('\n', at) + 1, at).all { it in " \t-" }

    private fun add(
        from: Int,
        to: Int,
        ink: Ink,
    ) = to.also { found += Tinted(from, to, ink) }

    private fun lineEnd(at: Int) = text.indexOf('\n', at).let { if (it < 0) text.length else it }

    private fun after(
        mark: String,
        at: Int,
    ) = text.indexOf(mark, at).let { if (it < 0) text.length else it + mark.length }

    private inline fun whileIt(
        at: Int,
        fits: (Char) -> Boolean,
    ): Int {
        var end = at // why: a sequence would make an object for each letter
        while (end < text.length && fits(text[end])) end++
        return end
    }

    private companion object {
        const val LONG = 3

        val codeWords =
            (
                "abstract and as async await break by case catch class companion const constructor continue data def " +
                    "default defer del do done echo elif else end enum esac except export extends false fi final " +
                    "finally fn for from fun func function global go goto if impl implements import in include " +
                    "instanceof int interface internal is let long loop match module mut namespace new nil None " +
                    "not null object of open operator or override package pass private protected pub public raise " +
                    "require return sealed self static string struct super suspend switch then this throw throws " +
                    "trait true True False try type typedef typeof undefined union until use using val var virtual " +
                    "void when where while with yield bool boolean char double float"
            ).split(' ').toSet()

        val queryWords =
            (
                "add all alter and as asc begin between by case commit create default delete desc distinct drop else " +
                    "end exists foreign from function group having if in index inner insert into is join key left " +
                    "like limit local nil not null offset on or order outer primary references return right rollback " +
                    "select set table then true false union unique update values view when where while do for repeat"
            ).split(' ').toSet()
    }
}

/** HTML, SVG and XML. */
private fun tintMarkup(text: String): List<Tinted> {
    val found = ArrayList<Tinted>()
    var at = text.indexOf('<') // why: from one tag to the next
    while (at >= 0) {
        val isRemark = text.startsWith("<!--", at)
        val mark = if (isRemark) "-->" else ">"
        val end = text.indexOf(mark, at).let { if (it < 0) text.length else it + mark.length }
        if (isRemark) found += Tinted(at, end, Ink.REMARK) else tintTag(text, at, end, found)
        at = text.indexOf('<', end)
    }
    return found
}

private fun tintTag(
    text: String,
    from: Int,
    to: Int,
    found: MutableList<Tinted>,
) {
    val name = (from + 1 until to).firstOrNull { text[it].isWhitespace() || text[it] == '>' } ?: to
    found += Tinted(from, name, Ink.WORD)
    var at = text.indexOf('"', name) // why: from one value to the next
    while (at in name until to) {
        val end = text.indexOf('"', at + 1).let { if (it < 0 || it >= to) to else it + 1 }
        found += Tinted(at, end, Ink.STRING)
        at = text.indexOf('"', end)
    }
    if (to > name && text[to - 1] == '>') found += Tinted(to - 1, to, Ink.WORD)
}
