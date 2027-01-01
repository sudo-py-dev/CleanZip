package com.cleanfolder.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * What a finger feels. These are the phone's own small vibrations: they need no permission, and are off when the
 * person turned them off in Android. A long press has its own already, and a simple press on a button has none.
 */
class Feel(
    private val phone: HapticFeedback,
) {
    fun turned(isOn: Boolean) =
        phone.performHapticFeedback(if (isOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** One of many went by under the finger. */
    fun passed() = phone.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)

    /** Only after it really happened, not when the button is pressed. */
    fun ended(isGood: Boolean) =
        phone.performHapticFeedback(if (isGood) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
}

@Composable
fun rememberFeel(): Feel {
    val phone = LocalHapticFeedback.current
    return remember(phone) { Feel(phone) }
}
