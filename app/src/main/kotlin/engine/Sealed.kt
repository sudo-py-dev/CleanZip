package com.cleanfolder.app.engine

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** What a closed file knows about itself. */
internal class Label(
    /** Contracts/House.pdf: where it stands in the safe folder. */
    val way: String,
    /** Where it was on the phone. */
    val home: String,
    val size: Long,
    val time: Long,
    val isFolder: Boolean,
)

/**
 * One closed file: what it begins with, its label, and then its bytes in blocks. Each block knows its number and if it
 * is the last one. So nobody can change, swap or cut anything without being noticed.
 */
internal object Sealed {
    private val start = "CFS1".toByteArray()
    private const val SALT_BYTES = 32
    private const val NONCE_BYTES = 12
    private const val BLOCK = 1 shl 18
    private const val MOST_IN_LABEL = 200_000

    fun writeLabel(
        label: Label,
        key: SafeKey,
        out: OutputStream,
    ): ByteArray {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val plain = ByteArrayOutputStream()
        DataOutputStream(plain).run {
            listOf(label.way, label.home).forEach {
                val bytes = it.toByteArray()
                writeInt(bytes.size)
                write(bytes)
            }
            writeLong(label.size)
            writeLong(label.time)
            writeBoolean(label.isFolder)
        }
        val closed = cipher(Cipher.ENCRYPT_MODE, key.forUse("label", salt), 0, true).doFinal(plain.toByteArray())
        DataOutputStream(out).run {
            write(start)
            write(salt)
            writeInt(closed.size)
            write(closed)
            flush()
        }
        return salt
    }

    /** Null when it is none of ours, or was changed. */
    fun labelOf(
        file: File,
        key: SafeKey,
    ): Label? =
        try {
            file.inputStream().buffered().use { readLabel(DataInputStream(it), key).first }
        } catch (_: IOException) {
            null
        }

    /** Gives the salt too. Throws an [IOException]. */
    private fun readLabel(
        input: DataInputStream,
        key: SafeKey,
    ): Pair<Label, ByteArray> {
        val begin = ByteArray(start.size).also(input::readFully)
        if (!begin.contentEquals(start)) throw IOException()
        val salt = ByteArray(SALT_BYTES).also(input::readFully)
        val size = input.readInt()
        if (size !in TAG_BYTES..MOST_IN_LABEL) throw IOException()
        val closed = ByteArray(size).also(input::readFully)
        val plain = opened(cipher(Cipher.DECRYPT_MODE, key.forUse("label", salt), 0, true), closed, size)
        val label =
            DataInputStream(ByteArrayInputStream(plain)).run {
                val words = List(2) { readWord() }
                Label(words[0], words[1], readLong(), readLong(), readBoolean())
            }
        return label to salt
    }

    private fun DataInputStream.readWord(): String {
        val size = readInt()
        if (size !in 0..available()) throw IOException()
        return String(ByteArray(size).also(::readFully))
    }

    /** False when [onRead] says stop. */
    fun write(
        input: InputStream,
        out: OutputStream,
        key: SafeKey,
        salt: ByteArray,
        onRead: (Int) -> Boolean,
    ): Boolean {
        val own = key.forUse("bytes", salt)
        // why: each block is read before the one in front of it is written, because only then it is known to be the last
        var now = input.block()
        var number = 0L
        while (true) {
            val next = if (now.size < BLOCK) ByteArray(0) else input.block()
            val isLast = next.isEmpty()
            out.write(cipher(Cipher.ENCRYPT_MODE, own, number, isLast).doFinal(now))
            if (!onRead(now.size)) return false
            if (isLast) return true
            now = next
            number++
        }
    }

    /** Gives each block to [onBlock], which says false to stop. Throws an [IOException] when anything was changed. */
    fun read(
        file: File,
        key: SafeKey,
        onBlock: (ByteArray) -> Boolean,
    ): Boolean =
        file.inputStream().buffered().use { input ->
            val data = DataInputStream(input)
            val (_, salt) = readLabel(data, key)
            val own = key.forUse("bytes", salt)
            generateSequence(0L) { it + 1 }.forEach { number ->
                val closed = data.block(BLOCK + TAG_BYTES)
                input.mark(1)
                val isLast = input.read() < 0
                input.reset()
                if (!onBlock(
                        opened(cipher(Cipher.DECRYPT_MODE, own, number, isLast), closed, closed.size),
                    )
                ) {
                    return false
                }
                if (isLast) return true
            }
            false
        }

    private fun opened(
        cipher: Cipher,
        closed: ByteArray,
        size: Int,
    ): ByteArray =
        try {
            cipher.doFinal(closed, 0, size)
        } catch (e: GeneralSecurityException) {
            throw IOException(e)
        }

    private fun cipher(
        way: Int,
        key: SecretKeySpec,
        number: Long,
        isLast: Boolean,
    ): Cipher {
        val nonce =
            ByteBuffer
                .allocate(NONCE_BYTES)
                .putInt(if (isLast) 1 else 0)
                .putLong(number)
                .array()
        val spec = GCMParameterSpec(TAG_BYTES * Byte.SIZE_BITS, nonce)
        return Cipher.getInstance(SEAL).apply {
            init(way, key, spec)
            updateAAD(start)
        }
    }

    /** As much as there is, up to [size]. */
    private fun InputStream.block(size: Int = BLOCK): ByteArray {
        val block = ByteArray(size)
        var filled = 0 // why: a stream gives as much as it likes
        while (filled < size) {
            val count = read(block, filled, size - filled)
            if (count < 0) break
            filled += count
        }
        return if (filled == size) block else block.copyOf(filled)
    }
}
