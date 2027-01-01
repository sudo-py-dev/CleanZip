package com.cleanfolder.app.settings

import android.content.Context
import com.cleanfolder.app.engine.Speed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SavedSpeedTest {
    private val saved = RuntimeEnvironment.getApplication().getSharedPreferences("benchmark", Context.MODE_PRIVATE)

    @Test
    fun `the last speed is still there after the app was closed`() {
        assertNull(SavedSpeed(saved).speed)
        SavedSpeed(saved).speed = Speed(5, 9)
        assertEquals(Speed(5, 9), SavedSpeed(saved).speed)
    }
}
