package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.markettwits.core_ui.items.theme.SauceShapes

@Composable
fun OutlinePhoneTextFiled(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    isError: Boolean = false,
    isEnabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    supportingText: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
    onKeyboardAction: KeyboardActionHandler? = null,
    errorMessage: String? = null,
    placeholder: String? = null,
    onValueChange: (String) -> Unit,
) {
    val errorText = errorMessage?.takeIf { it.isNotBlank() }
    val invalid = isError || errorText != null

    FormTextFieldState(
        value = mapFullRuPhoneNumberToSimple(value),
        onValueChange = { onValueChange(formatRuPhoneInput(it)) },
        onKeyboardAction = onKeyboardAction,
    ) { state, keyboardAction ->
        SauceFieldFrame(modifier, label, isEnabled, invalid, errorText) { fieldModifier, interactions ->
            OutlinedTextField(
                state = state,
                modifier = fieldModifier.semantics { contentType = ContentType.PhoneNumber },
                enabled = isEnabled,
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = placeholder?.let { { Text(it) } },
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                supportingText = errorText?.let { message -> @Composable { Text(message) } } ?: supportingText,
                isError = invalid,
                inputTransformation = phoneInputTransformation,
                outputTransformation = phoneOutputTransformation,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = keyboardAction,
                lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minLines, maxLines),
                shape = SauceShapes.field,
                colors = defaultOutlineTextFiledColors(),
                interactionSource = interactions,
            )
        }
    }
}

private const val phoneInputLength = 10

private val phoneInputTransformation = InputTransformation.byValue { _, proposed ->
    mapFullRuPhoneNumberToSimple(proposed.toString())
}

private val phoneSeparators = listOf(8 to "-", 6 to "-", 3 to ") ", 0 to "+7 (")

private val phoneOutputTransformation = OutputTransformation {
    val end = length
    for ((offset, separator) in phoneSeparators) {
        if (offset < end) replace(offset, offset, separator)
    }
}

internal fun formatRuPhoneInput(digits: String): String = StringBuilder(digits).apply {
    for ((offset, separator) in phoneSeparators) {
        if (offset < digits.length) insert(offset, separator)
    }
}.toString()

fun mapFullRuPhoneNumberToSimple(input: String): String {
    val digits = input.filter(Char::isDigit)
    if (digits.isEmpty()) return ""
    val hasCountryCode = input.trimStart().startsWith("+7") ||
        (digits.length > phoneInputLength && (digits.first() == '7' || digits.first() == '8'))
    return digits.drop(if (hasCountryCode) 1 else 0).take(phoneInputLength)
}

fun mapSimpleRuPhoneNumberToFull(input: String): String =
    input.replaceFirst("^(\\d{1})(\\d{3})(\\d{3})(\\d{2})(\\d{2})$".toRegex(), "+$1 ($2) $3-$4-$5")
