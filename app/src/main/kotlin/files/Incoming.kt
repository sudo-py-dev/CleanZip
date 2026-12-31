package com.cleanzip.app.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import androidx.core.content.IntentCompat
import com.cleanzip.app.engine.Lent
import com.cleanzip.app.engine.Names
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** What comes from another app. [file] is the archive itself, when it lies in a folder of the phone. */
class Incoming(
    val file: File?,
    val lent: Lent,
)

/** The archive that another app opens with us or shares. Only a link of another app, never one to our own files. */
fun Context.linkIn(intent: Intent): Uri? {
    // Opened from the list of the last apps, long after that app lent it
    if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    val link =
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
    // `host` and not `authority`, which can hide our name behind "0@"
    return link?.takeIf { it.scheme == "content" && it.host != "$packageName.files" }
}

/** Asks the other app, so never on the main thread. Nothing that it says is trusted. */
fun Context.incoming(link: Uri): Incoming {
    val (name, size) = nameAndSize(link)
    val lent =
        Lent(name ?: "archive", size) {
            contentResolver.openInputStream(link) ?: throw FileNotFoundException()
        }
    return Incoming(fileOf(link)?.takeIf { Names.isArchive(it.name) }, lent)
}

private fun Context.nameAndSize(link: Uri): Pair<String?, Long?> =
    try {
        contentResolver.query(link, null, null, null, null)?.use { row ->
            if (!row.moveToFirst()) return@use null
            val name = row.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let(row::getString)
            val size = row.getColumnIndex(OpenableColumns.SIZE)
            name to if (size < 0 || row.isNull(size)) null else row.getLong(size)
        }
    } catch (_: RuntimeException) {
        null // why: whatever the other app does wrong, the file itself may still be fine
    } ?: (null to null)

/** Android knows which file is behind an open one. Null when it is not in a storage that people see. */
private fun Context.fileOf(link: Uri): File? =
    try {
        contentResolver.openFileDescriptor(link, "r")?.use { open ->
            val file = File(Os.readlink("/proc/self/fd/${open.fd}"))
            val isSeen = storages().any { file.startsWith(it) } && !file.path.contains("/Android/")
            file.takeIf { isSeen && it.canRead() && it.length() == open.statSize }
        }
    } catch (_: IOException) {
        null
    } catch (_: ErrnoException) {
        null
    } catch (_: RuntimeException) {
        null // why: the other app answers here, in its own way
    }
