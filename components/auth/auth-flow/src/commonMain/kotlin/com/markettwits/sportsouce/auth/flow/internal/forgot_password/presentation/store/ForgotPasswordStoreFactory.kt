package com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.domain.use_case.ForgotPasswordUseCase
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Intent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.Label
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore.State

internal class ForgotPasswordStoreFactory(
    private val storeFactory: StoreFactory,
    private val useCase: ForgotPasswordUseCase
) {
    fun create(email: String = ""): ForgotPasswordStore = ForgotPasswordStoreImpl(email)
    private inner class ForgotPasswordStoreImpl(email: String) :
        ForgotPasswordStore,
        Store<Intent, State, Label> by storeFactory.create(
            name = "ForgotPasswordStore",
            initialState = State(email = email),
            bootstrapper = SimpleBootstrapper(Unit),
            executorFactory = { ForgotPasswordExecutor(useCase) },
            reducer = ForgotPasswordReducer
        )
}
