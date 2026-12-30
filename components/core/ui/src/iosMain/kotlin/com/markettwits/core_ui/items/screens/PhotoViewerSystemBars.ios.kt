package com.markettwits.core_ui.items.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.backhandler.BackEvent
import com.arkivanov.essenty.backhandler.BackHandler

val LocalIosBack = staticCompositionLocalOf<BackHandler?> { null }

@Composable
internal fun IosOverlayBack(
    dismiss: () -> Unit,
    progress: (Float, Float) -> Unit = { _, _ -> },
    cancel: () -> Unit = {},
) {
    val handler = LocalIosBack.current ?: return
    val currentDismiss by rememberUpdatedState(dismiss)
    val currentProgress by rememberUpdatedState(progress)
    val currentCancel by rememberUpdatedState(cancel)
    DisposableEffect(handler) {
        val callback = object : BackCallback(priority = BackCallback.PRIORITY_MAX) {
            override fun onBack() = currentDismiss()
            override fun onBackCancelled() = currentCancel()
            override fun onBackProgressed(backEvent: BackEvent) = currentProgress(backEvent.progress, 1f)
        }
        handler.register(callback)
        onDispose { handler.unregister(callback) }
    }
}

private class PhotoLayer(val draw: @Composable () -> Unit)
private val LocalPhotoLayers = staticCompositionLocalOf<MutableList<PhotoLayer>> {
    error("Photo viewer requires IosPhotoHost")
}

// Keep the full-screen viewer in the scene's existing view controller. A UIKit popup
// would create a separate ComposeLayersViewController at every open and close.
@Composable
fun IosPhotoHost(content: @Composable () -> Unit) {
    val layers = remember { mutableStateListOf<PhotoLayer>() }
    CompositionLocalProvider(LocalPhotoLayers provides layers) {
        Box(Modifier.fillMaxSize()) {
            val top = layers.lastOrNull()
            Box(if (top == null) Modifier else Modifier.clearAndSetSemantics {}) { content() }
            if (top != null) key(top) {
                // Consume hits in empty areas without intercepting the viewer's own gestures.
                Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent() }
                }) { top.draw() }
            }
        }
    }
}

@Composable
internal actual fun PhotoViewerOverlay(
    onDismissRequest: () -> Unit,
    onBackProgress: (progress: Float, direction: Float) -> Unit,
    onBackCancelled: () -> Unit,
    content: @Composable (awaitHostFrame: suspend () -> Unit) -> Unit,
) {
    IosOverlayBack(onDismissRequest, onBackProgress, onBackCancelled)
    val layers = LocalPhotoLayers.current
    val currentContent by rememberUpdatedState(content)
    val context by rememberUpdatedState(currentCompositionLocalContext)
    DisposableEffect(layers) {
        val layer = PhotoLayer {
            CompositionLocalProvider(context) { currentContent(::awaitPhotoViewerFrames) }
        }
        layers.add(layer)
        onDispose { layers.remove(layer) }
    }
}

// Multiple headers can coexist during an animated transition. Disposing an older one
// must not reset the status bar while the next one is already visible.
class IosSystemBars(private val publish: (light: Boolean, hidden: Boolean) -> Unit) {
    private val requests = linkedMapOf<Any, Pair<Boolean, Boolean>>()
    private var defaultLight = false

    fun setDefault(light: Boolean) {
        defaultLight = light
        update()
    }

    internal fun put(key: Any, light: Boolean, hidden: Boolean) {
        requests[key] = light to hidden
        update()
    }

    internal fun remove(key: Any) {
        requests.remove(key)
        update()
    }

    private fun update() {
        val top = requests.values.lastOrNull()
        publish(top?.first ?: defaultLight, top?.second ?: false)
    }
}

val LocalIosSystemBars = staticCompositionLocalOf<IosSystemBars?> { null }

@Composable
private fun statusBar(light: Boolean, hidden: Boolean) {
    val host = LocalIosSystemBars.current ?: return
    val key = remember { Any() }
    DisposableEffect(host, key) {
        host.put(key, light, hidden)
        onDispose { host.remove(key) }
    }
    SideEffect { host.put(key, light, hidden) }
}

@Composable
internal actual fun PhotoViewerSystemBars(controlsVisible: Boolean) = statusBar(true, !controlsVisible)

@Composable
actual fun PhotoHeaderSystemBars(lightIcons: Boolean) = statusBar(lightIcons, false)

@Composable
actual fun photoViewerHostInsets(): WindowInsets = WindowInsets.systemBars
