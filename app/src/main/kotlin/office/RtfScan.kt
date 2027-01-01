package com.cleanfolder.app.office

/** Cuts an RTF into its pieces: groups, orders, letters and bytes. */
internal class RtfScan(
    private val raw: ByteArray,
) {
    sealed interface Piece {
        data object Open : Piece

        data object Close : Piece

        /** \par or \fs24. */
        class Order(
            val name: String,
            val number: Int?,
        ) : Piece

        /** In the letters of its font. */
        class Letter(
            val byte: Byte,
        ) : Piece
    }

    private var at = 0 // why: it goes through the file

    fun pieces(): Sequence<Piece> =
        generateSequence { if (at >= raw.size) null else next() }.filter { it !is Piece.Order || it.name.isNotEmpty() }

    /** The bytes of a picture stand between the orders as they are. */
    fun skip(count: Int) {
        at = (at.toLong() + count).coerceIn(0, raw.size.toLong()).toInt()
    }

    private fun letter() = if (at < raw.size) (raw[at].toInt() and BYTE).toChar() else ' '

    private fun next(): Piece {
        val sign = letter()
        at++
        return when (sign) {
            '{' -> Piece.Open
            '}' -> Piece.Close
            '\\' -> order()
            '\r', '\n' -> Piece.Order("", null)
            else -> Piece.Letter(sign.code.toByte())
        }
    }

    private fun order(): Piece {
        val sign = letter()
        if (!sign.isAsciiLetter()) {
            at++
            return when (sign) {
                '\'' -> {
                    val code = String(raw, at, minOf(2, raw.size - at), Charsets.ISO_8859_1).toIntOrNull(16)
                    at += 2
                    if (code == null) Piece.Order("", null) else Piece.Letter(code.toByte())
                }
                '\\', '{', '}' -> Piece.Letter(sign.code.toByte())
                '\r', '\n' -> Piece.Order("par", null)
                else -> Piece.Order(sign.toString(), null)
            }
        }
        val name = word { it.isAsciiLetter() }
        val sign2 = if (letter() == '-') "-".also { at++ } else ""
        val number = (sign2 + word { it in '0'..'9' }).toIntOrNull()
        if (letter() == ' ') at++
        return Piece.Order(name, number)
    }

    private fun word(fits: (Char) -> Boolean): String {
        val start = at
        while (at < raw.size && fits(letter())) at++
        return String(raw, start, at - start, Charsets.ISO_8859_1)
    }

    private fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'

    private companion object {
        const val BYTE = 0xFF
    }
}
