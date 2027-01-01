package com.cleanfolder.app.settings

import com.cleanfolder.app.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** What was put into the app when it was built. */
@RunWith(RobolectricTestRunner::class)
class TextsTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun `what is new begins with this version`() {
        val news = newsIn(app.textOf("CHANGELOG.md"))
        assertEquals(BuildConfig.VERSION_NAME.substringBefore('-'), news.first().version)
        assertTrue(news.all { it.points.isNotEmpty() && it.points.none { point -> point.startsWith("-") } })
    }

    @Test
    fun `every part has its whole license`() = parts.forEach { assertTrue(it.name, app.textOf(it.file).length > 1_000) }

    @Test
    fun `the lines of a license flow, and no word is lost`() {
        assertEquals(listOf("one two", "- a\n- b", "end"), paragraphsOf("one\n  two\n \n- a\n- b\n\n\nend\n"))
        val text = app.textOf("unRAR.txt")
        assertEquals(
            text.split(Regex("\\s+")).filter {
                it.isNotEmpty()
            },
            paragraphsOf(text).flatMap { it.split(Regex("\\s+")) },
        )
    }

    @Test
    fun `each language is shown in its own words`() =
        assertEquals(listOf("English", "עברית"), languages.map(::languageName))
}
