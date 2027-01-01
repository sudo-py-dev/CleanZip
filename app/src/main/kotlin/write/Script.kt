package com.cleanfolder.app.write

/** What is selected, or the place of the cursor when both are the same. */
data class Span(
    val from: Int,
    val to: Int = from,
)

/** At [at] stood [old], and now there is [new]. */
class Edit(
    val at: Int,
    val old: String,
    val new: String,
) {
    val end get() = at + new.length
}

/** A text while a person writes in it, and the way back. The page on the screen only shows it. */
class Script(
    start: String,
    /** What is in the file. */
    private var saved: String = start, // why: Save makes another text the one in the file
) {
    private class Step(
        val edit: Edit,
        val before: Span,
        val after: Span,
        /** The next letter belongs to it. */
        val isOpen: Boolean,
    )

    private val letters = StringBuilder(start)
    private val undone = ArrayDeque<Step>()
    private val done = ArrayDeque<Step>()

    /** Counts what was changed by something else than the page, which has to show it. */
    var pushes = 0
        private set

    var selection = Span(0)

    /** The first line on the screen, so that the other page begins there. */
    var top = 0

    private var starts: IntArray? = null // why: counted again only when somebody asks after a change

    val length get() = letters.length
    val text get() = letters.toString()
    val canUndo get() = done.isNotEmpty()
    val canRedo get() = undone.isNotEmpty()
    val isChanged get() = letters.length != saved.length || !letters.contentEquals(saved)

    /** Where each line begins. */
    val lineStarts: IntArray
        get() = starts ?: startsOf(letters).also { starts = it }

    /** Counts from 0. */
    fun lineAt(place: Int) = lineStarts.binarySearch(place).let { if (it >= 0) it else -it - 2 }

    /** The page has put [new] in the place of [count] signs at [at]. */
    fun typed(
        at: Int,
        count: Int,
        new: String,
        after: Span,
    ) {
        val edit = trimmed(at, letters.substring(at, at + count), new) ?: return
        put(edit)
        val last = done.lastOrNull()?.takeIf { it.isOpen }
        val joined = last?.edit?.joined(edit)
        if (last != null && joined != null) {
            done.removeLast()
            done += Step(joined, last.before, after, isOpen = true)
        } else {
            done += Step(edit, selection, after, isOpen = edit.old.isEmpty() || edit.new.isEmpty())
        }
        selection = after
        undone.clear()
        trim()
    }

    /** A button does it, and the page has to follow. */
    fun change(
        edit: Edit,
        after: Span,
    ) {
        put(edit)
        done += Step(edit, selection, after, isOpen = false)
        undone.clear()
        trim()
        push(after)
    }

    fun undo() {
        val step = done.removeLastOrNull() ?: return
        undone += step
        put(Edit(step.edit.at, step.edit.new, step.edit.old))
        push(step.before)
    }

    fun redo() {
        val step = undone.removeLastOrNull() ?: return
        done += step
        put(step.edit)
        push(step.after)
    }

    /** [text] is in the file now. */
    fun saved(text: String) {
        saved = text
        // The next letter is a step of its own, so that the way back stops here
        val last = done.removeLastOrNull() ?: return
        done += Step(last.edit, last.before, last.after, isOpen = false)
    }

    private fun push(after: Span) {
        selection = after
        pushes++
    }

    private fun put(edit: Edit) {
        letters.replace(edit.at, edit.at + edit.old.length, edit.new)
        starts = null
    }

    /** The oldest steps go first. The last one always stays. */
    private fun trim() {
        val sizes = done.asReversed().runningFold(0) { sum, step -> sum + step.edit.old.length + step.edit.new.length }
        val fits = sizes.drop(1).count { it <= MOST_KEPT }.coerceIn(1, MOST_STEPS)
        while (done.size > fits) done.removeFirst()
    }

    private companion object {
        const val MOST_KEPT = 4_000_000
        const val MOST_STEPS = 1_000

        /** Without what is the same at both ends: a keyboard often writes a whole word anew. */
        fun trimmed(
            at: Int,
            old: String,
            new: String,
        ): Edit? {
            if (old == new) return null
            val head = old.commonPrefixWith(new).length
            val tail = old.substring(head).commonSuffixWith(new.substring(head)).length
            return Edit(at + head, old.substring(head, old.length - tail), new.substring(head, new.length - tail))
        }

        /** One word that is typed or deleted is one step. */
        fun Edit.joined(next: Edit): Edit? {
            val isTyping = old.isEmpty() && next.old.isEmpty() && next.at == end
            val isNewWord = new.lastOrNull()?.isWhitespace() == true && next.new.firstOrNull()?.isWhitespace() == false
            val isDeleting = new.isEmpty() && next.new.isEmpty() && next.at + next.old.length == at
            return when {
                isTyping && !isNewWord && '\n' !in next.new -> Edit(at, "", new + next.new)
                isDeleting && '\n' !in next.old -> Edit(next.at, next.old + old, "")
                else -> null
            }
        }
    }
}

internal fun startsOf(text: CharSequence): IntArray {
    val all = IntArray(text.count { it == '\n' } + 1)
    var line = 0 // why: the fastest way for a long text
    text.forEachIndexed { at, sign -> if (sign == '\n') all[++line] = at + 1 }
    return all
}
