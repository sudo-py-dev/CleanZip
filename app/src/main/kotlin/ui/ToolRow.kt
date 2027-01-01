package com.cleanfolder.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** What can be done with the chosen things. */
class Tool(
    @param:DrawableRes val icon: Int,
    val word: String,
    val onPress: () -> Unit,
)

/** All tools in one straight line near the thumb, equally wide, and all words equally big. */
@Composable
fun ToolRow(tools: List<Tool>) =
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = Size.contentMax).fillMaxWidth().padding(Space.l, Space.xs)) {
            val style = MaterialTheme.typography.labelMedium
            val measurer = rememberTextMeasurer()
            val widest = tools.maxOf { measurer.measure(it.word, style, maxLines = 1).size.width }
            val room = with(LocalDensity.current) { (maxWidth / tools.size - Space.xs * 2).toPx() }
            val part = (room / widest).coerceAtMost(1f)
            val fitting = style.copy(fontSize = style.fontSize * part, lineHeight = style.lineHeight * part)
            Row { tools.forEach { OneTool(it, fitting, Modifier.weight(1f)) } }
        }
    }

@Composable
private fun OneTool(
    tool: Tool,
    style: TextStyle,
    modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier
            .givesWay(touch)
            .clip(ControlShape)
            .clickable(touch, LocalIndication.current, role = Role.Button, onClick = tool.onPress)
            .heightIn(min = Size.mainButton)
            .padding(vertical = Space.xs),
        Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        val color = MaterialTheme.colorScheme.secondary
        PlainIcon(tool.icon, color)
        Text(tool.word, color = color, maxLines = 1, softWrap = false, style = style)
    }
}
