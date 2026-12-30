package com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.markettwits.core_ui.items.components.textField.revealFocusedField
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.components.textField.SaucePasswordField
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.auth.flow.internal.common.AuthAlreadySomeActionBox
import com.markettwits.sportsouce.auth.flow.internal.common.AuthScaffold
import com.markettwits.sportsouce.auth.flow.internal.common.AuthWelcomeContent
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.LoginMethod
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.component.SignInScreen
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore.Intent

@Composable
internal fun SignInContent(state: SignInStore.State, component: SignInScreen) {
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    fun signUp() {
        focus.clearFocus()
        component.obtainEvent(Intent.SignUp)
    }
    EventEffect(state.event, onConsumed = { component.obtainEvent(Intent.MessageHasBeenShowed) }) {
        snackbar.showSauceSnackbar(it)
    }
    AuthScaffold(
        title = "Вход в аккаунт",
        snackbar = snackbar,
        onBack = component::back,
        verticalPadding = SauceSpacing.extraSmall,
        footer = {
            AuthAlreadySomeActionBox(
                descriptionText = "Ещё нет аккаунта?",
                actionText = "Зарегистрироваться",
                enabled = !state.isLoading,
                onClick = ::signUp,
            )
        },
    ) {
        AuthWelcomeContent()
        Spacer(Modifier.height(SauceSpacing.small))
        SignInLoginMethodToggle(
            currentLoginMethod = state.loginMethod,
            onLoginMethodChange = {
                focus.clearFocus()
                component.obtainEvent(Intent.SetLoginMethod(it))
            },
            enabled = !state.isLoading,
        )
        Spacer(Modifier.height(SauceSpacing.small))
        AnimatedContent(
            targetState = state.loginMethod,
            transitionSpec = { fadeIn(SauceMotion.resize()) togetherWith fadeOut(SauceMotion.exit()) },
            label = "loginMethod",
        ) { method ->
            when (method) {
                LoginMethod.VK -> VkSignInUnavailableContent()
                LoginMethod.PASSWORD -> PasswordLoginContent(state, component, ::signUp)
            }
        }
    }
}

@Composable
private fun PasswordLoginContent(state: SignInStore.State, component: SignInScreen, onSignUp: () -> Unit) {
    val focus = LocalFocusManager.current
    val passwordFocus = remember { FocusRequester() }
    fun submit() {
        focus.clearFocus()
        component.obtainEvent(Intent.Login)
    }
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextFieldBase(
            modifier = Modifier.fillMaxWidth().revealFocusedField()
                .semantics { contentType = ContentType.Username + ContentType.EmailAddress }
                .onFocusChanged { component.obtainEvent(Intent.SetEmailOrPhoneFocus(it.hasFocus)) },
            label = "Телефон или почта",
            placeholder = {
                // Match the single-line editor's font metrics, without paragraph leading.
                Text(
                    "+79001234567 / mail@site.ru",
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = TextUnit.Unspecified),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                )
            },
            value = state.emailOrPhone,
            isEnabled = !state.isLoading,
            errorMessage = state.emailOrPhoneError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            onKeyboardAction = { passwordFocus.requestFocus() },
            onValueChange = { component.obtainEvent(Intent.UpdateEmailOrPhone(it)) },
        )
        Spacer(Modifier.height(SauceSpacing.medium))
        SaucePasswordField(
            modifier = Modifier.fillMaxWidth().focusRequester(passwordFocus).revealFocusedField(),
            label = "Пароль",
            value = state.password,
            enabled = !state.isLoading,
            errorMessage = state.passwordError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onKeyboardAction = { submit() },
            onValueChange = { component.obtainEvent(Intent.UpdatePassword(it)) },
        )
        SauceButton(
            "Забыли пароль?",
            onClick = { focus.clearFocus(); component.forgotPassword() },
            modifier = Modifier.align(Alignment.End),
            enabled = !state.isLoading,
            variant = SauceButtonVariant.Text,
            fillWidth = false,
        )
        SauceButton("Войти", ::submit, enabled = state.enabled && !state.isLoading, loading = state.isLoading)
        CreateProfileContent(enabled = !state.isLoading, onClick = onSignUp)
    }
}
