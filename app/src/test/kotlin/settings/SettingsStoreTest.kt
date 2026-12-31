package com.cleanzip.app.settings

import android.content.Context
import androidx.core.content.edit
import com.cleanzip.app.engine.Format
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
        val chosen = Settings(Appearance.DARK, "iw", ExtractTo.ASK, Format.SEVEN_ZIP, listOf("/a/b, c", "/d"))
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
