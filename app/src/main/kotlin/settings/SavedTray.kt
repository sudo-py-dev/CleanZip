package com.cleanfolder.app.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanfolder.app.desk.KeptTray
import com.cleanfolder.app.desk.Tray
import org.json.JSONArray
import java.io.File

/** The files on their way, when Android closes the app before they are put down. */
class SavedTray(
    private val saved: SharedPreferences,
) : KeptTray {
    override var tray: Tray?
        get() {
            val paths = JSONArray(saved.getString(PATHS, null) ?: return null)
            return Tray(List(paths.length()) { File(paths.getString(it)) }, saved.getBoolean(IS_MOVE, false))
        }
        set(tray) = // why: it is the store itself
            saved.edit {
                clear()
                if (tray == null) return@edit
                putString(PATHS, JSONArray(tray.files.map { it.path }).toString())
                putBoolean(IS_MOVE, tray.isMove)
            }

    private companion object {
        const val PATHS = "paths"
        const val IS_MOVE = "isMove"
    }
}
