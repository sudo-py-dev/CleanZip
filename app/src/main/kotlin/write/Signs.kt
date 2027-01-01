package com.cleanfolder.app.write

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.cleanfolder.app.R

/** A button above the keyboard. [icon] is null when the button shows what it writes. */
enum class Sign(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int? = null,
    /** Stands around what is selected. */
    val around: Pair<String, String>? = null,
) {
    BOLD(R.string.sign_bold, R.drawable.ic_bold, "**" to "**"),
    ITALIC(R.string.sign_italic, R.drawable.ic_italic, "*" to "*"),
    HEADING(R.string.sign_heading, R.drawable.ic_heading),
    BULLET(R.string.sign_bullet, R.drawable.ic_list),
    BOX(R.string.sign_box, R.drawable.ic_box),
    CODE(R.string.sign_code, R.drawable.ic_code, "`" to "`"),
    LINK(R.string.sign_link, R.drawable.ic_link),
    TAB(R.string.sign_tab, R.drawable.ic_tab),
    BRACES(R.string.sign_braces, around = "{" to "}"),
    ROUND(R.string.sign_round, around = "(" to ")"),
    SQUARE(R.string.sign_square, around = "[" to "]"),
    ANGLE(R.string.sign_angle, around = "<" to ">"),
    QUOTES(R.string.sign_quotes, around = "\"" to "\""),
    EQUAL(R.string.sign_equal, around = "=" to ""),
    END(R.string.sign_end, around = ";" to ""),
    ;

    companion object {
        val forMarkdown = listOf(BOLD, ITALIC, HEADING, BULLET, BOX, CODE, LINK)
        val forCode = listOf(TAB, BRACES, ROUND, SQUARE, ANGLE, QUOTES, EQUAL, END)
    }
}

/** What a touch on [sign] does to the text, and what is selected then. The same button takes its signs away again. */
internal fun Script.press(sign: Sign) {
    val text = text
    val (from, to) = selection
    val around = sign.around
    when {
        around != null -> wrap(text, from, to, around)
        sign == Sign.LINK -> change(link(text, from, to), afterLink(from, to))
        sign == Sign.TAB -> change(Edit(from, text.substring(from, to), step(text)), Span(from + step(text).length))
        else -> eachLine(text, from, to) { marked(it, sign) }
    }
}

private fun Script.wrap(
    text: String,
    from: Int,
    to: Int,
    around: Pair<String, String>,
) {
    val (open, close) = around
    val inside = text.substring(from, to)
    // One star inside of two belongs to another button
    val isThere =
        close.isNotEmpty() &&
            text.startsWith(open, from - open.length) &&
            text.startsWith(close, to) &&
            !(open == "*" && text.startsWith("**", to) && !text.startsWith("***", to))
    if (isThere && open == close && (inside.isNotEmpty() || open.length > 1)) {
        change(Edit(from - open.length, open + inside + close, inside), Span(from - open.length, to - open.length))
    } else {
        change(Edit(from, inside, open + inside + close), Span(from + open.length, to + open.length))
    }
}

private fun link(
    text: String,
    from: Int,
    to: Int,
) = text.substring(from, to).let { Edit(from, it, "[$it]()") }

/** Without a word the cursor waits for one. Otherwise it waits for the address. */
private fun afterLink(
    from: Int,
    to: Int,
) = Span(if (from == to) from + 1 else to + 3)

/** A tab where the file has tabs, and spaces everywhere else. */
private fun step(text: String) = if ("\n\t" in text) "\t" else "    "

private fun Script.eachLine(
    text: String,
    from: Int,
    to: Int,
    how: (String) -> String,
) {
    val start = text.lastIndexOf('\n', from - 1) + 1
    val end = text.indexOf('\n', to).let { if (it < 0) text.length else it }
    val old = text.substring(start, end)
    val new = old.split('\n').joinToString("\n", transform = how)
    val first = how(old.substringBefore('\n')).length - old.substringBefore('\n').length
    val begin = (from + first).coerceAtLeast(start)
    change(Edit(start, old, new), Span(begin, (to + new.length - old.length).coerceAtLeast(begin)))
}

private fun marked(
    line: String,
    sign: Sign,
): String {
    val space = line.takeWhile { it == ' ' || it == '\t' }
    val rest = line.drop(space.length)
    val box = box.find(rest)?.value
    val bullet = box ?: bullet.find(rest)?.value
    return when (sign) {
        Sign.HEADING -> {
            val level = heading.find(rest)?.value.orEmpty()
            val bare = rest.drop(level.length)
            // One, two, three, and none again
            if (level.trim().length >= MOST_LEVELS) bare else "#".repeat(level.trim().length + 1) + " " + bare
        }
        Sign.BOX ->
            if (box !=
                null
            ) {
                space + rest.drop(box.length)
            } else {
                "$space- [ ] ${rest.drop(bullet.orEmpty().length)}"
            }
        else ->
            when {
                box != null -> "$space- ${rest.drop(box.length)}"
                bullet != null -> space + rest.drop(bullet.length)
                else -> "$space- $rest"
            }
    }
}

/** Turns the box of a list around, in the line with this number. */
internal fun Script.tick(line: Int) {
    val start = lineStarts.getOrNull(line) ?: return
    val text = text
    val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
    val at = text.indexOf('[', start) + 1
    if (at !in start + 1 until end) return
    val old = text[at].toString()
    change(Edit(at, old, if (old == " ") "x" else " "), selection)
}

private const val MOST_LEVELS = 3
private val heading = Regex("^#{1,6} ")
private val bullet = Regex("^[-*+] ")
private val box = Regex("^[-*+] \\[[ xX]] ")
