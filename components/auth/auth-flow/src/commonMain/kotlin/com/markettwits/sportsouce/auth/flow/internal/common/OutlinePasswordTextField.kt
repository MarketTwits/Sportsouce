package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.KeyboardType
import com.markettwits.core_ui.items.components.textField.SaucePasswordField

@Composable
fun OutlinePasswordTextField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    onKeyboardAction: KeyboardActionHandler? = null,
    errorMessage: String? = null,
    isEnabled: Boolean = true,
    onValueChanged: (String) -> Unit,
) {
    SaucePasswordField(
        label = label,
        value = value,
        onValueChange = onValueChanged,
        modifier = modifier,
        enabled = isEnabled,
        isError = isError,
        errorMessage = errorMessage,
        autofillType = ContentType.NewPassword,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        visibilityIconTint = MaterialTheme.colorScheme.tertiary,
    )
}
