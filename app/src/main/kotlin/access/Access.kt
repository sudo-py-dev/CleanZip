package com.cleanfolder.app.access

import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.net.toUri

/** Android 11 and newer have a switch for it in the settings. The older ones ask in a dialog. */
val asksInSettings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

/** The person can take it back at any time, so it is asked again each time. */
fun Context.canUseFiles(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        checkSelfPermission(WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

/** Opens the switch of this app, or the next page that this phone has. False: it has none. */
fun Context.openAccessPage(): Boolean {
    val own = "package:$packageName".toUri()
    val pages =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, own),
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
            )
        } else {
            emptyList()
        }
    return (pages + Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own)).any(::tryToOpen)
}

/** Opens a page of the web. False when no app can. */
fun Context.browse(page: String): Boolean = tryToOpen(Intent(Intent.ACTION_VIEW, page.toUri()))

/** False when no app on this phone can do it. */
fun Context.tryToOpen(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false // an app that answers, but not to us
    }
