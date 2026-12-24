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
import com.markettwits.sportsouce.profile.authorized.authorized.domain.personalRegistrations
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore.*
import com.markettwits.sportsouce.starts.recent.domain.StartRecentRepository
import kotlinx.coroutines.CancellationException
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
    private var sportsJob: Job? = null
    private var summaryJob: Job? = null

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
            var requestedSummary = false
            interactor.userProfile(forced)
                .onStart { dispatch(Message.Loading(forced)) }
                .catch { throwable ->
                    if (!throwable.isNetworkConnectionError())
                        exceptionTracker.reportException(throwable, "#UserProfile#launch")
                    errorLog { "Fail to fetch userProfile $throwable" }
                    dispatch(Message.LoadingFailed(throwable.mapToSauceError()))
                }
                .collect { user ->
                    val changed = state().user?.id != user.id
                    dispatch(Message.LoadingSuccess(user))
                    if (changed) {
                        summaryJob?.cancel()
                        requestedSummary = false
                    }
                    val registrations = user.personalRegistrations()
                    if (registrations.isEmpty()) return@collect
                    loadSports(registrations.map { it.startId }.filter { it > 0 }.toSet())
                    if (!requestedSummary && (forced || changed ||
                            (state().summary == null && summaryJob?.isActive != true))) {
                        requestedSummary = true
                        loadSummary(user.id)
                    }
                }
        }
    }

    private fun loadSports(ids: Set<Int>) {
        if (sportsJob?.isActive == true || ids.all(state().sports::containsKey)) return
        sportsJob = scope.launch {
            interactor.registrationSports(ids)
                .catch { /* The local registration labels remain available offline. */ }
                .collect { dispatch(Message.SportsLoaded(it)) }
        }
    }

    private fun loadSummary(userId: Int) {
        summaryJob?.cancel()
        summaryJob = scope.launch {
            val summary = try {
                interactor.resultsSummary()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Optional times must not replace the registration charts with a profile error.
                return@launch
            }
            dispatch(Message.SummaryLoaded(userId, summary))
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
