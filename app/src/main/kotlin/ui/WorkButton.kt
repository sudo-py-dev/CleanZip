package com.cleanfolder.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** What the main button is now. [part] fills it from the start to the end, 0 to 1. Null: it is not at work. */
class ButtonJob(
    val text: String,
    @param:DrawableRes val icon: Int,
    val part: Float? = null,
    val isOn: Boolean = true,
    /** Under the [text], how far it is. */
    val about: String? = null,
    /** What a long press does, in words, and the press. */
    val held: Pair<String, () -> Unit>? = null,
    val onPress: () -> Unit,
)

/** One button that stays under the finger: Extract, then Stop while it fills, then Open. */
@Composable
fun WorkButton(
    job: ButtonJob,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val filled = gliding(job.part ?: 0f)
    val atWork by animateFloatAsState(if (job.part == null) 0f else 1f, Motion.calm(), label = "at work")
    val touch = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .givesWay(touch)
            .clip(ControlShape)
            .drawBehind {
                drawRect(if (job.isOn) lerp(colors.primary, colors.inversePrimary, atWork) else colors.inversePrimary)
                if (job.part == null) return@drawBehind
                val wide = size.width * filled.value
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f
                drawRect(colors.primary, Offset(start, 0f), size.copy(width = wide))
            }.combinedClickable(
                touch,
                ripple(),
                job.isOn,
                role = Role.Button,
                onLongClickLabel = job.held?.first,
                onLongClick = job.held?.second,
                onClick = job.onPress,
            ).heightIn(min = Size.mainButton),
        Alignment.Center,
    ) {
        AnimatedContent(
            job,
            contentKey = { it.icon },
            transitionSpec = {
                (fadeIn() + scaleIn(Motion.touch(), SMALL)) togetherWith (fadeOut() + scaleOut(targetScale = SMALL))
            },
            label = "words",
        ) { Words(it) }
    }
}

@Composable
private fun Words(job: ButtonJob) =
    Row(
        Modifier
            .then(if (job.about == null) Modifier else Modifier.fillMaxWidth())
            .padding(horizontal = Space.l, vertical = if (job.about == null) Space.m else Space.s),
        Arrangement.spacedBy(Space.s),
        Alignment.CenterVertically,
    ) {
        val ink = MaterialTheme.colorScheme.onPrimary
        Icon(painterResource(job.icon), null, Modifier.size(Size.icon), ink)
        Column {
            Text(
                job.text,
                color = ink,
                maxLines = if (job.about == null) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (job.about != null) {
                val style = MaterialTheme.typography.bodySmall
                Text(job.about, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, style = style)
            }
        }
    }

private const val SMALL = 0.8f
