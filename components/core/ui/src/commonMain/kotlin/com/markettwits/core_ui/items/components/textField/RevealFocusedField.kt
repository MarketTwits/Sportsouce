package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/** Scroll the entire labelled field into view when the keyboard changes the available space. */
@Composable
fun Modifier.revealFocusedField(requester: BringIntoViewRequester = remember { BringIntoViewRequester() }): Modifier {
    var focused by remember { mutableStateOf(false) }
    val relocation = if (focused) {
        val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
        val windowSize = LocalWindowInfo.current.containerSize
        var relocating by remember(imeBottom, windowSize) { mutableStateOf(imeBottom > 0) }
        LaunchedEffect(imeBottom, windowSize) {
            try {
                // Wait for the resized viewport, then recheck after scrolling. A long
                // frame can carry the field past the opposite edge of a short viewport.
                repeat(2) {
                    withFrameNanos { }
                    requester.bringIntoView()
                }
            } finally {
                // A manual drag can cancel relocation.
                relocating = false
            }
        }
        // While the scroll container relocates the editor, iOS must not also pan the
        // entire scene towards its old position. Restore normal focus geometry afterwards.
        Modifier.focusProperties { if (relocating) focusRect = Rect.Zero }
    } else Modifier
    return bringIntoViewRequester(requester).onFocusChanged { focused = it.hasFocus }.then(relocation)
}
