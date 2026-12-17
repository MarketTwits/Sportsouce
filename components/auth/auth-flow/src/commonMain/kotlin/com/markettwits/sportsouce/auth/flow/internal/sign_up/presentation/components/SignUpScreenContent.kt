package com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.event.EventEffect
import com.markettwits.core_ui.items.extensions.showSauceSnackbar
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.auth.flow.internal.common.AuthAlreadySomeActionBox
import com.markettwits.sportsouce.auth.flow.internal.common.AuthScaffold
import com.markettwits.sportsouce.auth.flow.internal.common.TermsAndPrivacyContent
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStatement
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore

@Composable
internal fun SignUpScreenContent(
    state: SignUpStore.State,
    onValueChanged: ((SignUpStatement) -> SignUpStatement) -> Unit,
    onClickBack: () -> Unit,
    onNextClick: () -> Unit,
    onConsumedEvent: () -> Unit,
    onClickSignUp: () -> Unit,
    onClickSignIn: () -> Unit,
    onRetryProfile: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val haptics = rememberSauceHaptics()
    val stage = state.currentStage
    var previous by remember { mutableStateOf(stage) }
    LaunchedEffect(stage) {
        if (stage.index > previous.index) haptics.selection()
        previous = stage
    }
    EventEffect(event = state.event, onConsumed = onConsumedEvent) { snackbar.showSauceSnackbar(it) }

    AuthScaffold(
        title = "Регистрация",
        snackbar = snackbar,
        onBack = onClickBack,
        page = stage to state.profilePending,
        footer = {
            if (!state.profilePending) {
                AuthAlreadySomeActionBox(
                    descriptionText = "Уже есть аккаунт?",
                    actionText = "Войти",
                    enabled = !state.isLoading,
                    onClick = { focus.clearFocus(); onClickSignIn() },
                )
            }
        },
        action = {
            val label = when {
                state.profilePending -> "Загрузить профиль"
                stage == SignUpStage.THIRD -> "Зарегистрироваться"
                else -> "Далее"
            }
            SauceButton(label, enabled = !state.isLoading, loading = state.isLoading, onClick = {
                focus.clearFocus()
                when {
                    state.profilePending -> onRetryProfile()
                    stage == SignUpStage.THIRD -> onClickSignUp()
                    else -> onNextClick()
                }
            })
        },
    ) {
        if (state.profilePending) {
            Text("Аккаунт создан", style = MaterialTheme.typography.headlineSmall, color = SauceTheme.colors.textPrimary)
            Spacer(Modifier.height(SauceSpacing.medium))
            Text("Не удалось загрузить профиль. Попробуйте ещё раз.", textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge, color = SauceTheme.colors.textSecondary)
            return@AuthScaffold
        }
        SignUpProgressIndicator(stage)
        Spacer(Modifier.height(SauceSpacing.extraLarge))
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                val direction = if (targetState.index > initialState.index) 1 else -1
                (slideInHorizontally(SauceMotion.resize()) { it * direction / 5 } + fadeIn(SauceMotion.feedback()))
                    .togetherWith(slideOutHorizontally(SauceMotion.exit()) { -it * direction / 5 } + fadeOut(SauceMotion.exit()))
                    .using(SizeTransform(clip = false) { _, _ -> SauceMotion.resize() })
            },
            label = "registrationStep",
        ) { page ->
            Column(Modifier.fillMaxWidth()) {
                SignUpStages(
                    signUpStage = page,
                    statement = state.statement,
                    focusManager = focus,
                    onValueChanged = onValueChanged,
                    onNextStage = onNextClick,
                    onRegister = onClickSignUp,
                    errors = state.errors,
                    validationAttempt = if (page == stage) state.validationAttempt else 0,
                    enabled = !state.isLoading && page == stage,
                )
                if (page == SignUpStage.THIRD) {
                    Spacer(Modifier.height(SauceSpacing.large))
                    TermsAndPrivacyContent(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
