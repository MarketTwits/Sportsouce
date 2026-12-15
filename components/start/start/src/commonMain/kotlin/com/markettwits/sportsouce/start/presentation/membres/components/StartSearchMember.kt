package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.sportsouce.start.presentation.common.components.StartListSearchBar
import com.markettwits.sportsouce.start.presentation.membres.component.StartMembersScreen
import com.markettwits.sportsouce.start.presentation.membres.models.MembersFilterItem

@OptIn(ExperimentalLayoutApi::class)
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
        if (selected.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = SauceSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                selected.forEach { (section, title) ->
                    FilterChipBase(
                        modifier = Modifier.widthIn(max = 260.dp),
                        selected = true,
                        onClick = { component.removeSelectedFilter(section, title) },
                        label = if (section == "Группа") "Группа $title" else title,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
