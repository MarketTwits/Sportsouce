package com.markettwits.sportsouce.edit_profile.sign_out.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.Message
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.State

object EditProfileSignOutReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State = when (msg) {
        Message.Started -> State(busy = true)
        Message.Failed -> State(failed = true)
    }
}
