package com.cleanfolder.app.write

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

/** The words as they look. A link says where it leads, and goes nowhere by itself. */
@Composable
internal fun List<Words>.styled(onLink: (String) -> Unit): AnnotatedString {
    val colors = MaterialTheme.colorScheme
    val linkStyle = TextLinkStyles(SpanStyle(colors.secondary, textDecoration = TextDecoration.Underline))
    return buildAnnotatedString {
        this@styled.forEach { words ->
            val style =
                SpanStyle(
                    fontWeight = FontWeight.Bold.takeIf { words.isBold },
                    fontStyle = FontStyle.Italic.takeIf { words.isItalic },
                    fontFamily = FontFamily.Monospace.takeIf { words.isCode },
                    textDecoration = TextDecoration.LineThrough.takeIf { words.isStruck },
                    background = if (words.isCode) colors.secondaryContainer else SpanStyle().background,
                )
            val link = words.link?.takeIf(::isAddress)
            if (link == null) {
                withStyle(style) { append(words.text) }
            } else {
                withLink(LinkAnnotation.Clickable(link, linkStyle) { onLink(link) }) {
                    withStyle(style) { append(words.text) }
                }
            }
        }
    }
}
