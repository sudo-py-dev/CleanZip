package com.cleanfolder.app.office

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.write.isAddress

/** One place in a text where the word stands. */
internal class StoryHit(
    /** Of all that stands below each other. */
    val place: Int,
    val line: Part.Line,
    val from: Int,
)

/** How a text is shown now. */
internal class StoryLook(
    val ink: PaperInk,
    /** How big the letters are. */
    val near: Float,
    val pictures: OfficePictures,
    val word: String,
    val hits: List<StoryHit>,
    val now: StoryHit?,
    val onLink: (String) -> Unit,
) {
    private val byLine = hits.groupBy { it.line }

    fun on(line: Part.Line) = byLine[line].orEmpty()
}

@Composable
internal fun StoryLine(
    line: Part.Line,
    look: StoryLook,
    isTight: Boolean = false,
) {
    val size = (if (isTight) CELL else LETTERS).sp * look.near
    // A file that says nothing about its headings gets the usual ones
    val isPlain = line.level > 0 && line.bits.all { it.ink.size == 1f && !it.ink.isBold }
    val own = if (isPlain) size * SIZES.getOrElse(line.level - 1) { 1f } else size
    val style =
        MaterialTheme.typography.bodyLarge.copy(
            color = Color(look.ink.letters),
            fontSize = own,
            lineHeight = TextUnit.Unspecified,
            fontWeight = FontWeight.Bold.takeIf { isPlain },
            textAlign = ALIGN.getValue(line.side),
        )
    val about = if (line.level > 0) Modifier.padding(top = Space.s).semantics { heading() } else Modifier
    Row(
        about.fillMaxWidth().padding(start = Space.xl * (if (line.mark == null) 0 else line.depth)),
        Arrangement.spacedBy(Space.s),
    ) {
        if (line.mark !=
            null
        ) {
            Text(line.mark, Modifier.widthIn(min = Space.l), style = style.copy(color = Color(look.ink.link)))
        }
        Text(textOf(line, look, own), Modifier.weight(1f), style = style)
    }
}

private fun textOf(
    line: Part.Line,
    look: StoryLook,
    size: TextUnit,
): AnnotatedString =
    buildAnnotatedString {
        line.bits.forEach { bit ->
            val style = bit.ink.style(look.ink, size)
            val link = bit.ink.link?.takeIf(::isAddress)
            if (link == null) {
                withStyle(style) { append(bit.text) }
            } else {
                withLink(LinkAnnotation.Clickable(link) { look.onLink(link) }) {
                    val blue = SpanStyle(Color(look.ink.link), textDecoration = TextDecoration.Underline)
                    withStyle(style.merge(blue)) { append(bit.text) }
                }
            }
        }
        look.on(line).forEach { hit ->
            val color = if (hit === look.now) look.ink.foundNow else look.ink.found
            addStyle(SpanStyle(background = Color(color)), hit.from, hit.from + look.word.length)
        }
    }

private fun Ink.style(
    paper: PaperInk,
    base: TextUnit,
) = SpanStyle(
    color = color?.let { Color(paper.of(it)) } ?: Color.Unspecified,
    fontSize = base * (if (raise == 0) size else size * RAISED),
    fontWeight = FontWeight.Bold.takeIf { isBold },
    fontStyle = FontStyle.Italic.takeIf { isItalic },
    background = back?.let { Color(paper.of(it)) } ?: Color.Unspecified,
    baselineShift =
        when {
            raise > 0 -> BaselineShift.Superscript
            raise < 0 -> BaselineShift.Subscript
            else -> null
        },
    textDecoration =
        TextDecoration.combine(
            listOfNotNull(
                TextDecoration.Underline.takeIf { isUnderlined },
                TextDecoration.LineThrough.takeIf { isStruck },
            ),
        ),
)

private val ALIGN =
    mapOf(
        Side.START to TextAlign.Start,
        Side.CENTER to TextAlign.Center,
        Side.END to TextAlign.End,
        Side.BOTH to TextAlign.Justify,
    )
private const val LETTERS = 16
private const val CELL = 14
private const val RAISED = 0.7f
internal val SIZES = listOf(1.6f, 1.35f, 1.2f, 1.1f)
