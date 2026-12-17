package com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store

import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.StateEventWithContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpFieldErrors
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStatement
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore.*

interface SignUpStore : Store<Intent, State, Label> {

    sealed interface Intent {
        data object OnConsumedEvent : Intent
        data class ChangeValue(val update: (SignUpStatement) -> SignUpStatement) : Intent
        data object OnClickNext : Intent
        data object OnClickBack : Intent
        data object OnClickRegister : Intent
        data object RetryProfile : Intent
        data object OnClickSignIn : Intent
    }

    data class State(
        val isLoading: Boolean = false,
        val profilePending: Boolean = false,
        val currentStage: SignUpStage = SignUpStage.FIRST,
        val statement: SignUpStatement = SignUpStatement(),
        val event: StateEventWithContent<EventContent> = consumed(),
        val errors: SignUpFieldErrors = SignUpFieldErrors(),
        val validatedStages: Set<SignUpStage> = emptySet(),
        val validationAttempt: Int = 0,
    )

    sealed interface Label {
        data class OpenSignIn(val registeredEmail: String? = null) : Label
        data class OpenProfile(val phone: String, val password: String) : Label
        data object OnClickBack : Label
    }
}
