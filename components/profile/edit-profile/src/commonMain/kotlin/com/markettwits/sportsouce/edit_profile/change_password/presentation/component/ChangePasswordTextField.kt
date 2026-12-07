package com.markettwits.sportsouce.edit_profile.change_password.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import com.markettwits.core_ui.items.components.textField.SaucePasswordField

@Composable
fun ChangePasswordTextField(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    newPassword: Boolean = false,
    onValueChange: (String) -> Unit,
) {
    SaucePasswordField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        autofillType = if (newPassword) ContentType.NewPassword else ContentType.Password,
    )
}
