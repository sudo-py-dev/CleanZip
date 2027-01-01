package com.cleanfolder.app.compress

import com.cleanfolder.app.engine.Amount
import com.cleanfolder.app.engine.Contents
import com.cleanfolder.app.engine.Names
import java.io.File

/** What goes into a new archive. */
class Stuff(
    /** The name that the new archive has at first. */
    val name: String,
    /** Where the new archive goes. */
    val folder: File,
    /** The folder or the archive that all of it is in. */
    val from: String,
    /** Its size is null while it is counted, or when it cannot be. */
    val files: Int,
    val size: Long?,
    /** Files of the phone. None: it is all in another archive. */
    val sources: List<File> = emptyList(),
    /** The other archive has a password. */
    val wasLocked: Boolean = false,
) {
    val isArchive get() = sources.isEmpty()
}

/** Files that a person chose. All of them are in one folder. */
fun stuffOf(
    sources: List<File>,
    amount: Amount?,
): Stuff {
    val folder = sources.first().absoluteFile.parentFile ?: File("/")
    return Stuff(nameFor(sources), folder, folder.name, amount?.files ?: sources.size, amount?.bytes, sources)
}

/** All that is in [archive]. The new archive goes into [folder]. */
fun stuffOf(
    archive: File,
    contents: Contents,
    folder: File,
) = Stuff(
    Names.folderFor(archive.name),
    folder,
    archive.name,
    contents.files.size,
    contents.size,
    wasLocked = contents.isLocked,
)

/** One file gives its name to the archive, several the one of their folder. */
private fun nameFor(sources: List<File>): String {
    val one =
        sources.singleOrNull() ?: return sources
            .first()
            .parentFile
            ?.name
            .orEmpty()
    return if (one.isDirectory) one.name else one.nameWithoutExtension.ifEmpty { one.name }
}
