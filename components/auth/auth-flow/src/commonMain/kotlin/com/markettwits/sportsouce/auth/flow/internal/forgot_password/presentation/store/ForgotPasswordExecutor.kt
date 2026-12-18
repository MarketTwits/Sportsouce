package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.domain.use_case.ForgotPasswordUseCase
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class ForgotPasswordExecutor(private val useCase: ForgotPasswordUseCase) :
    CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    private var countdown: Job? = null

    override fun executeIntent(intent: Intent) {
        when (intent) {
            Intent.OnConsumedEvent -> dispatch(Message.OnConsumedEvent)
            Intent.OnClickBack -> publish(Label.OnClickBack)
            Intent.EditEmail -> if (!state().isLoading) dispatch(Message.Editing)
            is Intent.OnValueChange -> if (!state().isLoading && !state().sent) {
                dispatch(Message.OnValueChanged(intent.email))
            }
            Intent.OnClickReset -> submit()
        }
    }

    private fun submit() {
        val current = state()
        if (!current.canSubmit) return
        val email = current.email.trim()
        dispatch(Message.Loading)
        scope.launch {
            useCase.resetPassword(email).fold(
                onSuccess = {
                    countdown?.cancel()
                    dispatch(Message.Success(email, RESEND_SECONDS))
                    countdown = scope.launch {
                        for (seconds in RESEND_SECONDS - 1 downTo 0) {
                            delay(1000)
                            dispatch(Message.Countdown(seconds))
                        }
                    }
                },
                onFailure = { dispatch(Message.Failed(it.mapToSauceError().mapToString())) },
            )
        }
    }

    private companion object {
        const val RESEND_SECONDS = 60
    }
}
