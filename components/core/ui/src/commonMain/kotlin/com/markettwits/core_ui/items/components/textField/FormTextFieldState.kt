package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.coerceIn

@Composable
internal fun FormTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    onKeyboardAction: KeyboardActionHandler?,
    editor: @Composable (TextFieldState, KeyboardActionHandler?) -> Unit,
) {
    val field = rememberFormFieldBinding(value, onValueChange)
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    val keyboardAction = onKeyboardAction?.let { action ->
        KeyboardActionHandler { performDefaultAction ->
            field.publish(currentOnValueChange.value)
            action.onKeyboardAction(performDefaultAction)
        }
    }
    editor(field.state, keyboardAction)
}

/** A form editor whose actions can read the latest text directly, including before the store echoes it. */
@Composable
fun rememberSyncedTextFieldState(value: String, onValueChange: (String) -> Unit): TextFieldState =
    rememberFormFieldBinding(value, onValueChange).state

@Composable
private fun rememberFormFieldBinding(value: String, onValueChange: (String) -> Unit): FormFieldBinding {
    val field = remember { FormFieldBinding(value) }
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    SideEffect { field.updateFromModel(value) }
    LaunchedEffect(field) {
        snapshotFlow { field.state.text.toString() }.collect {
            field.publish(currentOnValueChange.value)
        }
    }
    return field
}

private class FormFieldBinding(initialValue: String) {
    val state = TextFieldState(initialValue)
    private var modelValue = initialValue
    private var publishedText = initialValue
    private val pendingEdits = ArrayDeque<String>()

    fun updateFromModel(value: String) {
        if (value == modelValue) return
        modelValue = value

        // A store can echo an earlier edit after the IME has already delivered more input.
        // Stores can also coalesce updates, so acknowledge every edit up to the matching value.
        val acknowledged = pendingEdits.indexOf(value)
        if (acknowledged >= 0) {
            repeat(acknowledged + 1) { val _ = pendingEdits.removeFirst() }
            return
        }

        pendingEdits.clear()
        publishedText = value
        if (!state.text.contentEquals(value)) {
            state.edit {
                val previous = selection
                val wasAtEnd = previous.collapsed && previous.end == length
                replace(0, length, value)
                selection = if (wasAtEnd) TextRange(length) else previous.coerceIn(0, length)
            }
        }
    }

    fun publish(onValueChange: (String) -> Unit) {
        val text = state.text.toString()
        if (text == publishedText) return
        publishedText = text
        pendingEdits.addLast(text)
        onValueChange(text)
    }
}
