package com.cleanfolder.app.engine

/** Opens the safe folder when the password is forgotten. A person writes it on paper. */
object RescueCode {
    /** No letter that looks like another one. */
    private const val LETTERS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val CODE_LETTERS = 24
    private const val IN_GROUP = 4

    /** 7KQM-20XA-... Nobody can guess it. */
    fun new() =
        SafeLock
            .random(CODE_LETTERS)
            .map { LETTERS[it.toInt() and (LETTERS.length - 1)] }
            .chunked(IN_GROUP)
            .joinToString("-") { it.joinToString("") }

    /** As a person reads it from paper: small letters, without lines, an O for a zero. */
    internal fun plain(typed: String) =
        typed
            .uppercase()
            .replace('O', '0')
            .replace('I', '1')
            .replace('L', '1')
            .filter { it in LETTERS }
}
