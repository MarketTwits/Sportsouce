package com.markettwits.sportsouce.start.search.search.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore.Message
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore.State

object StartsSearchReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            Message.ClearResults -> copy(isLoading = false, isDebouncing = false, error = null, starts = emptyList())
            is Message.HistoryLoaded -> copy(searchHistory = msg.items)
            is Message.Brush -> {
                if (msg.brushWithItems) copy(query = "", starts = emptyList()) else copy(query = "")
            }

            is Message.InfoFailed -> copy(error = msg.error, isLoading = false)
            is Message.InfoLoaded -> copy(
                error = null,
                isLoading = false,
                starts = msg.starts.items,
                searchHistory = msg.starts.searches
            )

            is Message.ChangeTextFiled -> copy(query = msg.value, error = null, isLoading = true, isDebouncing = true)
            is Message.Loading -> copy(isLoading = true, isDebouncing = false, error = null)
            is Message.FilterApply -> copy(filter = msg.filter, sorted = msg.sorted)
            is Message.DeleteHistoryItem -> copy(searchHistory = searchHistory.filter { it != msg.value })
            is Message.RestoreHistoryItem -> copy(
                searchHistory = listOf(msg.value) + searchHistory.filterNot { it == msg.value },
            )
        }
    }
}