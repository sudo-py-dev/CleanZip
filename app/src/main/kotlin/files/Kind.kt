package com.cleanfolder.app.files

import androidx.annotation.DrawableRes
import com.cleanfolder.app.R
import com.cleanfolder.app.engine.Heads
import com.cleanfolder.app.engine.Names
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
    WORDS(R.drawable.ic_words, setOf("doc", "docx", "docm", "dot", "dotx", "dotm", "odt", "ott", "rtf", "pages")),
    TABLE(
        R.drawable.ic_table,
        setOf("xls", "xlsx", "xlsm", "xlt", "xltx", "xltm", "ods", "ots", "csv", "tsv", "numbers"),
    ),
    SLIDES(
        R.drawable.ic_slides,
        setOf("ppt", "pptx", "pptm", "pps", "ppsx", "ppsm", "pot", "potx", "odp", "otp", "key"),
    ),
    BOOK(R.drawable.ic_book, setOf("epub", "mobi", "azw3", "fb2", "djvu")),
    TEXT(R.drawable.ic_file),
    CODE(R.drawable.ic_code),
    APP(R.drawable.ic_android, setOf("apk", "apks", "xapk", "apkm")),
    OTHER(R.drawable.ic_file),
    ;

    companion object {
        fun of(name: String): Kind {
            val ending = name.substringAfterLast('.', "").lowercase()
            return when {
                Names.isArchive(name) -> ARCHIVE
                Names.isPicture(name) -> PICTURE
                else -> entries.firstOrNull { ending in it.endings } ?: textOf(name) ?: OTHER
            }
        }

        private fun textOf(name: String) = TextKind.of(name)?.let { if (it.isCode) CODE else TEXT }

        /** The name first. Where that can mean more than one thing, the first bytes of the file. */
        fun of(file: File): Kind {
            val byName = of(file.name)
            return if (byName == OTHER && Names.isPackage(file.name) && Heads.isArchive(file)) ARCHIVE else byName
        }

        /** Looks into every file whose name says nothing. That takes a moment. */
        fun within(file: File): Kind {
            val byName = of(file.name)
            val isStrange = byName == OTHER && !Stuffing.isDocument(file.name)
            return if (isStrange && Heads.isArchive(file)) ARCHIVE else byName
        }
    }
}
