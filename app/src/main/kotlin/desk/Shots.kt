package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.PictureCatcher
import com.cleanfolder.app.engine.Problem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The first photos of an archive, small. Without a password a locked one shows none. */
internal suspend fun Archives.pictures(
    inside: Inside,
    password: String?,
    io: CoroutineDispatcher,
    onShot: (Shot) -> Unit,
) {
    val photos = PictureCatcher.choose(inside.contents, inside.root.files.toSet())
    if (photos.isEmpty() || (password == null && photos.any { it.isLocked })) return
    withContext(io) {
        val context = currentCoroutineContext()
        val catcher = PictureCatcher(password, { context.isActive }) { index, picture -> onShot(Shot(index, picture)) }
        try {
            extract(inside.contents, password, photos, catcher)
        } catch (_: Problem) {
            // why: without pictures the archive is still open, and extracting it says what is wrong
        }
    }
}
