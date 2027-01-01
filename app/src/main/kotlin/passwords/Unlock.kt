package com.cleanfolder.app.passwords

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.BiometricPrompt.CryptoObject
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import javax.crypto.Cipher

/** Finger, face, or the PIN of the phone. After a cancel nothing happens. */
@Composable
fun rememberUnlock(onOpened: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val title = stringResource(R.string.open_saved)
    val opened by rememberUpdatedState(onOpened)
    val launcher = rememberAuthenticationLauncher { if (it.isSuccess()) opened() }
    val request: AuthenticationRequest = biometricRequest(title, Fallback.DeviceCredential) {}
    // The phone's own lock was taken away, which needs its PIN: nobody must lose a password over it
    return { if (context.hasLock) launcher.launch(request) else opened() }
}

/** Only the finger or a safe face. What it gives back opens the key that the chip of the phone keeps. */
@Composable
internal fun rememberFinger(
    title: String,
    onSeen: (Cipher) -> Unit,
): (Cipher) -> Unit {
    val seen by rememberUpdatedState(onSeen)
    val launcher =
        rememberAuthenticationLauncher {
            it
                .success()
                ?.crypto
                ?.cipher
                ?.let(seen)
        }
    return { cipher ->
        launcher.launch(
            biometricRequest(title) {
                setMinStrength(Strength.Class3(CryptoObject(cipher)))
            },
        )
    }
}

/** The phone itself has a PIN, a pattern or a password. */
val Context.hasLock get() = getSystemService(KeyguardManager::class.java).isDeviceSecure
