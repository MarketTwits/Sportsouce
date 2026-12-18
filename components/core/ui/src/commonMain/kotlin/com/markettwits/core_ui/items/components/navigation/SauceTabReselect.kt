package com.markettwits.core_ui.items.components.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Broadcasts active bottom-bar tab reselection so visible lists can scroll back to top. */
@Stable
class SauceTabReselectController {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun dispatch() {
        _events.tryEmit(Unit)
    }
}

val LocalSauceTabReselect = staticCompositionLocalOf<SauceTabReselectController?> { null }

@Composable
fun ObserveTabReselect(
    enabled: Boolean = true,
    onReselect: suspend () -> Unit,
) {
    val controller = LocalSauceTabReselect.current
    LaunchedEffect(controller, enabled) {
        if (enabled && controller != null) {
            controller.events.collect {
                onReselect()
            }
        }
    }
}
