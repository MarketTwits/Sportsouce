package com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.errors.api.throwable.mapToString
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.auth.cloud.model.common.AuthException
import com.markettwits.sportsouce.auth.cloud.model.sign_in.response.User
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.InputType
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.LoginMethod
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.SignInUseCase
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.ValidationUtils
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.VkClient
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore.*
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal class SignInExecutor(
    private val useCase: SignInUseCase,
    private val exceptionTracker: ExceptionTracker,
) : CoroutineExecutor<Intent, Unit, State, SignInReducer.Message, Label>() {
    private var vkClient: VkClient? = null
    private var vkJob: Job? = null

    /**
     * Helper method to detect input type internally without storing in state
     */
    private fun detectInputType(input: String): InputType {
        return ValidationUtils.detectInputType(input)
    }

    override fun executeIntent(intent: Intent) {
        if (state().isLoading && intent != Intent.MessageHasBeenShowed && intent != Intent.CancelVkLogin) return
        when (intent) {
            is Intent.Login -> login()
            is Intent.RetryVkConfig -> if (state().vkStage == VkStage.UNAVAILABLE) prepareVkSignIn()
            is Intent.LoginWithVk -> loginWithVk()
            is Intent.CancelVkLogin -> cancelVkLogin()
            is Intent.UpdateEmailOrPhone -> updateEmailOrPhone(intent.input)
            is Intent.UpdatePassword -> updatePassword(intent.password)
            is Intent.SetLoginMethod -> setLoginMethod(intent.method)
            is Intent.SetEmailOrPhoneFocus -> setEmailOrPhoneFocus(intent.focused)
            is Intent.SetPasswordFocus -> setPasswordFocus(intent.focused)
            is Intent.SignUp -> publish(Label.GoSignUp)
            is Intent.MessageHasBeenShowed -> dispatch(SignInReducer.Message.MessageConsumed)
        }
    }

    private fun login() {
        if (state().loginMethod == LoginMethod.PASSWORD) loginWithPassword()
    }

    private fun prepareVkSignIn() {
        dispatch(SignInReducer.Message.VkStageChanged(VkStage.PREPARING))
        vkJob = scope.launch {
            val result = useCase.prepareVkSignIn()
            ensureActive()
            vkClient = result.getOrNull()
            val stage = if (result.isSuccess) VkStage.READY else VkStage.UNAVAILABLE
            dispatch(SignInReducer.Message.VkStageChanged(stage))
        }
    }

    private fun loginWithVk() {
        if (state().loginMethod != LoginMethod.VK || state().vkStage != VkStage.READY) return
        val client = vkClient ?: return
        dispatch(SignInReducer.Message.VkStageChanged(VkStage.AUTHORIZING))
        // The Web SDK needs the browser's user activation from this click.
        vkJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val result = useCase.signInWithVk(client) {
                ensureActive()
                dispatch(SignInReducer.Message.VkStageChanged(VkStage.FINISHING))
            }
            ensureActive()
            result.fold(
                onSuccess = { user ->
                    if (user == null) dispatch(SignInReducer.Message.Success) else completeLogin(user)
                },
                onFailure = { failure ->
                    // VK responses can include OAuth parameters, so don't forward raw failures to telemetry.
                    val message = (failure as? AuthException)?.exception
                        ?: "Не удалось войти через VK ID. Попробуйте ещё раз."
                    dispatch(SignInReducer.Message.Error(message))
                },
            )
        }
    }

    private fun cancelVkLogin() {
        if (state().vkStage != VkStage.AUTHORIZING) return
        vkJob?.cancel()
        dispatch(SignInReducer.Message.Success)
    }

    private fun completeLogin(user: User) {
        dispatch(SignInReducer.Message.Success)
        exceptionTracker.setUserId(user.id.toString())
        publish(Label.GoProfile)
    }

    private fun loginWithPassword() {
        // Validate all fields before login
        validateAllFields()

        val currentState = state()
        if (!currentState.enabled) return

        dispatch(SignInReducer.Message.Loading)
        scope.launch {

            val inputType = detectInputType(currentState.emailOrPhone)
            val emailOrPhone = when (inputType) {
                InputType.PHONE -> ValidationUtils.formatPhoneForApi(currentState.emailOrPhone)
                else -> currentState.emailOrPhone
            }

            useCase.signIn(emailOrPhone, currentState.password).fold(
                onSuccess = ::completeLogin,
                onFailure = {
                    val message = it.mapToSauceError().mapToString()
                    exceptionTracker.reportException(it, key = "#SignInExecutor#loginWithPassword")
                    dispatch(SignInReducer.Message.Error(message))
                })
        }
    }

    private fun updateEmailOrPhone(input: String) {
        dispatch(SignInReducer.Message.UpdateEmailOrPhone(input))

        // Validate in real-time as user types
        if (input.isNotBlank()) {
            val inputType = detectInputType(input)
            val validation = ValidationUtils.validateInput(input, inputType)
            dispatch(
                SignInReducer.Message.SetFieldError(
                    emailOrPhoneError = validation.errorMessage,
                    passwordError = state().passwordError
                )
            )
        } else {
            // Clear error when field is empty
            dispatch(
                SignInReducer.Message.SetFieldError(
                    emailOrPhoneError = null,
                    passwordError = state().passwordError
                )
            )
        }

        updateButtonState()
    }

    private fun updatePassword(password: String) {
        dispatch(SignInReducer.Message.UpdatePassword(password))

        // Don't validate in real-time, only update button state
        updateButtonState()
    }

    private fun setLoginMethod(method: LoginMethod) {
        if (method == state().loginMethod) return
        vkJob?.cancel()
        vkClient = null
        dispatch(SignInReducer.Message.SetLoginMethod(method))
        updateButtonState()
        if (method == LoginMethod.VK) prepareVkSignIn()
    }

    private fun setEmailOrPhoneFocus(focused: Boolean) {
        dispatch(SignInReducer.Message.SetEmailOrPhoneFocus(focused))
        // Don't validate on focus change, only update button state
        if (!focused) {
            updateButtonState()
        }
    }

    private fun setPasswordFocus(focused: Boolean) {
        dispatch(SignInReducer.Message.SetPasswordFocus(focused))
        // Don't validate on focus change, only update button state
        if (!focused) {
            updateButtonState()
        }
    }

    private fun validateEmailOrPhone() {
        val currentState = state()
        val inputType = detectInputType(currentState.emailOrPhone)
        val validation = ValidationUtils.validateInput(currentState.emailOrPhone, inputType)

        dispatch(
            SignInReducer.Message.SetFieldError(
                emailOrPhoneError = validation.errorMessage,
                passwordError = currentState.passwordError
            )
        )
    }

    private fun validatePassword() {
        val currentState = state()
        val validation = ValidationUtils.validatePassword(currentState.password)

        dispatch(
            SignInReducer.Message.SetFieldError(
                emailOrPhoneError = currentState.emailOrPhoneError,
                passwordError = validation.errorMessage
            )
        )
    }

    private fun validateAllFields() {
        validateEmailOrPhone()
        validatePassword()
        updateButtonState()
    }

    private fun updateButtonState() {
        val currentState = state()
        dispatch(SignInReducer.Message.UpdateButtonState(
            currentState.loginMethod == LoginMethod.PASSWORD &&
                currentState.emailOrPhone.isNotBlank() && currentState.password.isNotBlank() &&
                currentState.emailOrPhoneError == null && currentState.passwordError == null,
        ))
    }
}
