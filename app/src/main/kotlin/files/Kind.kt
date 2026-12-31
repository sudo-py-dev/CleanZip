package com.cleanzip.app.files

import androidx.annotation.DrawableRes
import com.cleanzip.app.R
import com.cleanzip.app.engine.Names

/** What a file is, as far as its name says. */
enum class Kind(
    @param:DrawableRes val icon: Int,
    private val endings: Set<String> = emptySet(),
) {
    PHONE(R.drawable.ic_phone),
    CARD(R.drawable.ic_sd_card),
    FOLDER(R.drawable.ic_folder),
    ARCHIVE(R.drawable.ic_archive),
    PICTURE(R.drawable.ic_image),
    MOVIE(R.drawable.ic_movie, setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v")),
    MUSIC(R.drawable.ic_music, setOf("mp3", "m4a", "wav", "ogg", "opus", "flac", "aac", "mid")),
    PDF(R.drawable.ic_pdf, setOf("pdf")),
    APP(R.drawable.ic_android, setOf("apk", "apks", "xapk", "apkm")),
    OTHER(R.drawable.ic_file),
    ;

    companion object {
        fun of(name: String): Kind {
            val ending = name.substringAfterLast('.', "").lowercase()
            return when {
                Names.isArchive(name) -> ARCHIVE
                Names.isPicture(name) -> PICTURE
                else -> entries.firstOrNull { ending in it.endings } ?: OTHER
            }
        }
    }
}
