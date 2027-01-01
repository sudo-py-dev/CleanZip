package com.cleanzip.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.cleanzip.app.R
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Size

/** Each kind has its own color, so a list is read without its words. */
@Composable
fun KindIcon(
    kind: Kind,
    /** On the cobalt cover of an open archive. */
    isOnCover: Boolean = false,
) = when (kind) {
    Kind.FOLDER -> Drawn(R.drawable.thing_folder)
    Kind.ARCHIVE -> Drawn(if (isOnCover) R.drawable.thing_archive_open else R.drawable.thing_archive)
    Kind.PHONE, Kind.CARD -> PlainIcon(kind.icon, MaterialTheme.colorScheme.secondary)
    Kind.PICTURE -> FileIcon(kind, KindColors.picture, isOnCover)
    Kind.MOVIE -> FileIcon(kind, KindColors.movie, isOnCover)
    Kind.MUSIC -> FileIcon(kind, KindColors.music, isOnCover)
    Kind.PDF -> FileIcon(kind, KindColors.pdf, isOnCover)
    Kind.WORDS -> FileIcon(kind, KindColors.words, isOnCover)
    Kind.TABLE -> FileIcon(kind, KindColors.table, isOnCover)
    Kind.SLIDES -> FileIcon(kind, KindColors.slides, isOnCover)
    Kind.BOOK -> FileIcon(kind, KindColors.book, isOnCover)
    Kind.CODE -> FileIcon(kind, KindColors.code, isOnCover)
    Kind.APP -> FileIcon(kind, KindColors.app, isOnCover)
    Kind.TEXT, Kind.OTHER -> FileIcon(kind, KindColors.other, isOnCover)
}

@Composable
private fun Drawn(
    @DrawableRes picture: Int,
) = Image(painterResource(picture), null, Modifier.size(Size.badge))

@Composable
private fun FileIcon(
    kind: Kind,
    color: Color,
    isOnCover: Boolean,
) {
    val shown = if (isOnCover) MaterialTheme.colorScheme.onPrimary else color
    Icon(painterResource(kind.icon), null, Modifier.size(Size.file), shown)
}

/** One that is no file. */
@Composable
fun PlainIcon(
    @DrawableRes icon: Int,
    color: Color,
) = Icon(painterResource(icon), null, Modifier.size(Size.icon), color)
