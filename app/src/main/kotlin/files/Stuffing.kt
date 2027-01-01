package com.cleanfolder.app.files

import com.cleanfolder.app.engine.Names

/** What a storage is full of. */
enum class Stuffing {
    MOVIES,
    PICTURES,
    MUSIC,
    ARCHIVES,
    DOCUMENTS,
    OTHERS,
    ;

    companion object {
        private val documents =
            (
                "pdf doc docx docm dot dotx xls xlsx xlsm xltx ppt pptx pptm ppsx odt ods odp odg ott rtf txt md csv " +
                    "epub mobi azw3 fb2 djvu pages numbers key"
            ).split(' ').toSet()

        /** They cannot be shown in the app, but they are what they are. */
        private val movies = "mpg mpeg wmv flv f4v vob ogv 3g2 mts m2ts rmvb asf".split(' ').toSet()
        private val pictures = "avif tif tiff dng cr2 cr3 nef arw raf orf rw2 psd ico".split(' ').toSet()

        /** Some of them are a ZIP inside, but nobody wants to see that. */
        fun isDocument(name: String) = endingOf(name) in documents

        private fun endingOf(name: String) = name.substringAfterLast('.', "").lowercase()

        fun of(name: String) =
            when (Kind.of(name)) {
                Kind.MOVIE -> MOVIES
                Kind.PICTURE -> PICTURES
                Kind.MUSIC -> MUSIC
                Kind.ARCHIVE -> ARCHIVES
                else -> byEnding(name)
            }

        private fun byEnding(name: String) =
            when {
                isDocument(name) -> DOCUMENTS
                endingOf(name) in movies -> MOVIES
                endingOf(name) in pictures -> PICTURES
                Names.isPackage(name) -> ARCHIVES
                else -> OTHERS
            }
    }
}
