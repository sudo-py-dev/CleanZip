package com.cleanfolder.app.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import com.cleanfolder.app.desk.Marks
import org.json.JSONArray
import java.io.File

/** The last pages, for the newest files. Who wants no history has none of this either. */
class SavedMarks(
    private val saved: SharedPreferences,
    private val isWanted: () -> Boolean,
) : Marks {
    override fun find(file: File) = all().firstOrNull { it.first == file.path }?.second ?: 0

    override fun keep(
        file: File,
        page: Int,
    ) {
        val others = all().filter { it.first != file.path }
        // The first page needs no mark
        val next = if (page > 0 && isWanted()) listOf(file.path to page) + others else others
        val all = JSONArray()
        next.take(MOST).forEach { (path, at) -> all.put(path).put(at) }
        saved.edit { putString(PAGES, all.toString()) }
    }

    fun clear() = saved.edit { clear() }

    private fun all(): List<Pair<String, Int>> {
        val all = JSONArray(saved.getString(PAGES, null) ?: return emptyList())
        return List(all.length() / 2) { all.getString(it * 2) to all.getInt(it * 2 + 1) }
    }

    private companion object {
        const val PAGES = "pages"
        const val MOST = 100
    }
}
