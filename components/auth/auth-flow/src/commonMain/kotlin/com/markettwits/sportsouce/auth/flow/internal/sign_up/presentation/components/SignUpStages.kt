package com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.markettwits.core_ui.items.components.textField.revealFocusedField
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.components.textField.PersonNameInput
import com.markettwits.core_ui.items.components.textField.PersonFieldHints
import com.markettwits.core_ui.items.components.textField.CalendarTextFiled
import com.markettwits.core_ui.items.components.textField.DropDownSpinner
import com.markettwits.core_ui.items.components.textField.OutlinePhoneTextFiled
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.sportsouce.auth.flow.internal.common.OutlinePasswordTextField
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpFieldErrors
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStatement

@Composable
fun SignUpStages(
    modifier: Modifier = Modifier,
    signUpStage: SignUpStage,
    statement: SignUpStatement,
    focusManager: FocusManager,
    onValueChanged: ((SignUpStatement) -> SignUpStatement) -> Unit,
    onNextStage: () -> Unit = {},
    onRegister: () -> Unit = {},
    errors: SignUpFieldErrors = SignUpFieldErrors(),
    validationAttempt: Int = 0,
    enabled: Boolean = true,
) {
    // Focus requesters for each stage
    val emailFocusRequester = remember { FocusRequester() }
    val surnameFocusRequester = remember { FocusRequester() }
    val repeatPasswordFocusRequester = remember { FocusRequester() }

    val fieldPositions = remember { List(8) { BringIntoViewRequester() } }
    LaunchedEffect(validationAttempt) {
        if (validationAttempt > 0) {
            val candidates = when (signUpStage) {
                SignUpStage.FIRST -> listOf(0 to errors.phone, 1 to errors.email)
                SignUpStage.SECOND -> listOf(2 to errors.name, 3 to errors.surname, 4 to errors.sex, 5 to errors.birthday)
                SignUpStage.THIRD -> listOf(6 to errors.password, 7 to errors.repeatPassword)
            }
            candidates.firstOrNull { it.second != null }?.let { fieldPositions[it.first].bringIntoView() }
        }
    }

    Column(
        modifier = modifier,
    ) {
        when (signUpStage) {
            SignUpStage.FIRST -> {
                OutlinePhoneTextFiled(
                    modifier = modifier.revealFocusedField(fieldPositions[0]),
                    label = "Телефон",
                    placeholder = PersonFieldHints.Phone,
                    value = statement.phone,
                    errorMessage = errors.phone,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    onKeyboardAction = { emailFocusRequester.requestFocus() },
                ) {
                    onValueChanged { current -> current.copy(phone = it) }
                }
                Spacer(Modifier.height(SauceSpacing.large))
                OutlinedTextFieldBase(
                    modifier = modifier.focusRequester(emailFocusRequester).revealFocusedField(fieldPositions[1]),
                    label = "Почта",
                    placeholder = { Text(PersonFieldHints.Email) },
                    value = statement.email,
                    errorMessage = errors.email,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        focusManager.clearFocus()
                        onNextStage()
                    }
                ) {
                    onValueChanged { current -> current.copy(email = it) }
                }
            }

            SignUpStage.SECOND -> {
                OutlinedTextFieldBase(
                    modifier = modifier.revealFocusedField(fieldPositions[2]),
                    label = "Имя",
                    inputTransformation = PersonNameInput,
                    placeholder = { Text(PersonFieldHints.Name) },
                    value = statement.name,
                    errorMessage = errors.name,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next
                    ),
                    onKeyboardAction = {
                        surnameFocusRequester.requestFocus()
                    }
                ) {
                    onValueChanged { current -> current.copy(name = it) }
                }
                Spacer(Modifier.height(SauceSpacing.large))
                OutlinedTextFieldBase(
                    modifier = modifier.focusRequester(surnameFocusRequester).revealFocusedField(fieldPositions[3]),
                    label = "Фамилия",
                    inputTransformation = PersonNameInput,
                    placeholder = { Text(PersonFieldHints.Surname) },
                    value = statement.surname,
                    errorMessage = errors.surname,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        focusManager.clearFocus()
                    }
                ) {
                    onValueChanged { current -> current.copy(surname = it) }
                }

                val sexList = listOf("Мужской", "Женский")

                Spacer(Modifier.height(SauceSpacing.large))

                DropDownSpinner(
                    itemList = sexList,
                    selectedItem = statement.sex,
                    enabled = enabled,
                    onItemSelected = { _, item ->
                        onValueChanged { current -> current.copy(sex = item) }
                    },
                    textFiled = {
                        OutlinedTextFieldBase(
                            modifier = modifier.bringIntoViewRequester(fieldPositions[4]),
                            label = "Пол",
                            placeholder = { Text(PersonFieldHints.Sex) },
                            value = statement.sex,
                            errorMessage = errors.sex,
                            isEnabled = false
                        ) {}
                    }
                )

                Spacer(Modifier.height(SauceSpacing.large))

                CalendarTextFiled(
                    modifier = modifier,
                    allowFutureDates = false,
                    enabled = enabled,
                    textFiled = {
                        OutlinedTextFieldBase(
                            modifier = it.bringIntoViewRequester(fieldPositions[5]),
                            label = "Дата рождения",
                            placeholder = { Text(PersonFieldHints.Birthday) },
                            value = statement.birthday,
                            errorMessage = errors.birthday,
                            isEnabled = false
                        ) {}
                    },
                    onValueChanged = {
                        onValueChanged { current -> current.copy(birthday = it) }
                    }
                )
            }

            SignUpStage.THIRD -> {
                OutlinePasswordTextField(
                    modifier = modifier.revealFocusedField(fieldPositions[6]),
                    label = "Пароль",
                    value = statement.password,
                    errorMessage = errors.password,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    onKeyboardAction = { repeatPasswordFocusRequester.requestFocus() }
                ) {
                    onValueChanged { current -> current.copy(password = it) }
                }
                if (errors.password == null) {
                    Spacer(Modifier.height(SauceSpacing.extraSmall))
                    Text("От 6 символов, без пробелов", style = MaterialTheme.typography.bodySmall,
                        color = SauceTheme.colors.textSecondary)
                }
                Spacer(Modifier.height(SauceSpacing.large))
                OutlinePasswordTextField(
                    modifier = modifier.focusRequester(repeatPasswordFocusRequester).revealFocusedField(fieldPositions[7]),
                    label = "Подтвердите пароль",
                    value = statement.repeatPassword,
                    errorMessage = errors.repeatPassword,
                    isEnabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        focusManager.clearFocus()
                        onRegister()
                    }
                ) {
                    onValueChanged { current -> current.copy(repeatPassword = it) }
                }
            }
        }
    }
}
