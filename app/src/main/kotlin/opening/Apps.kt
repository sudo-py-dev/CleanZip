package com.cleanfolder.app.opening

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri

/** An app that can open a file. [name] is where Android finds it. */
class OpenerApp(
    val name: String,
    val label: String,
    val icon: Bitmap,
)

/** The apps of this phone, by what they can open. Every function reads a little, so never on the main thread. */
interface Apps {
    fun all(type: String): List<OpenerApp>

    /** The one that Android opens such a file with, without a question. Its [OpenerApp.name], or null. */
    fun usual(type: String): String?

    /** Null when it is not on the phone any more. */
    fun find(name: String): OpenerApp?
}

class PhoneApps(
    private val context: Context,
) : Apps {
    private val phone get() = context.packageManager

    override fun all(type: String): List<OpenerApp> = namesFor(type).mapNotNull(::find)

    private fun namesFor(type: String): List<String> =
        phone
            .queryIntentActivities(asking(type), PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo }
            .filter { it.packageName != context.packageName && it.exported }
            .map(::nameOf)
            .distinct()

    override fun usual(type: String): String? {
        val found = phone.resolveActivity(asking(type), PackageManager.MATCH_DEFAULT_ONLY) ?: return null
        // Without a default it is Android's own question, and that is none of the apps
        return nameOf(found.activityInfo).takeIf { it in namesFor(type) }
    }

    override fun find(name: String): OpenerApp? {
        val place = ComponentName.unflattenFromString(name) ?: return null
        return try {
            val app = phone.getActivityInfo(place, 0)
            OpenerApp(name, app.loadLabel(phone).toString(), app.loadIcon(phone).small())
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun nameOf(app: ActivityInfo) = ComponentName(app.packageName, app.name).flattenToString()

    /** Nothing is opened with it, so the address leads nowhere. */
    private fun asking(type: String) =
        Intent(Intent.ACTION_VIEW).setDataAndType("content://${context.packageName}/file".toUri(), type)
}

/** Null when the app was removed meanwhile. */
internal fun Context.iconOf(id: String): Bitmap? =
    try {
        packageManager.getApplicationIcon(id).small()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

internal fun Drawable.small(): Bitmap = toBitmap(ICON, ICON)

private const val ICON = 144
