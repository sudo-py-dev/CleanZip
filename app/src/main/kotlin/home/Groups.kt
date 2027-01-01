package com.cleanfolder.app.home

import com.cleanfolder.app.R
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.ui.theme.KindColors

/** What a [Group] is called, and its sign. */
val Group.text get() =
    when (this) {
        Group.RECENT -> R.string.recent
        Group.PICTURES -> R.string.photos
        Group.MOVIES -> R.string.videos
        Group.MUSIC -> R.string.music
        Group.DOCUMENTS -> R.string.documents
        Group.ARCHIVES -> R.string.archives
    }

internal val Group.icon get() =
    when (this) {
        Group.RECENT -> R.drawable.ic_history
        Group.PICTURES -> R.drawable.ic_image
        Group.MOVIES -> R.drawable.ic_movie
        Group.MUSIC -> R.drawable.ic_music
        Group.DOCUMENTS -> R.drawable.ic_description
        Group.ARCHIVES -> R.drawable.ic_archive
    }

internal val Group.color get() =
    when (this) {
        Group.RECENT -> KindColors.other
        Group.PICTURES -> KindColors.picture
        Group.MOVIES -> KindColors.movie
        Group.MUSIC -> KindColors.music
        Group.DOCUMENTS -> KindColors.words
        Group.ARCHIVES -> KindColors.archive
    }
