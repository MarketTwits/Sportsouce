package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.sportsouce.start.presentation.common.components.StartEmptySearchResultCard
import com.markettwits.sportsouce.start.presentation.common.components.StartSearchListContent
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
fun StartMemberResultsItemsContentPaging(
    modifier: Modifier = Modifier,
    totalCount: Int,
    items: LazyPagingItems<MemberResult>,
    filtered: Boolean,
    protocol: Map<Int, MemberResult> = emptyMap(),
    mine: Set<Int> = emptySet(),
    selected: Int? = null,
    onFind: (() -> Unit)? = null,
    onClickMemberResult: (MemberResult) -> Unit,
) {
    StartSearchListContent(
        modifier = modifier,
        items = items,
        totalCount = totalCount,
        retry = items::refresh,
        loading = { StartMemberResultsShimmer(modifier = modifier, showCount = totalCount > 0) },
        empty = { EmptyMemberResults(filtered, modifier) },
    ) { listModifier, state, countState ->
        StartMemberResultsPagedList(
            modifier = listModifier,
            state = state,
            totalCount = totalCount,
            countState = countState,
            items = items,
            protocol = protocol,
            mine = mine,
            selected = selected,
            onFind = onFind,
            onClickMemberResult = onClickMemberResult,
        )
    }
}

@Composable
internal fun EmptyMemberResults(filtered: Boolean, modifier: Modifier = Modifier) {
    if (filtered) {
        StartEmptySearchResultCard(
            modifier = modifier,
            title = "Результаты не найдены",
            message = "Измените запрос или сбросьте фильтры.",
        )
    } else {
        SauceEmptyState(
            modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
            title = "Таблица результатов пока пуста",
            description = "Места и время участников появятся здесь после публикации.",
            illustration = SauceEmptyIllustration.Medal,
        )
    }
}
