package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.LocalAutofillHighlightBrush
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.theme.*

/** Shared field foundation for native editors and non-editable selector decorations. */
@Composable
fun SauceTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    placeholder: String? = null,
    supportingText: String? = null,
    errorMessage: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    inputTransformation: InputTransformation? = null,
    isError: Boolean = false,
    placeholderContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val errorText = errorMessage?.takeIf { it.isNotBlank() }
    val invalid = isError || errorText != null
    val hint: (@Composable () -> Unit)? = when {
        errorText != null -> { { Text(errorText) } }
        supportingContent != null -> supportingContent
        supportingText != null -> { { Text(supportingText) } }
        else -> null
    }
    val placeholderSlot = placeholderContent ?: placeholder?.let { { Text(it) } }
    val selector = LocalSelectorField.current
    if (selector != null) {
        OutlinedSelectorField(modifier, selector, label, value, invalid, singleLine, maxLines, minLines,
            hint, placeholderSlot, leadingIcon, trailingIcon, errorText)
        return
    }
    val activation = textFieldActivationModifier(enabled, onClick)
    SauceFieldFrame(modifier, label, enabled, invalid, errorText, hint) { fieldModifier, interactions ->
        FormTextFieldState(value, onValueChange, onKeyboardAction) { state, keyboardAction ->
            OutlinedTextField(
                state = state,
                modifier = fieldModifier.then(activation),
                enabled = enabled,
                readOnly = readOnly || onClick != null,
                isError = invalid,
                label = null,
                placeholder = placeholderSlot,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                suffix = suffix,
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = defaultOutlineTextFiledColors(),
                shape = SauceShapes.field,
                interactionSource = interactions,
                lineLimits = fieldLineLimits(singleLine, minLines, maxLines),
                keyboardOptions = keyboardOptions,
                onKeyboardAction = keyboardAction,
                inputTransformation = inputTransformation,
            )
        }
    }
}

@Composable
internal fun SauceFieldFrame(
    modifier: Modifier,
    label: String,
    enabled: Boolean,
    isError: Boolean,
    errorMessage: String?,
    supportingText: (@Composable () -> Unit)? = null,
    editor: @Composable (Modifier, MutableInteractionSource) -> Unit,
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    Column(modifier) {
        // The editor carries the accessible name; the visible label must not be read twice.
        Text(label, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelLarge,
            color = when {
                !enabled -> colors.disabledContent
                isError -> colors.danger.content
                focused -> colors.action
                else -> colors.textSecondary
            })
        Spacer(Modifier.height(SauceSpacing.small))
        val fieldModifier = Modifier.fillMaxWidth().heightIn(min = SauceSizes.fieldMinHeight)
            .clip(SauceShapes.field)
            .semantics {
                contentDescription = label
                if (errorMessage != null) error(errorMessage)
            }
        // Foundation paints autofill over the entire editor, including Material's supporting slot.
        // Keep the hint outside the clipped area so the tint stops at the bottom border.
        val highlight = remember(colors.action) { SolidColor(colors.action.copy(alpha = .10f)) }
        CompositionLocalProvider(LocalAutofillHighlightBrush provides highlight) {
            editor(fieldModifier, interactions)
        }
        if (supportingText != null) {
            val tint = when {
                !enabled -> colors.disabledContent
                isError -> colors.danger.content
                else -> colors.textMuted
            }
            Box(Modifier.padding(horizontal = SauceSpacing.large).padding(top = SauceSpacing.extraSmall)) {
                CompositionLocalProvider(LocalContentColor provides tint) {
                    ProvideTextStyle(MaterialTheme.typography.bodySmall, supportingText)
                }
            }
        }
    }
}
