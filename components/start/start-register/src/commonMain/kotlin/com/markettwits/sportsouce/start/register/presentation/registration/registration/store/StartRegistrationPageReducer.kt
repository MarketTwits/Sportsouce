package com.markettwits.sportsouce.start.register.presentation.registration.registration.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.start.register.presentation.registration.registration.components.getRegistrationsStage
import com.markettwits.sportsouce.start.register.presentation.registration.registration.store.StartRegistrationPageStore.Message
import com.markettwits.sportsouce.start.register.presentation.registration.registration.store.StartRegistrationPageStore.State

object StartRegistrationPageReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            is Message.UpdateStages -> copy(
                stages = msg.stagePage,
                initialDistances = initialDistances.ifEmpty {
                    msg.stagePage.getRegistrationsStage().map { it.distance }
                },
                pagesState = pagesState.copy(isLoading = false, error = null)
            )
            is Message.UpdateEvent -> copy(eventWithContent = msg.eventContent)

            is Message.UpdateStageError -> copy(
                pagesState = pagesState.copy(
                    isLoading = false, error = msg.error
                )
            )

            is Message.UpdateStageLoading -> copy(pagesState = pagesState.copy(isLoading = true, error = null))
        }
    }
}