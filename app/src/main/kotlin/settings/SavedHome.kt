package com.cleanfolder.app.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanfolder.app.desk.Home
import com.cleanfolder.app.desk.KeptHome
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Sight
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File

/** The last count of the main screen. It stays on this phone. */
class SavedHome(
    private val saved: SharedPreferences,
) : KeptHome {
    override var home: Home?
        get() =
            try {
                saved.getString(HOME, null)?.let { read(JSONObject(it)) }
            } catch (_: JSONException) {
                null // another version wrote it, and it is counted again anyway
            }
        set(home) = saved.edit { putString(HOME, home?.let { write(it) }?.toString()) } // why: it is the store itself

    private fun write(home: Home) =
        JSONObject()
            .put(FREE, home.free)
            .put(APPS, home.apps)
            .put(APP_SIZE, home.appSize)
            .put(DOWNLOADS, home.sight?.downloads)
            .put(
                SIZES,
                JSONObject(
                    home.sight
                        ?.sizes
                        .orEmpty()
                        .mapKeys { it.key.name },
                ),
            ).put(
                RECENT,
                JSONArray(
                    home.sight
                        ?.recent
                        .orEmpty()
                        .map { JSONArray(listOf(it.file.path, it.amount, it.time)) },
                ),
            )

    private fun read(all: JSONObject): Home {
        val sizes = all.getJSONObject(SIZES)
        val recent = all.getJSONArray(RECENT)
        val sight =
            Sight(
                Group.entries.filter { sizes.has(it.name) }.associateWith { sizes.getLong(it.name) },
                all.getLong(DOWNLOADS),
                List(recent.length()) { item(recent.getJSONArray(it)) },
            )
        val apps = if (all.isNull(APP_SIZE)) null else all.getLong(APP_SIZE)
        return Home(sight, all.getLong(FREE), all.getInt(APPS), apps)
    }

    private fun item(all: JSONArray): Item {
        val file = File(all.getString(0))
        return Item(file, Kind.of(file.name), all.getLong(1), all.getLong(2))
    }

    private companion object {
        const val HOME = "home"
        const val FREE = "free"
        const val APPS = "apps"
        const val APP_SIZE = "appSize"
        const val DOWNLOADS = "downloads"
        const val SIZES = "sizes"
        const val RECENT = "recent"
    }
}
