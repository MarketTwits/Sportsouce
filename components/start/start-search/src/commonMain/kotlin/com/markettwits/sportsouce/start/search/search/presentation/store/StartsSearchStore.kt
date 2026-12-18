package com.markettwits.sportsouce.start.search.search.presentation.store

import com.arkivanov.mvikotlin.core.store.Store
import com.markettwits.core.errors.api.throwable.SauceError
import com.markettwits.sportsouce.start.search.filter.domain.StartFilter
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.search.domain.StartsSearch
import com.markettwits.sportsouce.start.search.search.presentation.store.StartsSearchStore.*
import com.markettwits.sportsouce.starts.common.domain.StartsListItem

interface StartsSearchStore : Store<Intent, State, Label> {
    data class State(
        val isLoading: Boolean = false,
        val error: SauceError? = null,
        val query: String = "",
        val starts: List<StartsListItem> = emptyList(),
        val searchHistory: List<String> = emptyList(),
        val filter: StartFilterUi = StartFilterUi(emptyList()),
        val sorted: StartFilter.Sorted = StartFilter.Sorted.Popular,
        val isDebouncing: Boolean = false,
    )

    sealed interface Intent {
        data object OnClickRetry : Intent
        data class OnFilterApply(val filter: StartFilterUi, val sorted: StartFilter.Sorted) : Intent
        data class ChangeTextFiled(val value: String) : Intent
        data class OnClickHistoryItem(val value: String) : Intent
        data class OnDeleteHistoryItem(val value: String) : Intent
        data class OnRestoreHistoryItem(val value: String) : Intent
        data class OnClickStart(val startItem: StartsListItem) : Intent
        data object OnClickBack : Intent
        data object OnClickFilter : Intent
        data object OnClickRemoveFilter : Intent
        data object OnClickBrushText : Intent
    }

    sealed interface Message {
        data object Loading : Message
        data object ClearResults : Message
        data class HistoryLoaded(val items: List<String>) : Message
        data class ChangeTextFiled(val value: String) : Message
        data class InfoLoaded(val starts: StartsSearch) : Message
        data class InfoFailed(val error: SauceError) : Message
        data class FilterApply(val filter: StartFilterUi, val sorted: StartFilter.Sorted) : Message
        data class Brush(val brushWithItems: Boolean) : Message
        data class DeleteHistoryItem(val value: String) : Message
        data class RestoreHistoryItem(val value: String) : Message
    }

    sealed interface Label {
        data class OnClickStart(val startItem: StartsListItem) : Label
        data object OnClickBack : Label
        data class OnClickFilter(val filter: StartFilterUi) : Label
    }

}
