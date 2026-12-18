package com.markettwits.core_ui.items.components.selection

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

internal fun Modifier.tabArrowNavigation(
    index: Int,
    focusRequesters: List<FocusRequester>,
    enabled: Boolean,
    rtl: Boolean,
    columns: Int = focusRequesters.size,
    onSelected: (Int) -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    val count = focusRequesters.size
    val direction = when (event.key) {
        Key.DirectionRight -> if (rtl) -1 else 1
        Key.DirectionLeft -> if (rtl) 1 else -1
        Key.DirectionUp -> if (columns < count) -columns else 0
        Key.DirectionDown -> if (columns < count) columns else 0
        else -> 0
    }
    if (!enabled || direction == 0) return@onPreviewKeyEvent false

    if (event.type == KeyEventType.KeyDown) {
        val next = (index + direction + count) % count
        focusRequesters[next].requestFocus()
        onSelected(next)
    }
    true
}
