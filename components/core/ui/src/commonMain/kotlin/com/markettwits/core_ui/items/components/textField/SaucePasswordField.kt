package com.markettwits.core_ui.items.components.textField

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.markettwits.core_ui.items.theme.SauceShapes

@Composable
fun SaucePasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    autofillType: ContentType = ContentType.Password,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    onKeyboardAction: KeyboardActionHandler? = null,
    visibilityIconTint: Color = Color.Unspecified,
) {
    var visible by remember { mutableStateOf(false) }
    val errorText = errorMessage?.takeIf { it.isNotBlank() }
    val invalid = isError || errorText != null

    FormTextFieldState(value, onValueChange, onKeyboardAction) { state, keyboardAction ->
        SauceFieldFrame(modifier, label, enabled, invalid, errorText) { fieldModifier, interactions ->
            OutlinedSecureTextField(
                state = state,
                modifier = fieldModifier.semantics { contentType = autofillType },
                enabled = enabled,
                textStyle = MaterialTheme.typography.bodyLarge,
                supportingText = errorText?.let { message -> { Text(message) } },
                trailingIcon = {
                    IconButton(enabled = enabled, onClick = { visible = !visible }) {
                        Icon(
                            imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (visible) "Hide password" else "Show password",
                            tint = if (visibilityIconTint == Color.Unspecified) LocalContentColor.current else visibilityIconTint,
                        )
                    }
                },
                isError = invalid,
                textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = keyboardAction,
                shape = SauceShapes.field,
                colors = defaultOutlineTextFiledColors(),
                interactionSource = interactions,
            )
        }
    }
}
