package com.markettwits.core_ui.items.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.*

@Composable
actual fun automaticSauceEffects(): SauceEffects {
    val process = NSProcessInfo.processInfo
    var lowPower by remember { mutableStateOf(process.isLowPowerModeEnabled()) }
    DisposableEffect(process) {
        val center = NSNotificationCenter.defaultCenter
        val token = center.addObserverForName(
            NSProcessInfoPowerStateDidChangeNotification, null, NSOperationQueue.mainQueue
        ) { lowPower = process.isLowPowerModeEnabled() }
        onDispose { center.removeObserver(token) }
    }
    return if (lowPower) SauceEffects.Minimal else SauceEffects.Moderate
}

internal actual val useDirectSkeletonHighlight: Boolean = false
