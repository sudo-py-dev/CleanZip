package com.cleanfolder.app.opening

import com.cleanfolder.app.office.OfficeFiles
import java.io.File

/** What comes after a touch on a file. */
sealed interface Step {
    class Start(
        val type: String,
        val app: String,
    ) : Step

    class Ask(
        val type: String,
        val apps: List<OpenerApp>,
    ) : Step

    /** Nobody knows what it is, or no app opens it. */
    class Unknown(
        val hasNoApp: Boolean,
    ) : Step

    /** It can be read and written here. */
    data object Text : Step

    /** It can be read here. */
    data object Pdf : Step

    /** A file of Word, Excel or PowerPoint, which can be read here. */
    data object Office : Step

    /** An archive under a name that does not say so. */
    data object Archive : Step
}

/** Decides with which app a file opens. [chosen] are the apps that the person chose, by the ending of the file. */
class Opener(
    private val apps: Apps,
    private val chosen: () -> Map<String, String>,
) {
    /** [asks]: the person wants to choose now. [type] is what the person says that it is. */
    fun stepFor(
        file: File,
        asks: Boolean = false,
        type: String? = null,
    ): Step {
        val types = if (type != null) sequenceOf(type) else typesOf(file)
        val known = types.firstOrNull() ?: return Step.Unknown(hasNoApp = false)
        if (type == null && !asks) {
            if (known == ARCHIVE) return Step.Archive
            val own = endingOf(file.name)?.let { chosen()[it] }
            if (own != null && apps.find(own) != null) return Step.Start(known, own)
        }
        if (!asks) {
            if (type == null && OfficeFiles.knows(file.name)) return Step.Office
            types.forEach { each ->
                if (each == TEXT) return Step.Text
                if (each == PDF) return Step.Pdf
                if (each == ARCHIVE) return Step.Archive
                apps.usual(each)?.let { return Step.Start(each, it) }
            }
        }
        val (best, all) =
            types.map { it to apps.all(it) }.firstOrNull { it.second.isNotEmpty() }
                ?: return Step.Unknown(true)
        // One app is no question, unless the person asked
        return if (all.size == 1 && !asks) Step.Start(best, all.single().name) else Step.Ask(best, all)
    }

    /** The name first. When no app takes that, what is in the file can still be a text. */
    private fun typesOf(file: File) =
        sequence {
            val byName = typeByName(file.name)
            if (byName != null) yield(byName)
            val byContent = typeByContent(file)
            if (byContent != null && byContent != byName) yield(byContent)
        }
}
