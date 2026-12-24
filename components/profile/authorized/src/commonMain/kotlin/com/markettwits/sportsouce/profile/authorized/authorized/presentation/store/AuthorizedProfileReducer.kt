package com.markettwits.sportsouce.profile.authorized.authorized.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore.Message
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStore.State

object AuthorizedProfileReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            is Message.Loading -> copy(isLoading = true, isRefreshing = msg.forced, error = null)
            is Message.LoadingFailed -> copy(isLoading = false, isRefreshing = false, error = msg.error)
            is Message.LoadingSuccess -> copy(
                user = msg.user, isLoading = false, isRefreshing = false, error = null,
                summary = summary.takeIf { user?.id == msg.user.id },
            )
            is Message.SportsLoaded -> copy(sports = msg.sports)
            is Message.SummaryLoaded -> if (msg.userId == user?.id) copy(summary = msg.summary) else this
            is Message.RecentStartsLoaded -> copy(recentStarts = msg.starts)
        }
    }
}
