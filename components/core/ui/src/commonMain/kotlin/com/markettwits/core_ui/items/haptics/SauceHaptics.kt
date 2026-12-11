package com.markettwits.core_ui.items.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Stable
class SauceHaptics internal constructor(private val feedback: HapticFeedback) {
    fun selection() = feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)

    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    fun error() = feedback.performHapticFeedback(HapticFeedbackType.Reject)
}

@Composable
fun rememberSauceHaptics(): SauceHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { SauceHaptics(feedback) }
}
