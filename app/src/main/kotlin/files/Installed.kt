package com.cleanzip.app.files

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Process
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.IOException

/** How much room an app takes. [size] is all of it, with its [cache]. */
data class AppUse(
    val id: String,
    val name: String,
    val size: Long,
    val cache: Long,
)

/** The apps on this phone. Every function reads, so never on the main thread. */
interface Installed {
    /** The same version or a newer one is on the phone, so this file is not needed any more. */
    fun has(apk: File): Boolean = false

    /** The biggest first. Null: the person did not allow to see it. */
    fun sizes(): List<AppUse>? = null
}

object NothingInstalled : Installed

class PhoneInstalled(
    private val context: Context,
) : Installed {
    private val phone get() = context.packageManager

    override fun has(apk: File): Boolean {
        val file = phone.getPackageArchiveInfo(apk.path, 0) ?: return false
        val mine = versionOf(file.packageName) ?: return false
        return PackageInfoCompat.getLongVersionCode(mine) >= PackageInfoCompat.getLongVersionCode(file)
    }

    private fun versionOf(id: String): PackageInfo? =
        try {
            phone.getPackageInfo(id, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    override fun sizes(): List<AppUse>? {
        if (!canSee()) return null
        val stats = context.getSystemService(StorageStatsManager::class.java)
        return phone
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .mapNotNull { app ->
                try {
                    val use = stats.queryStatsForPackage(app.storageUuid, app.packageName, Process.myUserHandle())
                    val size = use.appBytes + use.dataBytes // the cache is in the second
                    AppUse(app.packageName, app.loadLabel(phone).toString(), size, use.cacheBytes)
                } catch (_: IOException) {
                    null
                } catch (_: PackageManager.NameNotFoundException) {
                    null // it was removed meanwhile
                } catch (_: SecurityException) {
                    null // the access was taken back meanwhile
                }
            }.sortedByDescending { it.size }
    }

    /** "Usage access" in the settings of Android. No dialog can ask for it. */
    private fun canSee(): Boolean {
        val asked = context.getSystemService(AppOpsManager::class.java)
        val name = AppOpsManager.OPSTR_GET_USAGE_STATS
        val me = Process.myUid()
        val answer = asked.checkOpNoThrow(name, me, context.packageName)
        return answer == AppOpsManager.MODE_ALLOWED
    }
}
