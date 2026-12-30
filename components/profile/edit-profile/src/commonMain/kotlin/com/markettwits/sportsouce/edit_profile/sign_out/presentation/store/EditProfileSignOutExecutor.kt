package com.markettwits.sportsouce.edit_profile.sign_out.presentation.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.sportsouce.edit_profile.sign_out.domain.SignOutUseCase
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.store.EditProfileSignOutStore.*
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class EditProfileSignOutExecutor(private val useCase: SignOutUseCase) :
    CoroutineExecutor<Intent, Unit, State, Message, Label>() {
    override fun executeIntent(intent: Intent) {
        if (state().busy) return
        when (intent) {
            Intent.Dismiss -> publish(Label.Dismiss)
            Intent.SignOut -> signOut()
        }
    }

    private fun signOut() {
        dispatch(Message.Started)
        scope.launch {
            val result = useCase.signOut()
            ensureActive()
            if (result.isSuccess) publish(Label.SignOut) else dispatch(Message.Failed)
        }
    }
}
