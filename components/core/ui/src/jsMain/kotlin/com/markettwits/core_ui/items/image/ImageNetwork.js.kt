package com.markettwits.core_ui.items.image

import coil3.PlatformContext
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.browser.window

private val connectivity by lazy {
    val state = mutableStateOf(ImageNetwork(window.navigator.onLine))
    window.addEventListener("offline", { state.value = state.value.copy(online = false) })
    window.addEventListener("online", {
        if (!state.value.online) state.value = ImageNetwork(true, state.value.generation + 1, handover = true)
    })
    state
}

internal actual fun imageNetwork(context: PlatformContext): State<ImageNetwork> = connectivity
