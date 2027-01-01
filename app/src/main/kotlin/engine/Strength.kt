package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import net.sf.sevenzipjbinding.IOutArchiveBase
import net.sf.sevenzipjbinding.IOutFeatureSetEncryptHeader

/** Best is limited: with the dictionary of a computer a phone has no memory left, and ends the app. */
internal fun IOutArchiveBase.set(
    format: ArchiveFormat,
    level: Level,
    isLocked: Boolean,
    hidesNames: Boolean,
    cores: Int,
) {
    if (format == ArchiveFormat.TAR) return
    val strength = mapOf(Level.NONE to 0, Level.FAST to 1, Level.NORMAL to 5, Level.SMALLEST to 7)
    setProperty("x", strength.getValue(level).toString())
    val isSmallest = level == Level.SMALLEST
    if (format == ArchiveFormat.GZIP) return // it knows nothing else
    if (format == ArchiveFormat.ZIP) {
        setProperty("cu", "on") // names in every language
        if (isLocked) setProperty("em", "AES256")
        setProperty("mt", cores.toString())
    } else {
        if (level != Level.NONE) setProperty("d", if (isSmallest) "32m" else "8m")
        setProperty("mt", (if (isSmallest) 2 else cores.coerceAtMost(4)).toString())
        if (isLocked && this is IOutFeatureSetEncryptHeader) setHeaderEncryption(hidesNames)
    }
}
