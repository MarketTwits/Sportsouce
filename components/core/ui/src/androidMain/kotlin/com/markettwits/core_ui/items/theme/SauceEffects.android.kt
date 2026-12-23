package com.markettwits.core_ui.items.theme

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

@Composable
actual fun automaticSauceEffects(): SauceEffects {
    val context = LocalContext.current.applicationContext
    val view = LocalView.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val lowRam = remember(context) {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice
    }
    var saving by remember(power) { mutableStateOf(power.isPowerSaveMode) }
    DisposableEffect(context, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                saving = power.isPowerSaveMode
            }
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        saving = power.isPowerSaveMode
        onDispose { context.unregisterReceiver(receiver) }
    }
    return when {
        saving || lowRam || Build.VERSION.SDK_INT < 31 || !view.isHardwareAccelerated -> SauceEffects.Minimal
        Build.VERSION.SDK_INT < 33 -> SauceEffects.Moderate
        else -> SauceEffects.Full
    }
}

internal actual val useDirectSkeletonHighlight: Boolean = true
