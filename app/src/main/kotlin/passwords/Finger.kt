package com.cleanfolder.app.passwords

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.core.content.edit
import com.cleanfolder.app.engine.SEAL
import com.cleanfolder.app.engine.SafeKey
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The quick way into the safe folder. A cipher works only after Android has seen the finger. */
interface Finger {
    /** The phone can do it, and the person has given it a finger. */
    val isReady: Boolean

    /** It opens the safe folder already. */
    val isOn: Boolean

    /** Null when it does not work. The password always does. */
    fun toClose(): Cipher?

    /** Null too when the person gave the phone another finger since then. */
    fun toOpen(): Cipher?

    fun keep(
        key: SafeKey,
        cipher: Cipher,
    )

    fun open(cipher: Cipher): SafeKey?

    fun forget()
}

internal object NoFinger : Finger {
    override val isReady = false
    override val isOn = false

    override fun toClose() = null

    override fun toOpen() = null

    override fun keep(
        key: SafeKey,
        cipher: Cipher,
    ) = Unit

    override fun open(cipher: Cipher) = null

    override fun forget() = Unit
}

/** Its key is in the chip of the phone and never leaves it. A new finger makes it useless, so nobody can add their own. */
class PhoneFinger(
    private val kept: SharedPreferences,
    private val context: Context,
) : Finger {
    override val isReady get() =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    override val isOn get() = isReady && kept.contains(CLOSED)

    override fun toClose(): Cipher? =
        tried {
            val use = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            val spec =
                KeyGenParameterSpec
                    .Builder(NAME, use)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_BITS)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build()
            val key = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, SAFE).apply { init(spec) }.generateKey()
            Cipher.getInstance(SEAL).apply { init(Cipher.ENCRYPT_MODE, key) }
        }

    override fun toOpen(): Cipher? =
        tried {
            val iv = kept.bytes(IV) ?: return null
            val key = phoneSafe().getKey(NAME, null) as? SecretKey ?: return null
            Cipher.getInstance(SEAL).apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv)) }
        }

    override fun keep(
        key: SafeKey,
        cipher: Cipher,
    ) {
        val closed = tried { cipher.doFinal(key.bytes) } ?: return
        kept.edit {
            putString(CLOSED, Base64.getEncoder().encodeToString(closed))
            putString(IV, Base64.getEncoder().encodeToString(cipher.iv))
        }
    }

    override fun open(cipher: Cipher): SafeKey? {
        val closed = kept.bytes(CLOSED) ?: return null
        return tried { SafeKey(cipher.doFinal(closed)) }
    }

    override fun forget() {
        kept.edit { clear() }
        tried { phoneSafe().deleteEntry(NAME) }
    }

    private fun SharedPreferences.bytes(name: String) = getString(name, null)?.let { Base64.getDecoder().decode(it) }

    private fun phoneSafe() = KeyStore.getInstance(SAFE).apply { load(null) }

    private inline fun <T> tried(work: () -> T): T? =
        try {
            work()
        } catch (_: GeneralSecurityException) {
            null // also when another finger was added
        } catch (_: ProviderException) {
            null // the chip does not answer
        }

    private companion object {
        const val NAME = "safe folder"
        const val SAFE = "AndroidKeyStore"
        const val CLOSED = "closed"
        const val IV = "iv"
        const val KEY_BITS = 256
        const val TAG_BITS = 128
    }
}
