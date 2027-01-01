package com.cleanfolder.app.write

/** Some words of a Markdown text that look the same. */
data class Words(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isStruck: Boolean = false,
    val isCode: Boolean = false,
    /** Where a touch leads. */
    val link: String? = null,
)

/** Reads the signs inside of a line: **bold**, *italic*, ~~struck~~, `code`, and links. A picture is only its name. */
internal fun wordsOf(line: String): List<Words> = Inline(line, 0).read()

private class Inline(
    private val line: String,
    private val depth: Int,
) {
    private val found = ArrayList<Words>()
    private val plain = StringBuilder()

    /** After this place the mark does not come any more. So a line full of open marks takes no longer than another. */
    private val gone = HashSet<String>()

    fun read(): List<Words> {
        var at = 0 // why: each piece says where the next one begins
        while (at < line.length) at = piece(at) ?: (at + 1).also { _ -> plain.append(line[at]) }
        flush()
        return found
    }

    /** Null: the sign at [at] is only itself. */
    private fun piece(at: Int): Int? {
        val sign = line[at]
        return when {
            sign == '\\' && line.getOrNull(at + 1)?.isLetterOrDigit() == false -> {
                plain.append(line[at + 1])
                at + 2
            }
            sign == '`' -> code(at)
            sign == '!' && line.startsWith("[", at + 1) -> link(at + 1, isPicture = true)
            sign == '[' -> link(at, isPicture = false)
            sign == '<' -> address(at)
            line.startsWith("~~", at) -> between(at, "~~") { it.copy(isStruck = true) }
            line.startsWith("***", at) -> between(at, "***") { it.copy(isBold = true, isItalic = true) }
            line.startsWith("**", at) || line.startsWith("__", at) ->
                between(at, line.substring(at, at + 2)) { it.copy(isBold = true) }
            sign == '*' || sign == '_' -> between(at, sign.toString()) { it.copy(isItalic = true) }
            line.startsWith("https://", at) || line.startsWith("http://", at) -> bare(at)
            else -> null
        }
    }

    private fun code(at: Int): Int? {
        val end = end("`", at + 1) ?: return null
        add(Words(line.substring(at + 1, end), isCode = true))
        return end + 1
    }

    private fun link(
        at: Int,
        isPicture: Boolean,
    ): Int? {
        val middle = closing(at)?.takeIf { line.getOrNull(it + 1) == '(' } ?: return null
        val end = (middle + 2 until minOf(line.length, middle + LONGEST)).firstOrNull { line[it] == ')' } ?: return null
        val name = line.substring(at + 1, middle)
        val target = line.substring(middle + 2, end).trim().substringBefore(' ')
        when {
            isPicture -> add(Words(name.ifBlank { target.substringAfterLast('/') }, isItalic = true))
            else -> inside(name.ifBlank { target }).forEach { add(it.copy(link = target)) }
        }
        return end + 1
    }

    /** Of the bracket at [at]. A picture can be the name of a link, and has brackets of its own. */
    private fun closing(at: Int): Int? {
        var open = 0 // why: counts the brackets on the way
        return (at until minOf(line.length, at + LONGEST)).firstOrNull {
            if (line[it] == '[') open++
            if (line[it] == ']') open--
            open == 0
        }
    }

    /** <https://example.com> */
    private fun address(at: Int): Int? {
        val end = end(">", at + 1) ?: return null
        val target = line.substring(at + 1, end)
        if (!target.startsWith("http") || ' ' in target) return null
        add(Words(target, link = target))
        return end + 1
    }

    private fun bare(at: Int): Int {
        val end = (at until line.length).firstOrNull { line[it].isWhitespace() || line[it] in "<>\"" } ?: line.length
        val target = line.substring(at, end).trimEnd('.', ',', ')', ';', ':', '!', '?')
        add(Words(target, link = target))
        return at + target.length
    }

    private fun between(
        at: Int,
        mark: String,
        how: (Words) -> Words,
    ): Int? {
        val from = at + mark.length
        // a_b and 2 * 3 have no meaning
        val isInWord = mark[0] == '_' && line.getOrNull(at - 1)?.isLetterOrDigit() == true
        if (isInWord || line.getOrNull(from)?.isWhitespace() != false) return null
        val end = end(mark, from + 1) ?: return null
        inside(line.substring(from, end)).forEach { add(how(it)) }
        return end + mark.length
    }

    private fun end(
        mark: String,
        from: Int,
    ): Int? {
        if (mark in gone) return null
        val end = line.indexOf(mark, from)
        if (end < 0) gone += mark
        return end.takeIf { it >= 0 }
    }

    private fun inside(text: String) = if (depth < DEEPEST) Inline(text, depth + 1).read() else listOf(Words(text))

    private fun add(words: Words) {
        flush()
        found += words
    }

    private fun flush() {
        if (plain.isNotEmpty()) found += Words(plain.toString())
        plain.clear()
    }

    private companion object {
        const val DEEPEST = 8
        const val LONGEST = 4_096
    }
}
