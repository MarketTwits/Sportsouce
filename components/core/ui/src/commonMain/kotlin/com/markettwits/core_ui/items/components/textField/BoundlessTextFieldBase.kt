package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline

@Composable
fun BoundlessTextFieldBase(
    modifier: Modifier = Modifier,
    value: String,
    isError: Boolean = false,
    isEnabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    inputTransformation: InputTransformation? = null,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    transparentContainer: Boolean = false,
    onValueChange: (String) -> Unit
) {
    FormTextFieldState(value, onValueChange, onKeyboardAction) { state, keyboardAction ->
        BoundlessTextFieldBase(
            modifier = modifier,
            state = state,
            isError = isError,
            isEnabled = isEnabled,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            label = label,
            placeholder = placeholder,
            supportingText = supportingText,
            trailingIcon = trailingIcon,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = keyboardAction,
            inputTransformation = inputTransformation,
            readOnly = readOnly,
            onClick = onClick,
            transparentContainer = transparentContainer,
        )
    }
}

@Composable
fun BoundlessTextFieldBase(
    modifier: Modifier = Modifier,
    state: TextFieldState,
    isError: Boolean = false,
    isEnabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    inputTransformation: InputTransformation? = null,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    transparentContainer: Boolean = false,
) {
    val interactions = remember { MutableInteractionSource() }
    val baseColors = defaultOutlineTextFiledColors().copy(
        disabledIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
    )
    val resolvedColors = if (transparentContainer) {
        baseColors.copy(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            errorContainerColor = Color.Transparent,
        )
    } else {
        baseColors
    }
    TextField(
        enabled = isEnabled,
        readOnly = readOnly || onClick != null,
        isError = isError,
        label = label?.let { content -> { content() } },
        modifier = modifier.fillMaxWidth().then(textFieldActivationModifier(isEnabled, onClick))
            .sauceFocusOutline(interactions, SauceShapes.field, SauceTheme.colors.action, isEnabled && onClick != null),
        interactionSource = interactions,
        state = state,
        trailingIcon = trailingIcon,
        placeholder = placeholder,
        supportingText = supportingText,
        colors = resolvedColors,
        shape = SauceShapes.field,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        inputTransformation = inputTransformation,
        textStyle = MaterialTheme.typography.bodyLarge,
        lineLimits = fieldLineLimits(singleLine, minLines, maxLines),
    )
}

internal fun fieldLineLimits(singleLine: Boolean, minLines: Int, maxLines: Int): TextFieldLineLimits =
    if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minLines, maxLines)
