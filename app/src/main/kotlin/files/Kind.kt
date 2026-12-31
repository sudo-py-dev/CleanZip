package com.cleanzip.app.files

import androidx.annotation.DrawableRes
import com.cleanzip.app.R
import com.cleanzip.app.engine.Heads
import com.cleanzip.app.engine.Names
import java.io.File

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
    MUSIC(
        R.drawable.ic_music,
        setOf(
            "mp3",
            "m4a",
            "wav",
            "ogg",
            "opus",
            "flac",
            "aac",
            "mid",
            "midi",
            "m4b",
            "mka",
            "amr",
            "wma",
            "aif",
            "aiff",
        ),
    ),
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

        /** The name first. Where that can mean more than one thing, the first bytes of the file. */
        fun of(file: File): Kind {
            val byName = of(file.name)
            return if (byName == OTHER && Names.isPackage(file.name) && Heads.isArchive(file)) ARCHIVE else byName
        }

        /** Looks into every file whose name says nothing. That takes a moment. */
        fun within(file: File): Kind {
            val byName = of(file.name)
            val isStrange = byName == OTHER && TextKind.of(file.name) == null && !Stuffing.isDocument(file.name)
            return if (isStrange && Heads.isArchive(file)) ARCHIVE else byName
        }
    }
}
