package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.core_ui.items.event.EventContent
import com.markettwits.core_ui.items.event.consumed
import com.markettwits.core_ui.items.event.triggered
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Message
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.State

internal object ForgotPasswordReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            is Message.Failed -> copy(
                isLoading = false,
                event = triggered(EventContent(false, msg.message))
            )

            Message.Loading -> copy(isLoading = true, event = consumed())
            Message.OnConsumedEvent -> copy(event = consumed())
            Message.Editing -> copy(sent = false, event = consumed())
            is Message.OnValueChanged -> copy(email = msg.email)
            is Message.Countdown -> copy(secondsLeft = msg.seconds)
            is Message.Success -> copy(
                email = msg.email,
                lastSentTo = msg.email,
                secondsLeft = msg.cooldown,
                sent = true,
                event = consumed(),
                isLoading = false,
            )
        }
    }
}
