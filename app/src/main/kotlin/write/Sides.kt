package com.cleanfolder.app.write

import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * From which side a line of words is read: the first letter says it. The x in a ticked box is only a sign, so a
 * Hebrew line stays on its side when its box is ticked.
 */
internal object Sides : TextDirectionHeuristic {
    private const val BOX = "[x]"
    private val first = TextDirectionHeuristics.FIRSTSTRONG_LTR

    override fun isRtl(
        letters: CharArray,
        start: Int,
        count: Int,
    ): Boolean {
        val end = start + count
        val at = (start until minOf(end, start + MOST)).firstOrNull { letters[it].isLetter() } ?: return false
        val isBox = at > start && at + 1 < end && BOX.indices.all { letters[at - 1 + it].lowercaseChar() == BOX[it] }
        val from = if (isBox) at + 1 else start
        return first.isRtl(letters, from, end - from)
    }

    override fun isRtl(
        letters: CharSequence,
        start: Int,
        count: Int,
    ) = isRtl(letters.substring(start, start + count).toCharArray(), 0, count)

    /** A box stands near the start of its line. */
    private const val MOST = 40
}

/** What is read from the right stands on the right, whatever the language of the app is. */
@Composable
internal fun OnItsSide(
    words: String,
    content: @Composable () -> Unit,
) {
    val isRtl = Sides.isRtl(words, 0, words.length)
    val side = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides side, content = content)
}
