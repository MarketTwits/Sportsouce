package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.components

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.textField.PersonFieldHints
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Intent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.State

@Composable
internal fun ForgotPasswordContent(state: State, onIntent: (Intent) -> Unit) {
    val focus = LocalFocusManager.current
    val colors = SauceTheme.colors
    fun submit() {
        if (!state.canSubmit) return
        focus.clearFocus()
        onIntent(Intent.OnClickReset)
    }
    AnimatedContent(
        state.sent,
        transitionSpec = { fadeIn(SauceMotion.resize()) togetherWith fadeOut(SauceMotion.exit()) },
        label = "recovery",
    ) { sent ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(SauceSpacing.extraLarge))
            RecoveryIllustration(sent)
            Spacer(Modifier.height(SauceSpacing.extraLarge))
            Text(
                if (sent) "Проверьте почту" else "Забыли пароль?",
                modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary,
            )
            Spacer(Modifier.height(SauceSpacing.small))
            Text(
                if (sent) "Если у вас есть аккаунт, ссылка для восстановления придёт на почту"
                else "Укажите почту из профиля. Мы пришлём ссылку для восстановления пароля.",
                style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center,
            )
            if (sent) {
                Text(state.lastSentTo.orEmpty(), style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center, color = colors.textPrimary)
                Spacer(Modifier.height(SauceSpacing.extraLarge))
                SauceButton("Вернуться ко входу", { onIntent(Intent.OnClickBack) })
                Spacer(Modifier.height(SauceSpacing.small))
                SauceButton(
                    if (state.waiting) "Повторить через ${state.secondsLeft} с" else "Отправить ещё раз",
                    ::submit, enabled = state.canSubmit,
                    loading = state.isLoading, variant = SauceButtonVariant.Soft,
                )
                SauceButton("Изменить почту", { onIntent(Intent.EditEmail) },
                    variant = SauceButtonVariant.Text, enabled = !state.isLoading)
            } else {
                Spacer(Modifier.height(SauceSpacing.extraLarge))
                OutlinedTextFieldBase(
                    modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.EmailAddress },
                    label = "Почта", value = state.email, isEnabled = !state.isLoading,
                    placeholder = { Text(PersonFieldHints.Email) },
                    errorMessage = state.emailError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    onKeyboardAction = { submit() },
                    onValueChange = { onIntent(Intent.OnValueChange(it)) },
                )
                Spacer(Modifier.height(SauceSpacing.large))
                SauceButton(
                    if (state.waiting) "Повторить через ${state.secondsLeft} с" else "Отправить ссылку",
                    ::submit, enabled = state.canSubmit,
                    loading = state.isLoading,
                )
            }
        }
    }
}

@Composable
private fun RecoveryIllustration(sent: Boolean) {
    val colors = SauceTheme.colors
    val motion = remember { Animatable(if (sent) 0f else 1f) }
    LaunchedEffect(sent) {
        if (sent) motion.animateTo(1f, tween(SauceMotion.progressMillis, easing = SauceMotion.progressEasing))
    }
    Box(Modifier.size(SauceSizes.touchTarget * 2), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(colors.actionSoft, SauceShapes.button))
        Icon(
            if (sent) SauceIcons.Mail else SauceIcons.Lock, contentDescription = null, tint = colors.action,
            modifier = Modifier.size(SauceSizes.touchTarget).graphicsLayer {
                translationY = size.height * .45f * (1f - motion.value)
                rotationZ = -15f * (1f - motion.value)
                alpha = motion.value
            },
        )
        if (sent) {
            Icon(SauceIcons.Check, contentDescription = null, tint = colors.onAction,
                modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer {
                    val scale = ((motion.value - .65f) / .35f).coerceIn(0f, 1f)
                    scaleX = scale
                    scaleY = scale
                }.background(colors.background, SauceShapes.button).padding(SauceSpacing.extraSmall)
                    .background(colors.action, SauceShapes.button).padding(SauceSpacing.small).size(SauceSizes.iconSmall))
        }
    }
}
