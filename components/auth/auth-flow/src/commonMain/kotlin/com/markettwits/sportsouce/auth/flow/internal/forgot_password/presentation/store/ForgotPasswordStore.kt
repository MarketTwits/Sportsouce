package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store

import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Intent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Label
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.State
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.ValidationUtils

interface ForgotPasswordStore : Store<Intent, State, Label> {
    data class State(
        val email: String = "",
        val isLoading: Boolean = false,
        val sent: Boolean = false,
        val lastSentTo: String? = null,
        val secondsLeft: Int = 0,
        val event: StateEventWithContent<EventContent> = consumed()
    ) {
        val emailError = if (email.isBlank()) null else ValidationUtils.validateEmail(email).errorMessage
        val canSubmit get() = email.isNotBlank() && emailError == null && !isLoading && !waiting
        val waiting get() = secondsLeft > 0 && email.trim().equals(lastSentTo, ignoreCase = true)
    }

    sealed interface Intent {
        data class OnValueChange(val email: String) : Intent
        data object OnClickReset : Intent
        data object EditEmail : Intent
        data object OnConsumedEvent : Intent
        data object OnClickBack : Intent
    }

    sealed interface Message {
        data object Loading : Message
        data class Failed(val message: String) : Message
        data class Success(val email: String, val cooldown: Int) : Message
        data class Countdown(val seconds: Int) : Message
        data object Editing : Message
        data class OnValueChanged(val email: String) : Message
        data object OnConsumedEvent : Message
    }


    sealed interface Label {
        data object OnClickBack : Label
    }

}
