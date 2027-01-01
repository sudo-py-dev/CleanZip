package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.PropID

/** What is known about an archive as a whole. */
class Facts(
    val format: String,
    val files: Int,
    val folders: Int,
    /** All files together, when they are out. */
    val size: Long,
    /** The archive on the phone, with all its parts. */
    val weight: Long,
    val isLocked: Boolean,
    /** Its files were compressed as one. That is smaller, and one file alone comes out slower. */
    val isSolid: Boolean,
    /** As the maker of the archive named them, such as LZMA2 or Deflate. */
    val methods: List<String>,
    val comment: String?,
)

/** Throws a [Problem]. */
fun Archives.facts(
    contents: Contents,
    password: String?,
): Facts =
    with(contents, password) { archive ->
        val methods =
            contents.files
                .asSequence()
                .mapNotNull { archive.getProperty(it.index, PropID.METHOD) as? String }
                .flatMap { it.split(' ') }
                .map { it.substringBefore(':') }
                .filter { it.isNotBlank() }
                .distinct()
                .take(MOST_METHODS)
                .toList()
        val tar = Names.holdsTar(contents.file.name)
        Facts(
            if (tar) {
                "TAR, ${Names.whole(
                    contents.file.name,
                ).substringAfterLast('.').uppercase()}"
            } else {
                titleOf(archive.archiveFormat)
            },
            contents.files.size,
            contents.entries.size - contents.files.size,
            contents.size,
            if (tar) weightOf(contents.file) else contents.weight,
            contents.files.any { it.isLocked },
            archive.getArchiveProperty(PropID.SOLID) == true,
            methods,
            (archive.getArchiveProperty(PropID.COMMENT) as? String)?.trim()?.take(MOST_COMMENT)?.ifEmpty { null },
        )
    }

private const val MOST_METHODS = 6
private const val MOST_COMMENT = 4_000

private fun titleOf(format: ArchiveFormat?) =
    when (format) {
        null -> "?"
        ArchiveFormat.SEVEN_ZIP -> "7z"
        ArchiveFormat.RAR5 -> "RAR 5"
        else -> format.name
    }
