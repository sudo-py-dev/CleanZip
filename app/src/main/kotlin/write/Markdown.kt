package com.cleanfolder.app.write

/** A piece of a Markdown page. [line] is where it begins in the text, counted from 0. */
sealed interface Block {
    val line: Int

    class Heading(
        override val line: Int,
        val level: Int,
        val words: List<Words>,
    ) : Block

    class Lines(
        override val line: Int,
        val words: List<Words>,
        val isQuote: Boolean = false,
    ) : Block

    /** One line of a list. */
    class Point(
        override val line: Int,
        val depth: Int,
        /** 1. or 2. and so on. Null: a dot. */
        val number: String?,
        /** Null: it has no box. */
        val isTicked: Boolean?,
        val words: List<Words>,
    ) : Block

    class Code(
        override val line: Int,
        val text: String,
    ) : Block

    /** The first row is its head. */
    class Table(
        override val line: Int,
        val rows: List<List<List<Words>>>,
    ) : Block

    class Rule(
        override val line: Int,
    ) : Block
}

/** Reads a Markdown text. Nothing in it is loaded or run. */
internal class Markdown private constructor(
    private val lines: List<String>,
) {
    private val found = ArrayList<Block>()

    /** The lines of a paragraph that is not over yet. */
    private val open = ArrayList<String>()

    private fun read(): List<Block> {
        var at = 0 // why: each block says where the next one begins
        while (at < lines.size) at = next(at)
        close(at)
        return found
    }

    private fun next(at: Int): Int {
        val line = lines[at]
        val bare = line.trim()
        val fence = fence.find(line)?.groupValues?.get(1)
        val heading = heading.find(bare)
        val under = bare.firstOrNull().takeIf { open.isNotEmpty() && under.matches(bare) }
        val point = point.find(line)
        return when {
            fence != null -> code(at, fence)
            bare.isEmpty() -> close(at).let { at + 1 }
            under != null -> {
                val words = wordsOf(open.joinToString(" ") { it.trim() })
                found += Block.Heading(at - open.size, if (under == '=') 1 else 2, words)
                open.clear()
                at + 1
            }
            heading != null ->
                add(
                    at,
                    Block.Heading(at, heading.groupValues[1].length, wordsOf(heading.groupValues[2])),
                )
            rule.matches(bare) -> add(at, Block.Rule(at))
            bare.startsWith('>') -> quote(at)
            isTable(at) -> table(at)
            point != null -> point(at, point)
            else -> (at + 1).also { open += line }
        }
    }

    private fun add(
        at: Int,
        block: Block,
    ): Int {
        close(at)
        found += block
        return at + 1
    }

    private fun close(at: Int) {
        if (open.isEmpty()) return
        found += Block.Lines(at - open.size, wordsOf(joined(open)))
        open.clear()
    }

    private fun code(
        at: Int,
        fence: String,
    ): Int {
        val end = (at + 1 until lines.size).firstOrNull { lines[it].trim().startsWith(fence) } ?: lines.size
        add(at, Block.Code(at, lines.subList(at + 1, end).joinToString("\n")))
        return end + 1
    }

    private fun quote(at: Int): Int {
        val end = (at until lines.size).firstOrNull { !lines[it].trim().startsWith('>') } ?: lines.size
        val inside = lines.subList(at, end).map { it.trim().trimStart('>', ' ') }
        add(at, Block.Lines(at, wordsOf(joined(inside)), isQuote = true))
        return end
    }

    /** What is pushed in below it belongs to it. */
    private fun point(
        at: Int,
        match: MatchResult,
    ): Int {
        val (space, mark, all) = match.destructured
        val box = box.find(all)
        val more = (at + 1 until lines.size).takeWhile { isPushedIn(lines[it], space.length) }
        val rest = listOf(if (box == null) all else box.groupValues[2]) + more.map { lines[it] }
        val depth = (space.replace("\t", "  ").length / 2).coerceAtMost(DEEPEST)
        val isTicked = box?.let { it.groupValues[1] != " " }
        add(at, Block.Point(at, depth, mark.takeIf { it[0].isDigit() }, isTicked, wordsOf(joined(rest))))
        return at + 1 + more.size
    }

    private fun isPushedIn(
        line: String,
        space: Int,
    ) = line.isNotBlank() &&
        line.takeWhile { it.isWhitespace() }.length > space &&
        point.find(line) == null &&
        fence.find(line) == null

    private fun isTable(at: Int): Boolean {
        val under = lines.getOrNull(at + 1) ?: return false
        return '|' in lines[at] && '-' in under && cells(under).all { it.matches(underCell) }
    }

    private fun table(at: Int): Int {
        val end = (at + 2 until lines.size).firstOrNull { '|' !in lines[it] } ?: lines.size
        val rows = (listOf(at) + (at + 2 until end)).map { row -> cells(lines[row]).map(::wordsOf) }
        val width = rows.first().size
        add(at, Block.Table(at, rows.map { row -> List(width) { row.getOrElse(it) { emptyList() } } }))
        return end
    }

    companion object {
        fun read(text: String) = Markdown(text.split('\n')).read()

        private fun cells(line: String) =
            line
                .trim()
                .removePrefix("|")
                .removeSuffix("|")
                .split(cellEnd)
                .take(MOST_CELLS)
                .map { it.trim() }

        /** The end of a line is only a space, unless two spaces or a backslash stand before it. */
        private fun joined(lines: List<String>) =
            lines
                .joinToString("") { line ->
                    val isBreak = line.endsWith("  ") || line.endsWith('\\')
                    line.trim().removeSuffix("\\") + if (isBreak) "\n" else " "
                }.trim()

        private const val DEEPEST = 5
        private const val MOST_CELLS = 40
        private val heading = Regex("^(#{1,6})\\s+(.*?)\\s*#*$")
        private val under = Regex("^(=+|-+)$")
        private val rule = Regex("^([-*_])(\\s*\\1){2,}$")
        private val point = Regex("^(\\s*)([-*+]|\\d{1,9}[.)])\\s+(.*)$")
        private val box = Regex("^\\[([ xX])]\\s+(.*)$")
        private val fence = Regex("^\\s*(```|~~~)")
        private val underCell = Regex(":?-+:?")
        private val cellEnd = Regex("(?<!\\\\)\\|")
    }
}
