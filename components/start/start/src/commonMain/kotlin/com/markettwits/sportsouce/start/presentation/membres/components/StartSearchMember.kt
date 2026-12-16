package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.sportsouce.start.presentation.common.components.AppliedStartFilter
import com.markettwits.sportsouce.start.presentation.common.components.StartAppliedFiltersRow
import com.markettwits.sportsouce.start.presentation.common.components.StartListSearchBar
import com.markettwits.sportsouce.start.presentation.membres.component.StartMembersScreen
import com.markettwits.sportsouce.start.presentation.membres.models.MembersFilterItem

@Composable
internal fun StartSearchMember(modifier: Modifier = Modifier, component: StartMembersScreen) {
    val query by component.filterValue.subscribeAsState()
    val state by component.state.collectAsState()
    val selected = state.selectedFiltersUi.flatMap { section ->
        section.items.filterIsInstance<MembersFilterItem.Selected>().map { section.title to it.title }
    }
    Column(modifier.fillMaxWidth()) {
        StartListSearchBar(
            query = query,
            onQueryChange = component::handleTextFiled,
            onBack = component::back,
            onClear = { component.handleTextFiled("") },
            filterCount = selected.size,
            onFilter = if (state.filtersUi.isNotEmpty()) component::openFilter else null,
        )
        StartAppliedFiltersRow(selected.map { (section, title) ->
            AppliedStartFilter("$section:$title", if (section == "Группа") "Группа $title" else title) {
                component.removeSelectedFilter(section, title)
            }
        })
    }
}
