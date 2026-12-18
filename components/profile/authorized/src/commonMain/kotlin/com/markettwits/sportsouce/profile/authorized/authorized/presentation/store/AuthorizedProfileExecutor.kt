package com.markettwits.sportsouce.profile.authorized.authorized.presentation.store

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.markettwits.IntentAction
import com.markettwits.core.errors.api.throwable.isNetworkConnectionError
import com.markettwits.core.errors.api.throwable.mapToSauceError
import com.markettwits.core.log.LogTagProvider
import com.markettwits.core.log.errorLog
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfileInteractor
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserSocialNetworkIntent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore.*
import com.markettwits.sportsouce.starts.recent.domain.StartRecentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

class AuthorizedProfileExecutor(
    private val interactor: UserProfileInteractor,
    private val recentRepository: StartRecentRepository,
    private val exceptionTracker: ExceptionTracker,
    private val action: IntentAction,
) : CoroutineExecutor<Intent, Unit, State, Message, Unit>(), LogTagProvider {

    override val tag: String = "AuthorizedProfileExecutor"
    private var loadJob: Job? = null

    override fun executeIntent(intent: Intent) {
        when (intent) {
            is Intent.RemoveRecent -> editHistory { recentRepository.remove(intent.id) }
            Intent.ClearRecent -> editHistory { recentRepository.clear() }
            is Intent.Refresh -> launch(false)
            is Intent.Retry -> launch(true)
            is Intent.OnClickUserSocialNetwork -> handleUserSocialNetwork(intent.intent)
        }
    }

    override fun executeAction(action: Unit) {
        observeRecentStarts()
    }

    private fun handleUserSocialNetwork(intent: UserSocialNetworkIntent) {
        when (intent) {
            is UserSocialNetworkIntent.Link -> action.openWebPage(intent.value)
            is UserSocialNetworkIntent.Phone -> action.openPhone(intent.value)
        }
    }

    private fun launch(forced: Boolean) {
        if (!forced && loadJob?.isActive == true) return
        loadJob?.cancel()
        loadJob = scope.launch {
            interactor.userProfile(forced)
                .onStart { dispatch(Message.Loading(forced)) }
                .catch { throwable ->
                    if (!throwable.isNetworkConnectionError())
                        exceptionTracker.reportException(throwable, "#UserProfile#launch")
                    errorLog { "Fail to fetch userProfile $throwable" }
                    dispatch(Message.LoadingFailed(throwable.mapToSauceError()))
                }
                .collect { dispatch(Message.LoadingSuccess(it)) }
        }
    }

    private fun editHistory(change: suspend () -> Result<Unit>) {
        scope.launch {
            change().onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
                dispatch(Message.LoadingFailed(it.mapToSauceError()))
            }
        }
    }

    private fun observeRecentStarts() {
        scope.launch {
            recentRepository.recentStarts.collect { starts ->
                dispatch(Message.RecentStartsLoaded(starts))
            }
        }
    }
}
