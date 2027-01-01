package com.cleanfolder.app.fill

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.FillLine
import com.cleanfolder.app.desk.Filled
import com.cleanfolder.app.files.Stuffing
import com.cleanfolder.app.ui.theme.KindColors

/** One line, and one color in the bar at the top. */
internal class Share(
    val name: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    /** Null: it is not known yet. */
    val size: Long?,
    /** Null: it does not open. */
    val line: FillLine? = null,
    /** It can go, so it stands there, and here only in the bar. */
    val isBin: Boolean = false,
)

/** The biggest first, as soon as all is counted. Until then each keeps its place. */
@Composable
internal fun sharesOf(filled: Filled): List<Share> {
    val fill = filled.fill
    val names = Stuffing.entries.associateWith { stringResource(it.text) }
    val hidden = stringResource(if (filled.isPhone) R.string.apps_and_android else R.string.not_shown)
    val bin = stringResource(R.string.bin)
    return remember(fill, filled.apps, names, hidden) {
        val kinds =
            Stuffing.entries.mapNotNull {
                val size = fill.sums[it] ?: 0
                Share(names.getValue(it), it.icon, it.color, size, FillLine.Of(it)).takeIf { size > 0 }
            }
        val rest =
            listOfNotNull(
                Share(
                    hidden,
                    R.drawable.ic_apps,
                    KindColors.apps,
                    fill.hidden,
                    FillLine.Apps.takeIf { filled.isPhone },
                ).takeIf {
                    fill.hidden >
                        0
                },
                Share(bin, R.drawable.ic_delete, KindColors.bin, fill.bin, isBin = true).takeIf { fill.bin > 0 },
            )
        if (fill.isDone) (kinds + rest).sortedByDescending { it.size } else kinds
    }
}

private val Stuffing.text get() =
    when (this) {
        Stuffing.MOVIES -> R.string.videos
        Stuffing.PICTURES -> R.string.photos
        Stuffing.MUSIC -> R.string.music
        Stuffing.ARCHIVES -> R.string.archives
        Stuffing.DOCUMENTS -> R.string.documents
        Stuffing.OTHERS -> R.string.other_files
    }

private val Stuffing.icon get() =
    when (this) {
        Stuffing.MOVIES -> R.drawable.ic_movie
        Stuffing.PICTURES -> R.drawable.ic_image
        Stuffing.MUSIC -> R.drawable.ic_music
        Stuffing.ARCHIVES -> R.drawable.ic_archive
        Stuffing.DOCUMENTS -> R.drawable.ic_description
        Stuffing.OTHERS -> R.drawable.ic_file
    }

private val Stuffing.color get() =
    when (this) {
        Stuffing.MOVIES -> KindColors.movie
        Stuffing.PICTURES -> KindColors.picture
        Stuffing.MUSIC -> KindColors.music
        Stuffing.ARCHIVES -> KindColors.archive
        Stuffing.DOCUMENTS -> KindColors.pdf
        Stuffing.OTHERS -> KindColors.rest
    }
