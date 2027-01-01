package com.cleanfolder.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Size

/** Each kind has its own color, so a list is read without its words. */
@Composable
fun KindIcon(kind: Kind) =
    when (kind) {
        Kind.FOLDER -> Drawn(R.drawable.thing_folder)
        Kind.ARCHIVE -> Drawn(R.drawable.thing_archive)
        Kind.PHONE, Kind.CARD -> PlainIcon(kind.icon, MaterialTheme.colorScheme.secondary)
        Kind.PICTURE -> FileIcon(kind, KindColors.picture)
        Kind.MOVIE -> FileIcon(kind, KindColors.movie)
        Kind.MUSIC -> FileIcon(kind, KindColors.music)
        Kind.PDF -> FileIcon(kind, KindColors.pdf)
        Kind.WORDS -> FileIcon(kind, KindColors.words)
        Kind.TABLE -> FileIcon(kind, KindColors.table)
        Kind.SLIDES -> FileIcon(kind, KindColors.slides)
        Kind.BOOK -> FileIcon(kind, KindColors.book)
        Kind.CODE -> FileIcon(kind, KindColors.code)
        Kind.APP -> FileIcon(kind, KindColors.app)
        Kind.TEXT, Kind.OTHER -> FileIcon(kind, KindColors.other)
    }

@Composable
private fun Drawn(
    @DrawableRes picture: Int,
) = Image(painterResource(picture), null, Modifier.size(Size.kind))

@Composable
private fun FileIcon(
    kind: Kind,
    color: Color,
) = Icon(painterResource(kind.icon), null, Modifier.size(Size.kind), color)

/** One that is no file. */
@Composable
fun PlainIcon(
    @DrawableRes icon: Int,
    color: Color,
) = Icon(painterResource(icon), null, Modifier.size(Size.icon), color)
