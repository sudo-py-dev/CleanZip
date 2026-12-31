package com.cleanzip.app.live

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cleanzip.app.R
import com.cleanzip.app.ui.givesWay
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** One of the tools: a small icon in the closed bar, and a round button with its word in the open one. */
class Tool(
    val word: String,
    val onClick: () -> Unit,
    /** What a person most likely wants now. It is white. */
    val isMain: Boolean = false,
    val isOn: Boolean = true,
    /** Has no place in the closed bar. */
    val isExtra: Boolean = false,
    /** Has no place in the open bar, because there is nothing to do for it. */
    val isShy: Boolean = false,
    val icon: @Composable () -> Unit,
)

internal const val GLASS = 0.18f
private const val OFF = 0.4f

/** [round] is how much of the circle is seen. */
@Composable
internal fun RoundTool(
    tool: Tool,
    isOpen: Boolean,
    round: () -> Float,
) {
    val colors = MaterialTheme.colorScheme
    val isWhite = tool.isMain && isOpen
    val ink by animateColorAsState(if (isWhite) colors.primary else colors.onPrimary, Motion.calm(), label = "ink")
    val glass = colors.onPrimary.copy(alpha = if (tool.isMain) 1f else GLASS)
    val back by animateColorAsState(glass, Motion.calm(), label = "back")
    val light = animateFloatAsState(if (tool.isOn) 1f else OFF, Motion.calm(), label = "light")
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(Size.tool)
            .givesWay(touch)
            .graphicsLayer { alpha = light.value }
            .clip(CircleShape)
            .drawBehind { drawCircle(back, size.minDimension / 2 * round().coerceIn(0f, 1f)) }
            .clickable(
                touch,
                ripple(),
                tool.isOn,
                role = Role.Button,
                onClick = tool.onClick,
            ).semantics { contentDescription = tool.word },
        Alignment.Center,
    ) { CompositionLocalProvider(LocalContentColor provides ink, content = tool.icon) }
}

/** The word under it. The button says it already to who cannot see it. */
@Composable
internal fun Word(
    text: String,
    align: TextAlign = TextAlign.Center,
) = Text(
    text,
    Modifier.clearAndSetSemantics { },
    MaterialTheme.colorScheme.onPrimary,
    autoSize = TextAutoSize.StepBased(SMALLEST, MaterialTheme.typography.labelMedium.fontSize, 1.sp),
    textAlign = align,
    maxLines = 1,
    style = MaterialTheme.typography.labelMedium,
)

private val SMALLEST = 9.sp

@Composable
internal fun PlainTool(icon: Int) = Icon(painterResource(icon), null)

/** A parcel with a small plus, as in WinRAR. */
@Composable
internal fun ParcelTool(bar: Color) =
    Box {
        // What parts the two is the color behind them: of the bar, or of the white circle
        val under = if (LocalContentColor.current == bar) MaterialTheme.colorScheme.onPrimary else bar
        Icon(painterResource(R.drawable.ic_package), null)
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(Space.xs, Space.xs)
                .size(Size.mark)
                .background(under, CircleShape),
            Alignment.Center,
        ) { Icon(painterResource(R.drawable.ic_badge_add), null) }
    }
