package com.markettwits.sportsouce.starts.favorites.presentation.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.markettwits.sportsouce.starts.favorites.presentation.store.StartsPopularStore.Message
import com.markettwits.sportsouce.starts.favorites.presentation.store.StartsPopularStore.State

internal object StartsPopularReducer : Reducer<State, Message> {
    override fun State.reduce(msg: Message): State {
        return when (msg) {
            is Message.Failed -> copy(
                isLoading = false,
                isError = true,
                error = msg.error
            )

            is Message.Loaded -> copy(
                isLoading = false,
                isError = false,
                error = null,
                starts = msg.starts,
                removedStartIds = emptySet() // Reset removed IDs on refresh
            )

            is Message.Loading -> copy(isLoading = true)

            is Message.StartDeletionStarted -> copy(
                deletingStartIds = deletingStartIds + msg.startId
            )

            is Message.StartDeletionCompleted -> {
                if (msg.success) {
                    copy(
                        deletingStartIds = deletingStartIds - msg.startId,
                        removedStartIds = removedStartIds + msg.startId
                    )
                } else {
                    // If failed, just remove from deleting
                    copy(
                        deletingStartIds = deletingStartIds - msg.startId
                    )
                }
            }

            is Message.StartAdditionStarted -> copy(
                deletingStartIds = deletingStartIds + msg.startId
            )

            is Message.StartAdditionCompleted -> copy(
                deletingStartIds = deletingStartIds - msg.start.id,
                removedStartIds = if (msg.success) removedStartIds - msg.start.id else removedStartIds,
                // A refresh may have dropped the row while the undo action was available.
                starts = if (msg.success && starts.none { it.id == msg.start.id }) listOf(msg.start) + starts else starts,
            )
        }
    }
}
