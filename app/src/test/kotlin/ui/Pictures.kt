package com.cleanfolder.app.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.cleanfolder.app.ui.theme.AppTheme
import com.cleanfolder.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

enum class Look(
    val phone: String,
    val dark: Boolean = false,
    val text: Float = 1f,
) {
    LIGHT("en-w411dp-h891dp-xhdpi"),
    SMALL_BIG_TEXT("iw-ldrtl-w320dp-h568dp-xhdpi", dark = true, text = 2f),
    DARK("en-w411dp-h891dp-xhdpi", dark = true),
    HEBREW("iw-ldrtl-w411dp-h891dp-xhdpi"),
    SMALL("en-w320dp-h568dp-xhdpi"),
    SIDEWAYS("en-w891dp-h411dp-land-xhdpi"),
    TABLET("en-w800dp-h1280dp-hdpi"),
    BIG_TEXT("en-w411dp-h891dp-xhdpi", text = 2f),
}

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Pictures(
    private val look: Look,
) {
    @get:Rule val compose = createComposeRule()

    /** [press] happens after it is open, for what only a press shows. */
    protected fun draw(
        name: String,
        press: (ComposeContentTestRule) -> Unit = {},
        screen: @Composable () -> Unit,
    ) {
        RuntimeEnvironment.setQualifiers(look.phone)
        RuntimeEnvironment.setFontScale(look.text)
        compose.mainClock.autoAdvance = false // why: a cursor never stops, and the test would wait for it
        val theme = if (look.dark) Appearance.DARK else Appearance.LIGHT
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(PHONE_BARS)) {
                AppTheme(theme) { screen() }
            }
        }
        compose.mainClock.advanceTimeBy(OPENED) // opening animations are over
        press(compose)
        // What was written is told only then, because the clock stands still
        repeat(2) {
            compose.runOnUiThread { Snapshot.sendApplyNotifications() }
            compose.mainClock.advanceTimeBy(OPENED / 2)
        }
        save(name)
        assertEquals("$name on $look", emptyList<String>(), compose.crooked().filterNot { it.startsWith(REPORT) })
    }

    /** One motion as pictures. */
    protected fun moments(name: String) =
        listOf(100, 200, 300, 1_400).forEach {
            compose.mainClock.advanceTimeBy(it.toLong())
            save("$name-$it")
        }

    private fun save(name: String) {
        val hasDialog = compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() // a sheet is one too
        val drawn = if (hasDialog) compose.onNode(isDialog()) else compose.onRoot()
        val picture = drawn.captureToImage().asAndroidBitmap()
        val file = File(System.getProperty("pictures"), "${look.name}/$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    companion object {
        private const val OPENED = 1_500L

        /** The crash report has names of code. They have no place where a line may end. */
        private const val REPORT = "\"App: "

        private val asked =
            System
                .getProperty("looks")
                .orEmpty()
                .split(",")
                .filter { it.isNotEmpty() }

        @JvmStatic
        @Parameters(name = "{0}")
        fun looks() = Look.entries.filter { asked.isEmpty() || it.name in asked }
    }
}
