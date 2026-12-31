package com.cleanzip.app.settings

import android.content.Context
import androidx.core.content.edit
import com.cleanzip.app.engine.Choice
import com.cleanzip.app.engine.Format
import com.cleanzip.app.engine.Manner
import com.cleanzip.app.files.Look
import com.cleanzip.app.files.SortBy
import com.cleanzip.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsStoreTest {
    private val file = RuntimeEnvironment.getApplication().getSharedPreferences("test", Context.MODE_PRIVATE)

    @Test
    fun `every choice is kept`() {
        val chosen =
            Settings(
                Appearance.DARK,
                "iw",
                Extracting(ExtractTo.SAME, "/a", false, false, false, Manner(Choice.SKIP, true, true)),
                Format.SEVEN_ZIP,
                listOf("/a/b, c", "/d"),
                Listing(Look(SortBy.BIGGEST, true), false, false, FirstFolder.LAST, false),
                mapOf("pdf" to "com.a/com.a.Show", "txt" to "com.b/.Read"),
            )
        SettingsStore(file).change { chosen }
        assertEquals(chosen, SettingsStore(file).state.value)
    }

    @Test
    fun `a word from another version is the first choice`() {
        file.edit {
            putString("format", "RAR")
            putString("appearance", "PINK")
        }
        assertEquals(Settings(), SettingsStore(file).state.value)
    }
}
