package com.cleanfolder.app.passwords

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.Base64

/** The passwords that a person wanted to keep, each closed with a key that never leaves the phone. */
class Passwords(
    private val saved: SharedPreferences,
    private val vault: Vault = Vault(),
) {
    private val now = MutableStateFlow(read())

    /** Of the archives. */
    val names: StateFlow<List<String>> = now.asStateFlow()

    fun has(archive: File) = archive.name in now.value

    /** An older one for the same name is replaced. When the safe of the phone does not work, nothing is kept. */
    fun keep(
        archive: File,
        password: String,
    ) {
        val closed =
            try {
                vault.close(password.toByteArray())
            } catch (_: GeneralSecurityException) {
                return
            } catch (_: ProviderException) {
                return
            }
        saved.edit { putString(archive.name, Base64.getEncoder().encodeToString(closed)) }
        now.value = read()
    }

    /** Ask for the finger first. Null when it cannot be opened any more. */
    fun open(name: String): String? {
        val closed = saved.getString(name, null) ?: return null
        return try {
            vault.open(Base64.getDecoder().decode(closed))?.decodeToString()
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun remove(name: String) {
        saved.edit { remove(name) }
        now.value = read()
    }

    private fun read() = saved.all.keys.sorted()
}
