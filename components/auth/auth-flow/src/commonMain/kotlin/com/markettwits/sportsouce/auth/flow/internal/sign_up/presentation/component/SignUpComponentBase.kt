package com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.RegisteredCredentialSaver
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStoreFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class SignUpComponentBase(
    context: ComponentContext,
    private val storeFactory: SignUpStoreFactory,
    private val registeredCredentialSaver: RegisteredCredentialSaver,
    private val pop: () -> Unit,
    private val profile: () -> Unit,
    private val signIn: () -> Unit,
) : SignUpComponent, ComponentContext by context {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private val store = instanceKeeper.getStore {
        storeFactory.create()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<SignUpStore.State> = store.stateFlow

    override fun obtainEvent(intent: SignUpStore.Intent) {
        store.accept(intent)
    }

    init {
        scope.launch {
            store.labels.collect {
                when (it) {
                    SignUpStore.Label.OnClickBack -> pop()
                    is SignUpStore.Label.OpenProfile -> {
                        runCatching {
                            registeredCredentialSaver.save(
                                phone = it.phone,
                                password = it.password
                            )
                        }.onFailure { if (it is CancellationException) throw it }
                        profile()
                    }
                    SignUpStore.Label.OpenSignIn -> signIn()
                }
            }
        }
    }
}
