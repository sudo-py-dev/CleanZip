package com.cleanfolder.app.engine

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal const val SEAL = "AES/GCM/NoPadding"
internal const val TAG_BYTES = 16

/** What opens everything in the safe folder. It is only in the memory, and only while the folder is open. */
class SafeKey(
    internal val bytes: ByteArray,
) {
    /** Another one for each file and each use, so that no two things are ever closed with the same. */
    internal fun forUse(
        use: String,
        salt: ByteArray,
    ): SecretKeySpec {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(bytes, "HmacSHA256")) }
        mac.update(use.toByteArray())
        return SecretKeySpec(mac.doFinal(salt), "AES")
    }
}

/**
 * The lock of the safe folder. The key is made once and never changes. It lies here closed twice: with the password,
 * and with the rescue code. So another password needs no file to be written again.
 */
class SafeLock(
    private val home: File,
    /** So often is each try counted through. It makes guessing slow. */
    private val rounds: Int = ROUNDS,
) {
    private val file = home.resolve("lock")

    /** When one of the two is damaged, the other one still opens. */
    private val copies = listOf(file, home.resolve("lock-copy"))

    val isMade get() = copies.any { it.isFile }

    fun make(password: String): SafeKey {
        if (isMade) throw Problem.CannotWrite()
        if (!home.isDirectory && !home.mkdirs()) throw Problem.CannotWrite()
        val key = SafeKey(random(KEY_BYTES))
        save(mapOf(PASSWORD to close(key, password), CHECK to markOf(key)))
        return key
    }

    /** Null when it is the wrong one. */
    fun open(password: String) = open(PASSWORD, password)

    fun openWithCode(code: String) = open(CODE, RescueCode.plain(code))

    /** The old password opens nothing any more. */
    fun changePassword(
        key: SafeKey,
        password: String,
    ) = save(read() + (PASSWORD to close(key, password)))

    /** False until the person has written one down. */
    val hasCode get() = CODE in read()

    /** From now on [code] opens it, and no earlier one. */
    fun keepCode(
        key: SafeKey,
        code: String,
    ) = save(read() + (CODE to close(key, RescueCode.plain(code))))

    /** It is the key of this safe folder, and not of an older one. */
    fun fits(key: SafeKey) = read()[CHECK] == markOf(key)

    private fun markOf(key: SafeKey) = "1 " + key.forUse("mark", ByteArray(0)).encoded.toText()

    private fun open(
        name: String,
        secret: String,
    ): SafeKey? = copies.map(::read).distinct().firstNotNullOfOrNull { all -> all[name]?.let { openWith(it, secret) } }

    private fun close(
        key: SafeKey,
        secret: String,
    ): String {
        val salt = random(SALT_BYTES)
        val cipher = Cipher.getInstance(SEAL).apply { init(Cipher.ENCRYPT_MODE, stretched(secret, salt, rounds)) }
        return listOf("$rounds", salt.toText(), cipher.iv.toText(), cipher.doFinal(key.bytes).toText())
            .joinToString(" ")
    }

    private fun openWith(
        line: String,
        secret: String,
    ): SafeKey? =
        try {
            val (rounds, salt, iv, closed) = line.split(' ')
            // Who changes this file must not be able to keep the phone busy for ever
            val count = rounds.toInt().also { require(it in 1..MOST_ROUNDS) }
            val cipher = Cipher.getInstance(SEAL)
            val spec = GCMParameterSpec(TAG_BYTES * Byte.SIZE_BITS, iv.toBytes())
            cipher.init(Cipher.DECRYPT_MODE, stretched(secret, salt.toBytes(), count), spec)
            SafeKey(cipher.doFinal(closed.toBytes()))
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }

    private fun read() = copies.map(::read).firstOrNull { it.isNotEmpty() }.orEmpty()

    /** The first line says what it is, and then there is one for each way in. */
    private fun read(copy: File): Map<String, String> {
        val lines =
            try {
                if (copy.isFile && copy.length() < MOST_BYTES) copy.readLines() else emptyList()
            } catch (_: IOException) {
                emptyList()
            }
        if (lines.firstOrNull() != TITLE) return emptyMap()
        return lines.drop(1).filter { ' ' in it }.associate { it.substringBefore(' ') to it.substringAfter(' ') }
    }

    /** Whole or not at all: each one is written beside, and then takes the place of the old one. */
    private fun save(ways: Map<String, String>) {
        val text = (listOf(TITLE) + ways.map { (name, line) -> "$name $line" }).joinToString("\n")
        copies.forEach { copy ->
            val half = copy.resolveSibling("${copy.name}$HALF")
            try {
                FileOutputStream(half).use {
                    it.write(text.toByteArray())
                    it.fd.sync()
                }
                if (!half.renameTo(copy)) throw Problem.CannotWrite()
            } catch (_: IOException) {
                throw Problem.CannotWrite()
            } finally {
                half.delete()
            }
        }
    }

    companion object {
        const val SHORTEST = 6
        internal const val HALF = ".half"
        private const val TITLE = "CleanFolder safe 1"
        private const val PASSWORD = "password"
        private const val CODE = "code"
        private const val CHECK = "mark"
        private const val ROUNDS = 600_000
        private const val MOST_ROUNDS = 5_000_000
        private const val KEY_BYTES = 32
        private const val SALT_BYTES = 16
        private const val MOST_BYTES = 10_000L

        internal fun random(count: Int) = ByteArray(count).also { SecureRandom().nextBytes(it) }

        /** In signs that each Android understands in the same way, whatever letters the password has. */
        private fun stretched(
            secret: String,
            salt: ByteArray,
            rounds: Int,
        ): SecretKeySpec {
            val plain =
                Normalizer
                    .normalize(
                        secret,
                        Normalizer.Form.NFKC,
                    ).toByteArray()
                    .joinToString("") { "%02x".format(it) }
            val spec = PBEKeySpec(plain.toCharArray(), salt, rounds, KEY_BYTES * Byte.SIZE_BITS)
            return SecretKeySpec(
                SecretKeyFactory.getInstance("PBKDF2withHmacSHA256").generateSecret(spec).encoded,
                "AES",
            )
        }

        private fun ByteArray.toText() = Base64.getEncoder().encodeToString(this)

        private fun String.toBytes() = Base64.getDecoder().decode(this)
    }
}
