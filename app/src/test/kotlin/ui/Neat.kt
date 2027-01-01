package com.cleanfolder.app.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import kotlin.math.abs

private const val BARS_PX = 96

/** A phone with a clock at the top and three buttons at the bottom. */
val PHONE_BARS: WindowInsetsCompat =
    WindowInsetsCompat
        .Builder()
        .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, BARS_PX / 2, 0, BARS_PX))
        .build()

/**
 * What a person would call "not aligned", "too small", "cut off" or "3 of what?". An empty list: the screen is neat.
 * [hasKeys]: a calculator, a code or a calendar, where a number alone is right.
 */
fun ComposeContentTestRule.crooked(hasKeys: Boolean = false): List<String> {
    val page = onAllNodes(isRoot()).fetchSemanticsNodes().first().boundsInRoot
    // A link is a word in its sentence, and stands where the sentence has it
    val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes().filterNot { it.config.any(::isLink) }
    val pressed = nodes.map { Thing(it, page) }
    // What covers the page is no part of it
    val all = pressed.filterNot { it.covers(page) }
    // What is in a line that is only half in sight is not judged either
    val things = all.filter { one -> one.isWhole && all.none { !it.isWhole && it.holds(one) } }
    val texts = onAllNodes(HAS_TEXT, useUnmergedTree = true).fetchSemanticsNodes()
    val isPhonePage =
        onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() &&
            onAllNodes(isPopup()).fetchSemanticsNodes().isEmpty() &&
            page.width < 600 * density.density &&
            pressed.none { it.covers(page) }
    return texts.mapNotNull(::brokenText) +
        things.filter { it.isTiny }.map { "${it.name}: too small" } +
        (if (hasKeys) emptyList() else things.filter { it.isBareNumber }.map { "${it.name}: a number of what?" }) +
        if (isPhonePage) places(things, page) else emptyList()
}

private fun isLink(entry: Map.Entry<SemanticsPropertyKey<*>, Any?>) = entry.key.name == "LinkTestMarker"

private fun places(
    things: List<Thing>,
    page: Rect,
): List<String> =
    things.filterNot { one -> one.slides || things.any { it != one && it.holds(one) } }.flatMap { one ->
        val row = things.filter { it.box.top < one.box.center.y && it.box.bottom > one.box.center.y }
        val beside = row.filter { it.box.right <= one.box.left || it.box.left >= one.box.right }
        val first = (beside + one).minBy { it.start }
        val last = (beside + one).minBy { it.end }
        val isInMiddle = abs(first.start - last.end) < 1 && first.start >= Space.l.value * 3
        val isGrid =
            things.any {
                it.box.bottom <= one.box.top &&
                    it.box.left == one.box.left &&
                    it.box.width == one.box.width
            }
        // A small thing alone in its row, such as a menu, stands on one of the two lines
        val isSmallAlone = beside.isEmpty() && one.box.width < page.width / 2
        val isOneEnough = isSmallAlone && (isOnLine(one.start) || isOnLine(one.end))
        val isFree = isInMiddle || isOneEnough
        listOfNotNull(
            "under Android's bar".takeIf { !one.scrolls && one.box.bottom > page.bottom - BARS_PX },
            "not in the middle of its row".takeIf { beside.any { abs(it.box.center.y - one.box.center.y) > 1 } },
            "does not start on the line of the page".takeIf { !isFree && one == first && !isOnLine(one.start) },
            "does not end on the line of the page".takeIf { !isFree && !isGrid && one == last && !isOnLine(one.end) },
        ).map { "${one.name}: $it" }
    }

/** The edge of the screen, for what fills a line, the line of the page, and the inside of a dialog. */
private fun isOnLine(place: Float) = listOf(Space.none, Space.l, Space.l * 2).any { abs(it.value - place) < 1 }

private class Thing(
    private val node: SemanticsNode,
    private val page: Rect,
) {
    private val dp = node.layoutInfo.density.density
    private val words = node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
    val name = words ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "No name"
    val isBareNumber = words.orEmpty().let { text -> text.isNotEmpty() && text.all(Char::isDigit) }
    val scrolls =
        generateSequence(node.parent) { it.parent }.any { SemanticsProperties.VerticalScrollAxisRange in it.config }

    /** One of many side by side, which go on behind the edge. */
    val slides =
        generateSequence(node.parent) { it.parent }.any { SemanticsProperties.HorizontalScrollAxisRange in it.config }
    val isWhole =
        node.boundsInRoot.size.let {
            abs(it.width - node.size.width) < 1 &&
                abs(it.height - node.size.height) < 1
        }
    val isTiny = minOf(node.size.width, node.size.height) < Size.choice.value * dp - 1

    fun covers(page: Rect) = node.boundsInRoot.height >= page.height

    // Of an icon alone the icon counts, not the empty space to press around it
    private val isIcon = words == null && node.size.width <= Size.touchMin.value * dp + 1
    val box = node.boundsInRoot.let { if (isIcon) it.deflate((it.width - Size.icon.value * dp) / 2) else it }
    private val isRtl = node.layoutInfo.layoutDirection == LayoutDirection.Rtl

    /** A check mark in a line that can be pressed too. The line says where it stands. */
    fun holds(other: Thing) = box.width > other.box.width && box.contains(other.box.center)

    val start = (if (isRtl) page.right - box.right else box.left) / dp
    val end = (if (isRtl) box.left else page.right - box.right) / dp
}

private val HAS_TEXT = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

private fun brokenText(node: SemanticsNode): String? {
    val found = mutableListOf<TextLayoutResult>()
    val isRead = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(found) ?: false
    val layout = found.firstOrNull().takeIf { isRead } ?: return null
    val text = layout.layoutInput.text.text
    val lines = 0 until layout.lineCount
    val isEllipsized = lines.any(layout::isLineEllipsized)
    val slides = SemanticsProperties.HorizontalScrollAxisRange in node.config
    // Without an end, as in a line that moves to the side, every word has the room it needs
    val hasEnd = layout.layoutInput.constraints.hasBoundedWidth
    val isWider =
        !slides && hasEnd && lines.any { layout.getLineRight(it) - layout.getLineLeft(it) > node.size.width + 1 }
    val isPulled = SemanticsProperties.VerticalScrollAxisRange in node.config // the rest comes with a finger
    val isHigher = !isPulled && layout.getLineBottom(layout.lineCount - 1) > node.size.height + 1
    val isInWord = { at: Int ->
        at in 1 until text.length &&
            text[at - 1].isLetterOrDigit() &&
            text[at].isLetterOrDigit()
    }
    return when {
        !isEllipsized && (isWider || isHigher) -> "\"$text\": cut off"
        !isEllipsized && lines.any { isInWord(layout.getLineEnd(it)) } -> "\"$text\": a word is broken in two"
        else -> null
    }
}
