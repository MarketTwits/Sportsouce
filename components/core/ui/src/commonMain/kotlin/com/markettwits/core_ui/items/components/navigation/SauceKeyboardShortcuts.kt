package com.markettwits.core_ui.items.components.navigation

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** A focus target for shortcuts when none of the controls in the screen has focus yet. */
@Composable
fun Modifier.sauceKeyboardShortcuts(
    onSearch: (() -> Unit)? = null,
    onEscape: (() -> Unit)? = null,
    allowSlash: () -> Boolean = { true },
): Modifier {
    if (onSearch == null && onEscape == null) return this
    val scopeFocus = remember { FocusRequester() }
    LaunchedEffect(scopeFocus) { scopeFocus.requestFocus() }
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val primaryModifier = event.isCtrlPressed || event.isMetaPressed
        when {
            event.key == Key.Escape && onEscape != null -> {
                scopeFocus.requestFocus()
                onEscape()
                true
            }
            onSearch != null && !event.isAltPressed && !event.isShiftPressed &&
                ((event.key == Key.K && primaryModifier) ||
                    (event.key == Key.Slash && !primaryModifier && allowSlash())) -> {
                onSearch()
                true
            }
            else -> false
        }
    }.focusRequester(scopeFocus).focusable()
}
