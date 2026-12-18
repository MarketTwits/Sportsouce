package com.markettwits.sportsouce.unauthorized.presentation.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.essenty.lifecycle.doOnResume
import com.markettwits.sportsouce.unauthorized.domain.UnauthorizedProfileUseCase
import com.markettwits.sportsouce.unauthorized.domain.GuestWelcomeRepository
import com.markettwits.sportsouce.unauthorized.domain.GuestWelcomeContent
import com.markettwits.sportsouce.unauthorized.domain.LocalGuestWelcomeRepository
import com.arkivanov.essenty.lifecycle.doOnDestroy
import kotlinx.coroutines.cancel
import com.markettwits.sportsouce.unauthorized.presentation.components.UnAuthorizedProfileUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.serializer

class UnAuthorizedProfileComponentBase(
    context: ComponentContext,
    private val useCase: UnauthorizedProfileUseCase,
    private val goAuthProfile: () -> Unit,
    private val goSignIn: () -> Unit,
    private val welcomeRepository: GuestWelcomeRepository = LocalGuestWelcomeRepository,
) : UnAuthorizedProfileComponent, ComponentContext by context {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    override val state: MutableValue<UnAuthorizedProfileUiState> = MutableValue(
        stateKeeper.consume(
            key = "PROFILE_STATE",
            UnAuthorizedProfileUiState.serializer()
        ) ?: UnAuthorizedProfileUiState.Loading
    )


    private var welcomeIntroConsumed = stateKeeper.consume("WELCOME_INTRO", Boolean.serializer()) ?: false
    private var welcomeRefreshJob: Job? = null
    private var selectOnReturn = false
    private var checkJob: Job? = null

    init {
        lifecycle.doOnDestroy { scope.cancel() }
        stateKeeper.register("WELCOME_INTRO", Boolean.serializer()) { welcomeIntroConsumed }
        lifecycle.doOnResume {
            check()
        }
        stateKeeper.register(
            key = "PROFILE_STATE",
            UnAuthorizedProfileUiState.serializer()
        ) { state.value }
    }

    override fun onTabHidden() {
        val current = state.value as? UnAuthorizedProfileUiState.Error
        selectOnReturn = current != null && current.welcome != GuestWelcomeContent.Local
    }

    private fun check() {
        if (checkJob?.isActive == true) return
        // Keep the welcome photograph mounted while rechecking on return from the auth stack.
        if (state.value !is UnAuthorizedProfileUiState.Error) state.value = UnAuthorizedProfileUiState.Loading
        checkJob = scope.launch {
            useCase.authorize().fold(
                onSuccess = {
                    goAuthProfile()
                },
                onFailure = {
                    if (state.value !is UnAuthorizedProfileUiState.Error || selectOnReturn) {
                        selectOnReturn = false
                        state.value = UnAuthorizedProfileUiState.Error(it.message.toString(), welcomeRepository.cachedContent())
                    }
                    refreshWelcomeContent()
                }
            )
        }
    }

    private fun refreshWelcomeContent() {
        if (welcomeRefreshJob?.isActive == true) return
        welcomeRefreshJob = scope.launch {
            welcomeRepository.refresh()
            val current = state.value as? UnAuthorizedProfileUiState.Error ?: return@launch
            if (current.welcome == GuestWelcomeContent.Local) {
                val welcome = welcomeRepository.cachedContent()
                if (state.value === current) state.value = current.copy(welcome = welcome)
            }
        }
    }

    override fun consumeWelcomeIntro(): Boolean {
        val playIntro = !welcomeIntroConsumed
        welcomeIntroConsumed = true
        return playIntro
    }

    override fun signIn() {
        goSignIn()
    }
}
