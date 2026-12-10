package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.filter.SauceFilterSummaryBar
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.filter.presentation.components.filterDateLabel

@Composable
internal fun SearchFilterContent(
    filter: StartFilterUi,
    onClickPanel: () -> Unit,
    onClickRemoveFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SauceFilterSummaryBar(
        summary = filter.selectedSummary(),
        onOpenFilters = onClickPanel,
        onReset = onClickRemoveFilter,
        modifier = modifier,
        activeCount = filter.activeCount,
    )
}

private fun StartFilterUi.selectedSummary(): String {
    val from = fromDate?.filterDateLabel()
    val to = toDate?.filterDateLabel()
    val period = when {
        from != null && to != null -> if (from == to) from else "$from – $to"
        from != null -> "С $from"
        to != null -> "По $to"
        else -> null
    }
    return (listOfNotNull(period) + items.flatMap { it.selected }).joinToString(" · ")
}
