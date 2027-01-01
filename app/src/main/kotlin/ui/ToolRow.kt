package com.cleanzip.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** What can be done with the chosen things. */
class Tool(
    @param:DrawableRes val icon: Int,
    val word: String,
    val onPress: () -> Unit,
)

/** All tools in one straight line near the thumb, equally wide. */
@Composable
fun ColumnScope.ToolRow(tools: List<Tool>) =
    Row(
        Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = Size.contentMax)
            .fillMaxWidth()
            .padding(Space.l, Space.xs),
    ) { tools.forEach { OneTool(it, Modifier.weight(1f)) } }

@Composable
private fun OneTool(
    tool: Tool,
    modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier
            .givesWay(touch)
            .clip(ControlShape)
            .clickable(touch, LocalIndication.current, role = Role.Button, onClick = tool.onPress)
            .heightIn(min = Size.mainButton)
            .padding(Space.hair, Space.xs),
        Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        val color = MaterialTheme.colorScheme.secondary
        PlainIcon(tool.icon, color)
        val style = MaterialTheme.typography.labelMedium
        // A long word becomes smaller, and the icons still stand on one line
        Box(Modifier.heightIn(min = with(LocalDensity.current) { style.lineHeight.toDp() }), Alignment.Center) {
            Text(
                tool.word,
                color = color,
                autoSize = TextAutoSize.StepBased(SMALLEST, style.fontSize, 1.sp),
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = style,
            )
        }
    }
}

private val SMALLEST = 9.sp
