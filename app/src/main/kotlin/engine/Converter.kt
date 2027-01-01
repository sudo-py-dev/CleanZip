package com.cleanfolder.app.engine

import java.io.File

/**
 * Makes a new archive out of an old one, which stays as it is. Everything comes out into a hidden folder beside the new
 * one first, because no two kinds of archives hold their files in the same way.
 */
class Converter(
    private val extractor: Extractor,
    private val compressor: Compressor,
    private val halves: Halves,
) {
    /** The files of [contents] without [without], and with [more] in [into]. Null when it was stopped. */
    fun convert(
        contents: Contents,
        password: String?,
        recipe: Recipe,
        progress: Progress,
        without: Set<Int> = emptySet(),
        more: List<File> = emptyList(),
        into: String = "",
    ): Made? {
        val folder = recipe.target.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        val half = halves.begin(folder, recipe.target.name)
        try {
            if (!half.mkdir()) throw Problem.CannotWrite()
            val chosen = contents.entries.filter { it.index !in without }
            val outcome =
                extractor.extract(
                    Order(contents, chosen, half, password),
                    Alone(Stretch(progress, 0f, EXTRACTING)),
                )
            if (outcome.isStopped) return null
            val lost = outcome.broken.size + outcome.refused.size
            if (lost > 0) throw Problem.HasBroken(lost)
            val old = Thing.all(half.listFiles().orEmpty().sortedBy { it.name })
            return compressor.compress(
                recipe,
                Thing.join(old, Thing.all(more, into)),
                Stretch(progress, EXTRACTING, 1f),
            )
        } finally {
            halves.end(half)
        }
    }

    /** In a folder of its own nobody has to be asked. */
    private class Alone(
        progress: Progress,
    ) : Watcher,
        Progress by progress {
        override fun sameName(file: File) = Answer(Choice.KEEP_BOTH, isForAll = true)
    }

    private companion object {
        const val EXTRACTING = 0.3f
    }
}
