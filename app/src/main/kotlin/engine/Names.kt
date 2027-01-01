package com.cleanfolder.app.engine

import java.io.File

/** What the name of a file says about an archive. */
object Names {
    private const val TAR = ".tar"
    private val single = setOf("gz", "xz", "bz2", "lzma", "z", "zst")
    private val shortTars = setOf("tgz", "txz", "tbz", "tbz2", "tlz", "taz", "tzst", "crate")
    private val many =
        "rar zip 7z tar iso cab arj lzh lha wim jar cbr cbz cb7 cbt deb rpm cpio gem ova".split(' ').toSet()

    /** Archives under the name of what they are for. Another file can have it too, so its first bytes decide. */
    private val packages =
        (
            "skill mcpb dxt vsix xpi whl egg nupkg war ear aar ipa kmz oxt love pk3 osz sb3 3mf usdz " +
                "mcpack mcworld mcaddon mctemplate appx msix appxbundle msixbundle xap"
        ).split(' ').toSet()

    private val partOfRar = Regex("(.+)\\.part0*(\\d+)\\.rar", RegexOption.IGNORE_CASE)
    private val oldPart = Regex("(.+)\\.([rz])(\\d{2,})", RegexOption.IGNORE_CASE)
    private val numbered = Regex("(.+)\\.(\\d{3})")

    fun isArchive(name: String): Boolean {
        val ending = name.substringAfterLast('.', "").lowercase()
        val whole = numbered.matchEntire(name)?.groupValues?.get(1)
        return ending in many ||
            ending in single ||
            ending in shortTars ||
            oldPart.matches(name) ||
            (whole != null && isArchive(whole))
    }

    fun isPackage(name: String) = name.substringAfterLast('.', "").lowercase() in packages

    /** Trip.tar.gz.001 is a part of Trip.tar.gz. */
    fun whole(name: String) = numbered.matchEntire(name)?.groupValues?.get(1) ?: name

    /** With its dot. Of Trip.tar.gz it is all of .tar.gz, or a number before the last dot would hide the TAR. */
    fun endingOf(name: String): String {
        val last = name.substringAfterLast('.', "")
        if (last.isEmpty()) return ""
        val before = name.dropLast(last.length + 1).takeLast(TAR.length)
        return if (before.equals(TAR, true) && holdsTar(name)) "$before.$last" else ".$last"
    }

    /** Such a file holds one TAR, and the files are in there. */
    fun holdsTar(part: String): Boolean {
        val name = whole(part)
        val ending = name.substringAfterLast('.', "").lowercase()
        return ending in shortTars || (ending in single && name.substringBeforeLast('.').endsWith(TAR, true))
    }

    /** Only one of several files, by its name. The first part of an old split ZIP looks like a whole one. */
    fun isPart(name: String) = listOf(partOfRar, oldPart, numbered).any { it.matches(name) }

    /** The part to open, when a person taps another one of the same archive. */
    fun firstPart(file: File): File {
        val name = file.name
        val rar = partOfRar.matchEntire(name)
        val old = oldPart.matchEntire(name)
        val first =
            when {
                rar != null -> siblings(file).filter { it.isPartOf(rar.groupValues[1], 1) }.minByOrNull { it.name }
                old != null -> file.resolveSibling(old.groupValues[1] + if (old.isZip()) ".zip" else ".rar")
                numbered.matches(name) -> file.resolveSibling(name.dropLast(3) + "001")
                else -> file
            }
        return first?.takeIf { it.isFile } ?: file
    }

    private fun MatchResult.isZip() = groupValues[2].equals("z", ignoreCase = true)

    private fun siblings(file: File) =
        file.absoluteFile.parentFile
            ?.listFiles()
            .orEmpty()
            .asList()

    private fun File.isPartOf(
        whole: String,
        number: Int,
    ) = partOfRar.matchEntire(name)?.let { it.groupValues[1] == whole && it.groupValues[2].toIntOrNull() == number }
        ?: false

    /** Trip.part1.rar, Trip.tar.gz and Trip.7z.001 all become Trip. */
    fun folderFor(name: String): String {
        val whole = whole(name)
        val rar = partOfRar.matchEntire(whole)?.groupValues?.get(1)
        val bare = rar ?: if (isArchive(whole) || isPackage(whole)) whole.substringBeforeLast('.') else whole
        val clean = SafeName.of(if (holdsTar(whole)) bare.removeSuffix(TAR) else bare)
        return if (clean == name) "$clean files" else clean
    }

    /** Photos and films, which the opened archive shows as pictures. */
    fun isPicture(name: String) = name.substringAfterLast('.', "").lowercase() in pictures

    private val pictures = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
}
