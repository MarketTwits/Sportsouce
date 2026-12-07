package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.components.textField.SaucePasswordField
import com.markettwits.core_ui.items.theme.FontNunito

@Composable
fun EnhancedEmailOrPhoneTextField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    isError: Boolean = false,
    errorMessage: String? = null,
    hintMessage: String? = null,
    onKeyboardAction: KeyboardActionHandler? = null,
    onValueChanged: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    OutlinedTextFieldBase(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentType = ContentType.Username + ContentType.EmailAddress
            }
            .onFocusChanged { focusState ->
                onFocusChanged(focusState.isFocused)
            },
        label = label,
        value = value,
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        onKeyboardAction = onKeyboardAction,
        supportingText = if (isError && !errorMessage.isNullOrBlank()) {
            {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontFamily = FontNunito.regular()
                )
            }
        } else if (!hintMessage.isNullOrBlank()) {
            {
                Text(
                    text = hintMessage,
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 12.sp,
                    fontFamily = FontNunito.regular()
                )
            }
        } else null,
        onValueChange = onValueChanged
    )
}

@Composable
fun EnhancedPasswordTextField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Password,
        imeAction = ImeAction.Done
    ),
    onKeyboardAction: KeyboardActionHandler? = null,
    onValueChanged: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    Column(modifier = modifier) {
        SaucePasswordField(
            label = label,
            value = value,
            onValueChange = onValueChanged,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focusState ->
                onFocusChanged(focusState.isFocused)
            },
            isError = isError,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            visibilityIconTint = MaterialTheme.colorScheme.tertiary,
        )

        if (isError && !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontFamily = FontNunito.regular(),
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}
