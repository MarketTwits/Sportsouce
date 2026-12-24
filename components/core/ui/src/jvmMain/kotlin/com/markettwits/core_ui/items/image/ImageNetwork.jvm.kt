package com.markettwits.core_ui.items.image

import coil3.PlatformContext
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import java.awt.KeyboardFocusManager

private val connectivity by lazy {
    val state = mutableStateOf(ImageNetwork())
    KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("activeWindow") {
        if (it.newValue != null) state.value = ImageNetwork(true, state.value.generation + 1)
    }
    state
}

internal actual fun imageNetwork(context: PlatformContext): State<ImageNetwork> = connectivity
