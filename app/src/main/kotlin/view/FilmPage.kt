package com.cleanfolder.app.view

import android.text.format.DateUtils
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Detail
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.ChangingIcon
import com.cleanfolder.app.ui.KindIcon
import com.cleanfolder.app.ui.SideButton
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** The first picture of a video, and the video itself in its place. Null: another page is looked at. */
@Composable
internal fun FilmPage(
    item: Item,
    film: Film?,
    showsTools: Boolean,
    onTouch: () -> Unit,
    onOpenWith: (() -> Unit)?,
) {
    if (film?.isBroken == true) return CannotShow(R.string.no_film, item.kind, onTouch, onOpenWith)
    val first = pictureOf(item, Detail.SCREEN)
    val touch = Modifier.pointerInput(onTouch) { detectTapGestures { onTouch() } }
    Box(Modifier.fillMaxSize().then(touch), Alignment.Center) {
        if (first != null && (film == null || film.shape == 0f)) {
            val shown = remember(first) { first.asImageBitmap() }
            val name = stringResource(R.string.video_named, item.file.name)
            Image(shown, name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        if (film == null) return@Box
        if (film.isOn) Screen(film)
        AnimatedVisibility(showsTools || !film.isPlaying, enter = fadeIn(), exit = fadeOut()) { PlayButton(film) }
    }
}

@Composable
private fun Screen(film: Film) {
    val activity = LocalActivity.current
    LifecycleResumeEffect(film) {
        // Who leaves the app hears nothing more. Who only turns the phone wants it to go on
        onPauseOrDispose { if (activity?.isChangingConfigurations != true) film.pause() }
    }
    val size = if (film.shape > 0) Modifier.aspectRatio(film.shape) else Modifier.fillMaxSize()
    AndroidEmbeddedExternalSurface(if (film.isPlaying) size.keepScreenOn() else size, isOpaque = false) {
        onSurface { surface, _, _ ->
            film.showOn(surface)
            surface.onDestroyed { film.showOn(null) }
        }
    }
}

@Composable
private fun PlayButton(film: Film) {
    val (icon, name) =
        if (film.isPlaying) R.drawable.ic_pause to R.string.pause else R.drawable.ic_play to R.string.play
    Box(
        Modifier
            .size(Size.picture)
            .clip(CircleShape)
            .background(KindColors.shade)
            .clickable(onClick = film::turn),
        Alignment.Center,
    ) { ChangingIcon(icon, stringResource(name), Modifier.size(Size.badge), KindColors.onShade) }
}

/** Where the video is. Time runs from left to right in every language, as on every player. */
@Composable
internal fun FilmTime(
    position: Int,
    length: Int,
    onSeek: (Int) -> Unit,
) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.l),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        val now = timeText(position)
        Text(now, style = MaterialTheme.typography.labelMedium)
        val white = LocalContentColor.current
        val name = stringResource(R.string.place_in_video)
        val place = remember(length) { SliderState(position.toFloat(), trackRange = 0f..length.toFloat()) }
        LaunchedEffect(place, position) { place.value = position.toFloat() }
        Slider(
            place,
            {
                place.value = it
                onSeek(it.toInt())
            },
            Modifier.weight(1f).semantics { contentDescription = name },
            colors =
                SliderDefaults.colors(
                    thumbColor = white,
                    activeTrackColor = white,
                    inactiveTrackColor = white.copy(alpha = QUIET),
                ),
        )
        Text(timeText(length), style = MaterialTheme.typography.labelMedium)
    }
}

private fun timeText(millis: Int) = DateUtils.formatElapsedTime(millis / DateUtils.SECOND_IN_MILLIS)

/** Another app can perhaps do more. */
@Composable
internal fun CannotShow(
    @StringRes text: Int,
    kind: Kind,
    onTouch: () -> Unit,
    onOpenWith: (() -> Unit)?,
) = BoxWithConstraints(
    Modifier
        .fillMaxSize()
        .pointerInput(onTouch) { detectTapGestures { onTouch() } }
        .safeDrawingPadding()
        .padding(top = Size.bar, bottom = Size.viewFoot),
    Alignment.Center,
) {
    val isRoomy = maxHeight >= Size.roomyMiddle / 2
    Centered(Modifier.widthIn(max = Size.contentMax)) {
        if (isRoomy) KindIcon(kind)
        Text(stringResource(text), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (onOpenWith != null) SideButton(R.drawable.ic_apps, stringResource(R.string.open_with), onOpenWith)
    }
}

private const val QUIET = 0.35f
