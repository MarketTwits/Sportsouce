package com.markettwits.sportsouce.start.search.filter.presentation.component

import com.arkivanov.decompose.ComponentContext
import com.markettwits.getOrCreateKoinScope
import com.markettwits.sportsouce.start.search.filter.di.startFilterModule
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore
import kotlinx.coroutines.flow.StateFlow

interface StartFilterComponent {
    fun obtainEvent(event: StartFilterStore.Intent)
    val value: StateFlow<StartFilterStore.State>

    companion object {
        fun create(
            context: ComponentContext,
            initial: StartFilterUi,
            onDismiss: () -> Unit,
            onApply: (StartFilterUi) -> Unit,
        ): StartFilterComponent = StartFilterComponentBase(
            context = context,
            storeFactory = context.getOrCreateKoinScope(listOf(startFilterModule)).get(),
            filterUi = initial,
            pop = onDismiss,
            show = { filter, _ -> onApply(filter) },
        )
    }
}