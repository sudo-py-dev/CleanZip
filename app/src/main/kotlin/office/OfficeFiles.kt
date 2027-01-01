package com.cleanfolder.app.office

import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.TextKind
import java.io.File
import java.io.IOException

/** It is closed for everybody without its password. */
class OfficeLocked : Exception()

/** An open file of an office. Its pictures are read out of it until it is closed. */
class OpenOffice(
    val office: Office,
    val shots: Shots = Shots.NONE,
    private val onClose: () -> Unit = {},
) : AutoCloseable {
    override fun close() = onClose()
}

/** Opens the files of Word, Excel, PowerPoint and LibreOffice. What is in a file decides, and not its name. */
object OfficeFiles {
    private const val BIGGEST = 100_000_000L

    /** What Apple makes is another thing, and nobody here reads it. */
    private val STRANGE = setOf("pages", "numbers", "key")
    private val ZIP = byteArrayOf('P'.code.toByte(), 'K'.code.toByte())
    private val RTF = "{\\rtf".toByteArray()

    /** Files with such a name open here. A CSV is a text. */
    fun knows(name: String) =
        Kind.of(name).let { it == Kind.WORDS || it == Kind.TABLE || it == Kind.SLIDES } &&
            TextKind.of(name) == null &&
            name.substringAfterLast('.').lowercase() !in STRANGE

    /** Throws an [IOException] when it is broken or of another kind, and [OfficeLocked] when it has a password. */
    fun open(file: File): OpenOffice {
        val head = ByteArray(8).also { bytes -> file.inputStream().use { it.read(bytes) } }
        val begins = { sign: ByteArray -> sign.indices.all { head[it] == sign[it] } }
        return try {
            when {
                begins(ZIP) -> parcel(Parcel(file))
                begins(Compound.SIGN) -> old(Compound(file))
                begins(RTF) -> {
                    if (file.length() > BIGGEST) throw IOException()
                    val (story, shots) = RtfReader(file.readBytes()).read()
                    OpenOffice(story, shots)
                }
                else -> throw IOException()
            }
        } catch (problem: OutOfMemoryError) {
            throw IOException(problem)
        } catch (problem: RuntimeException) {
            // A number in it leads to where nothing is
            throw IOException(problem)
        }
    }

    private fun parcel(parcel: Parcel): OpenOffice {
        var isOpen = false // why: a file that nobody can read is closed at once
        try {
            val kind =
                parcel
                    .links("")
                    .values
                    .firstOrNull { it.kind == "officeDocument" }
                    ?.way
                    .orEmpty()
            val office =
                when {
                    kind.startsWith("word/") || parcel.has("word/document.xml") -> WordReader(parcel).read()
                    kind.startsWith("xl/") || parcel.has("xl/workbook.xml") -> BookReader(parcel).read()
                    kind.startsWith("ppt/") || parcel.has("ppt/presentation.xml") -> SlideReader(parcel).read()
                    parcel.has("content.xml") -> odf(parcel)
                    else -> throw IOException()
                }
            isOpen = true
            return OpenOffice(office, parcel::bytes, parcel::close)
        } finally {
            if (!isOpen) parcel.close()
        }
    }

    private fun odf(parcel: Parcel): Office {
        val list = parcel.tree("META-INF/manifest.xml")
        if (list?.deep()?.any { it.name == "encryption-data" } == true) throw OfficeLocked()
        return OdfReader(parcel).read()
    }

    private fun old(file: Compound): OpenOffice =
        when {
            // A new file with a password lies inside an old one
            file.has("EncryptedPackage") -> throw OfficeLocked()
            file.has("WordDocument") -> OpenOffice(OldWord(file).read())
            file.has("Workbook") -> OpenOffice(OldBook(file).read())
            file.has("PowerPoint Document") -> OpenOffice(bare(OldSlides(file).read()))
            else -> throw IOException()
        }

    /** Words without a place get one: the first ones on top, and all others below. */
    private fun bare(slides: List<List<String>>): Show {
        if (slides.isEmpty()) throw IOException()
        val (wide, high) = 720f to 405f
        return Show(wide, high, slides.size, isBare = true) { at ->
            val lines = slides[at].flatMap { it.trim().split('\n') }
            val title = lines.take(1).map { SlideLine(listOf(Bit(it, Ink(isBold = true, size = 30f)))) }
            val size = (high * 0.7f / lines.size.coerceAtLeast(1) / 1.3f).coerceIn(7f, 20f)
            val rest = lines.drop(1).map { SlideLine(listOf(Bit(it, Ink(size = size))), before = size / 4) }
            Slide(
                null,
                listOfNotNull(
                    Thing(Place(30f, 20f, wide - 60, 70f), writing = Writing(title, Side.CENTER)),
                    Thing(Place(30f, 95f, wide - 60, high - 110), writing = Writing(rest)).takeIf { rest.isNotEmpty() },
                ).filter { lines.isNotEmpty() },
            )
        }
    }
}
