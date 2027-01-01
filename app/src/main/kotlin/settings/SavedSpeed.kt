package com.cleanfolder.app.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanfolder.app.desk.LastSpeed
import com.cleanfolder.app.engine.Speed

/** How fast this phone was in the last benchmark. */
class SavedSpeed(
    private val saved: SharedPreferences,
) : LastSpeed {
    override var speed: Speed?
        get() {
            val compress = saved.getLong(COMPRESS, 0)
            val extract = saved.getLong(EXTRACT, 0)
            return if (compress > 0 && extract > 0) Speed(compress, extract) else null
        }
        set(speed) = // why: it is the store itself
            saved.edit {
                putLong(COMPRESS, speed?.compress ?: 0)
                putLong(EXTRACT, speed?.extract ?: 0)
            }

    private companion object {
        const val COMPRESS = "compress"
        const val EXTRACT = "extract"
    }
}
