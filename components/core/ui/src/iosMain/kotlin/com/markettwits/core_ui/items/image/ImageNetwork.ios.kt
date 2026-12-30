package com.markettwits.core_ui.items.image

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import coil3.PlatformContext

private val connectivity = mutableStateOf(ImageNetwork())
private var lastInterface: String? = null

// The app's single NWPathMonitor delivers ordered updates on the main queue.
fun updateImageNetwork(online: Boolean, transport: String, metered: Boolean, constrained: Boolean) {
    val old = connectivity.value
    val switched = online && old.online && lastInterface != null && lastInterface != transport
    val resumed = online && !old.online
    lastInterface = if (online) transport else null
    connectivity.value = ImageNetwork(
        online = online,
        generation = if (resumed || switched) old.generation + 1 else old.generation,
        handover = switched,
        metered = metered || constrained,
        initialRate = if (constrained) ImageRate.Slow else ImageRate.Normal,
    )
}

internal actual fun imageNetwork(context: PlatformContext): State<ImageNetwork> = connectivity
