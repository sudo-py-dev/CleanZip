package com.cleanfolder.app.office

import java.util.Locale

/** The pieces of a number format of Excel, such as #,##0.00 or dd/mm/yyyy. */
internal sealed interface Mark {
    class Words(
        val text: String,
    ) : Mark

    /** Where the digits stand, with the signs between them. */
    class Digits(
        val marks: String,
    ) : Mark

    /** yyyy, mm, am/pm or [h]. */
    class Time(
        val mark: String,
    ) : Mark

    data object Percent : Mark

    /** The number as it is. */
    data object Raw : Mark
}

/** A format has up to four of them: above 0, below 0, 0 and words. */
internal class Section(
    val marks: List<Mark>,
    val locale: Locale,
    /** Otherwise the plain number is better than a wrong one. */
    val isKnown: Boolean,
) {
    val isDate = marks.any { it is Mark.Time }

    companion object {
        fun read(code: String): List<Section> = split(code).map { SectionReader(it).read() }

        /** At each ; that is no letter. */
        private fun split(code: String): List<String> =
            PIECE.findAll(code).fold(arrayListOf("")) { all, piece ->
                if (piece.value == ";") all += "" else all[all.lastIndex] += piece.value
                all
            }

        private val PIECE = Regex("\"[^\"]*\"?|\\\\.?|[\\s\\S]")
    }
}

private class SectionReader(
    private val code: String,
) {
    private val marks = ArrayList<Mark>()
    private val text = StringBuilder()
    private var locale = Locale.ENGLISH // why: the format can name another one
    private var isKnown = true // why: what nobody knows is found on the way

    fun read(): Section {
        var at = 0 // why: each piece says where the next one begins
        while (at < code.length) at = step(at)
        flush()
        // "0.00 mm" has letters that only look like a date beside digits
        if (marks.any { it is Mark.Time } && marks.any { it is Mark.Digits }) isKnown = false
        return Section(marks, locale, isKnown)
    }

    private fun flush() {
        if (text.isNotEmpty()) marks += Mark.Words(text.toString())
        text.clear()
    }

    private fun add(
        mark: Mark,
        end: Int,
    ): Int {
        flush()
        marks += mark
        return end
    }

    /** Gives where the next piece begins. */
    private fun step(at: Int): Int {
        val sign = code[at]
        return when {
            sign == '"' -> {
                val end = code.indexOf('"', at + 1).let { if (it < 0) code.length else it }
                text.append(code, at + 1, end)
                end + 1
            }
            sign == '\\' -> {
                code.getOrNull(at + 1)?.let(text::append)
                at + 2
            }
            // Room as wide as the next letter, or filled with it
            sign == '_' || sign == '*' -> at + 2
            sign == '[' -> box(at)
            code.startsWith("General", at, ignoreCase = true) -> add(Mark.Raw, at + "General".length)
            code.startsWith("AM/PM", at, ignoreCase = true) -> add(Mark.Time("am/pm"), at + "AM/PM".length)
            code.startsWith("A/P", at, ignoreCase = true) -> add(Mark.Time("a/p"), at + "A/P".length)
            sign == '@' -> add(Mark.Raw, at + 1)
            sign == '%' -> add(Mark.Percent, at + 1)
            sign.lowercaseChar() in "ymdhs" -> time(at)
            sign in DIGITS || (sign == '.' && code.getOrElse(at + 1) { ' ' } in DIGITS) -> digits(at)
            else -> {
                text.append(sign)
                at + 1
            }
        }
    }

    /** Colors, conditions, money, languages, and hours that go on after 24. */
    private fun box(at: Int): Int {
        val end = code.indexOf(']', at)
        if (end < 0) {
            isKnown = false
            return code.length
        }
        val inside = code.substring(at + 1, end).lowercase()
        when {
            inside.isNotEmpty() && inside[0] in "hms" && inside.all { it == inside[0] } ->
                add(Mark.Time("[$inside]"), end)
            inside.startsWith("$") -> {
                text.append(code.substring(at + 2, end).substringBefore('-'))
                // The end of the number names the language, and this is Hebrew
                if (inside.substringAfter('-', "").endsWith("40d")) locale = Locale.forLanguageTag("he")
            }
            inside.firstOrNull() in setOf('<', '>', '=') -> isKnown = false
        }
        return end + 1
    }

    private fun time(at: Int): Int {
        val mark = code.drop(at).takeWhile { it.equals(code[at], ignoreCase = true) }.lowercase()
        val end = add(Mark.Time(mark), at + mark.length)
        if (mark[0] != 's' || !code.startsWith(".0", end)) return end
        val zeros = code.drop(end + 1).takeWhile { it == '0' }
        if (zeros.length > 3) isKnown = false
        return add(Mark.Time(".$zeros"), end + 1 + zeros.length)
    }

    private fun digits(at: Int): Int {
        val run = RUN.matchAt(code, at)?.value ?: return at + 1
        // A fraction
        if (run.count { it == '.' } > 1 || code.getOrNull(at + run.length) == '/') isKnown = false
        return add(Mark.Digits(run), at + run.length)
    }

    private companion object {
        const val DIGITS = "0#?"
        val RUN = Regex("[0#?.,]+(?:[Ee][+-][0#?]+)?")
    }
}
