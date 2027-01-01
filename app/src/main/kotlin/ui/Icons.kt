package com.cleanfolder.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** The picture of a whole page that has nothing else to show. It floats only while something [isAtWork]. */
@Composable
fun BigIcon(
    @DrawableRes icon: Int,
    isAtWork: Boolean = false,
) = OnCircle(icon, if (isAtWork) Modifier.popsIn(icon).floats() else Modifier.popsIn(icon), isBig = true)

/** An icon on a soft circle. */
@Composable
fun OnCircle(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    isBig: Boolean = false,
) = Box(
    modifier
        .size(if (isBig) Size.medal else Size.touchMin)
        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
    Alignment.Center,
) { Icon(painterResource(icon), null, Modifier.size(if (isBig) Size.badge else Size.icon), color) }

@Composable
private fun Modifier.floats(): Modifier {
    val wave = tween<Float>(Motion.FLOAT_MILLIS)
    val time = rememberInfiniteTransition(label = "float")
    val up = time.animateFloat(-1f, 1f, infiniteRepeatable(wave, RepeatMode.Reverse), label = "up")
    return graphicsLayer { translationY = up.value * Space.xs.toPx() }
}

/** One icon that can become another one, such as the eye that closes. */
@Composable
fun ChangingIcon(
    @DrawableRes icon: Int,
    name: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) = AnimatedContent(
    icon,
    transitionSpec = {
        (fadeIn() + scaleIn(Motion.soft(), SMALL)) togetherWith (fadeOut() + scaleOut(targetScale = SMALL))
    },
    contentAlignment = Alignment.Center,
    label = "icon",
) { Icon(painterResource(it), name, modifier, tint) }

private const val SMALL = 0.8f
