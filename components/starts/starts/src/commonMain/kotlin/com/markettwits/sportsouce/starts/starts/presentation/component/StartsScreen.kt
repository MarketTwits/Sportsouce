package com.markettwits.sportsouce.starts.starts.presentation.component

import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.Value
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterComponent
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.starts.common.domain.StartsListItem


interface StartsScreen {
    val personalFilter: Value<ChildSlot<StartFilterUi, StartFilterComponent>>
    fun editPersonalFilter()
    fun onItemClick(startItem: StartsListItem)
    fun onSearchClick()
    fun onSettingsClick()
    fun retry(page: Int)
    fun onPageSelected(page: Int)
    fun onLoadNext(page: Int)
    val starts: Value<StartsUiState>
}
