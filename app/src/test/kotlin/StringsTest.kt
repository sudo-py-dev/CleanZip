package com.cleanfolder.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Lint looks for missing words too. This one also compares what is filled into them. */
class StringsTest {
    private fun read(folder: String): Map<String, List<String>> {
        val files =
            listOf(
                "main",
                "github",
                "play",
            ).flatMap { File("src/$it/res/$folder").listFiles().orEmpty().toList() }
        val text = files.filter { "<string" in it.readText() }.joinToString { it.parentFile?.parent + it.readText() }
        return Regex("<(string|plurals) name=\"(\\w+)\"([^>]*)>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL)
            .findAll(text)
            .filter { "translatable" !in it.groupValues[3] }
            .associate { found ->
                val filled = Regex("%\\d\\$[sd]").findAll(found.groupValues[4]).map { it.value }
                found.groupValues[2] to filled.toSortedSet().toList()
            }
    }

    @Test
    fun `no text is missing in Hebrew`() = assertEquals(read("values"), read("values-iw"))
}
