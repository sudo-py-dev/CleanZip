package com.cleanfolder.app.fill

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.FillLine
import com.cleanfolder.app.files.Spare
import com.cleanfolder.app.ui.theme.KindColors

/** What can go and has files to look at. */
internal enum class Can(
    val line: FillLine,
    val spare: Spare?,
    @param:DrawableRes val icon: Int,
    val color: Color,
    val title: Int,
    val about: Int,
) {
    DOUBLES(
        FillLine.Doubles,
        null,
        R.drawable.ic_copy,
        KindColors.archive,
        R.string.double_files,
        R.string.one_stays,
    ),
    INSTALLERS(Spare.INSTALLERS, R.drawable.ic_android, KindColors.app, R.string.installers, R.string.installers_about),
    LEFTOVERS(Spare.LEFTOVERS, R.drawable.ic_broom, KindColors.rest, R.string.leftovers, R.string.leftovers_about),
    DOWNLOADS(
        Spare.DOWNLOADS,
        R.drawable.ic_download,
        KindColors.music,
        R.string.old_downloads,
        R.string.old_downloads_about,
    ),
    OLD(Spare.OLD, R.drawable.ic_clock_old, KindColors.movie, R.string.old_files, R.string.old_files_about),
    HUGE(FillLine.Huge, null, R.drawable.ic_top, KindColors.pdf, R.string.big_files, R.string.big_files_about),
    ;

    constructor(spare: Spare, icon: Int, color: Color, title: Int, about: Int) :
        this(FillLine.Can(spare), spare, icon, color, title, about)
}
