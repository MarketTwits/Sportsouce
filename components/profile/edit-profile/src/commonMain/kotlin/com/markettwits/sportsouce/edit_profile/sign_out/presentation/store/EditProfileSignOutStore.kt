package com.markettwits.sportsouce.edit_profile.sign_out.presentation.store

import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.*

interface EditProfileSignOutStore : Store<Intent, State, Label> {
    data class State(val busy: Boolean = false, val failed: Boolean = false)

    sealed interface Intent {
        data object Dismiss : Intent
        data object SignOut : Intent
    }

    sealed interface Message {
        data object Started : Message
        data object Failed : Message
    }

    sealed interface Label {
        data object Dismiss : Label
        data object SignOut : Label
    }
}
