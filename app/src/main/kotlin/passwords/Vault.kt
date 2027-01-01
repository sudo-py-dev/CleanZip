package com.cleanfolder.app.passwords

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Closes small private things, such as a password, before they are saved. The [key] stays in the phone's own safe. */
class Vault(
    private val key: () -> SecretKey = { phoneKey() },
) {
    fun close(open: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(KIND).apply { init(Cipher.ENCRYPT_MODE, key()) }
        return cipher.iv + cipher.doFinal(open)
    }

    /**
     * Null: it was changed, or it comes from another phone. Say so and ask for it again. Never write over it by
     * yourself, because the key can also be out of reach only for a moment.
     */
    fun open(closed: ByteArray): ByteArray? =
        try {
            require(closed.size > IV_BYTES)
            val iv = GCMParameterSpec(TAG_BITS, closed, 0, IV_BYTES)
            val cipher = Cipher.getInstance(KIND).apply { init(Cipher.DECRYPT_MODE, key(), iv) }
            cipher.doFinal(closed, IV_BYTES, closed.size - IV_BYTES)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: ProviderException) {
            null // the safe of the phone does not answer
        }

    private companion object {
        const val KIND = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

/** Made once. It never leaves the phone, so what it closed must stay out of the backup. */
@Synchronized
private fun phoneKey(name: String = "private"): SecretKey {
    val safe = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (safe.getKey(name, null) as? SecretKey)?.let { return it }
    val use = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    val spec =
        KeyGenParameterSpec
            .Builder(name, use)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
    return KeyGenerator
        .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        .apply { init(spec) }
        .generateKey()
}
