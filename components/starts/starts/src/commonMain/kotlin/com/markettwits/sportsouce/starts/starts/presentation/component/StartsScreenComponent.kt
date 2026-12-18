package com.markettwits.sportsouce.starts.starts.presentation.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.*
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.arkivanov.essenty.lifecycle.doOnResume
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterComponent
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import com.markettwits.sportsouce.starts.starts.domain.StartsRepository

class StartsScreenComponent(
    componentContext: ComponentContext,
    private val dataSource: StartsRepository,
    private val toDetail: (StartsListItem) -> Unit,
    private val toSearch: () -> Unit,
    private val toSettings: () -> Unit,
) : ComponentContext by componentContext, StartsScreen {

    private val keeper =
        instanceKeeper.getOrCreate(StartsInstanceKeeper::class) { StartsInstanceKeeper(dataSource) }

    private val filterNavigation = SlotNavigation<StartFilterUi>()
    override val personalFilter = childSlot(
        source = filterNavigation,
        serializer = StartFilterUi.serializer(),
        handleBackButton = true,
    ) { initial, context ->
        StartFilterComponent.create(
            context, initial, onDismiss = filterNavigation::dismiss,
            onApply = { filter ->
                filterNavigation.dismiss { keeper.applyPersonalFilter(filter) }
            },
        )
    }

    override fun editPersonalFilter() {
        val tab = (starts.value as? StartsUiState.Success)?.tabs?.getOrNull(StartsRepository.PERSONAL_PAGE)
        filterNavigation.activate(tab?.personalFilter ?: StartFilterUi(emptyList()))
    }

    init {
        lifecycle.doOnResume { keeper.onResume() }
    }

    override fun onItemClick(startItem: StartsListItem) {
        toDetail(startItem)
    }

    override fun onSearchClick() {
        toSearch()
    }

    override fun onSettingsClick() {
        toSettings()
    }

    override fun retry(page: Int) {
        keeper.retry(page)
    }

    override fun onPageSelected(page: Int) {
        if (page != StartsRepository.PERSONAL_PAGE && personalFilter.value.child != null) filterNavigation.dismiss()
        keeper.onPageSelected(page)
    }

    override fun onLoadNext(page: Int) {
        keeper.loadNext(page)
    }

    override val starts: Value<StartsUiState> = keeper.starts

}
