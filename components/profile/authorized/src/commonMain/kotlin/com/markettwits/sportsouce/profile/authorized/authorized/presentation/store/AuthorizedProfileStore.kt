package com.markettwits.sportsouce.profile.authorized.authorized.presentation.store

import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfile
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserSocialNetworkIntent
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore.State
import com.markettwits.sportsouce.profile.results.domain.ResultsSummary
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

interface AuthorizedProfileStore : Store<AuthorizedProfileStore.Intent, State, Unit> {

    data class State(
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val error: SauceError? = null,
        val user: UserProfile? = null,
        val sports: Map<Int, String> = emptyMap(),
        val summary: ResultsSummary? = null,
        val recentStarts: List<StartsListItem> = emptyList(),
    )

    sealed interface Intent {
        data class RemoveRecent(val id: Int) : Intent
        data object ClearRecent : Intent
        data object Refresh : Intent
        data object Retry : Intent
        data class OnClickUserSocialNetwork(val intent: UserSocialNetworkIntent) : Intent
    }

    sealed interface Message {
        data class Loading(val forced: Boolean) : Message
        data class LoadingFailed(val error: SauceError) : Message
        data class LoadingSuccess(val user: UserProfile) : Message
        data class SportsLoaded(val sports: Map<Int, String>) : Message
        data class SummaryLoaded(val userId: Int, val summary: ResultsSummary) : Message
        data class RecentStartsLoaded(val starts: List<StartsListItem>) : Message
    }

}
