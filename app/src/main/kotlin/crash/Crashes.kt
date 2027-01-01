package com.cleanfolder.app.crash

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.core.net.toUri
import com.cleanfolder.app.R
import com.cleanfolder.app.settings.REPOSITORY

private const val LAST = "last"

/** The last report. It stays on the phone until the person deletes it, or the next one comes. */
class Crashes(
    context: Context,
) {
    private val saved = context.getSharedPreferences("crash", Context.MODE_PRIVATE)

    val last: String? get() = saved.getString(LAST, null)

    /** At once: the app ends in this moment. */
    fun keep(report: String) = saved.edit(commit = true) { putString(LAST, report) }

    fun forget() = saved.edit { remove(LAST) }
}

internal fun Context.copyReport(report: String) =
    getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText(getString(R.string.crash_report), report))

/** Opens the filled form. The person sends it. False when the phone has no browser. */
internal fun Context.openForm(report: String): Boolean {
    val form =
        "$REPOSITORY/issues/new"
            .toUri()
            .buildUpon()
            .appendQueryParameter("template", "crash_report.yml")
            .appendQueryParameter("report", report)
            .build()
    // Only a browser: the GitHub app opens the form empty
    val browser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER).setData(form)
    return try {
        startActivity(browser)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
