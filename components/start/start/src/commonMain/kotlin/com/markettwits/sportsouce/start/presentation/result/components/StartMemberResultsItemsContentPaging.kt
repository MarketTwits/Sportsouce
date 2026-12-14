package com.markettwits.sportsouce.start.presentation.result.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.paging.fold
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.sportsouce.start.presentation.common.components.StartEmptySearchResultCard
import com.markettwits.sportsouce.start.presentation.result.model.MemberResult

@Composable
fun StartMemberResultsItemsContentPaging(
    modifier: Modifier = Modifier,
    totalCount: Int,
    items: LazyPagingItems<MemberResult>,
    protocol: Map<Int, MemberResult> = emptyMap(),
    mine: Set<Int> = emptySet(),
    selected: Int? = null,
    onFind: (() -> Unit)? = null,
    onClickMemberResult: (MemberResult) -> Unit,
) {
    AdaptivePane {
        items.fold(
            onLoading = {
                StartMemberResultsShimmer(modifier = modifier, showCount = totalCount > 0)
            },
            onException = {
                it.rememberSauceError().SauceErrorScreen(
                    modifier = modifier.fillMaxSize(),
                    onClickRetry = items::refresh
                )
            },
            onSuccess = {
                StartMemberResultsPagedList(
                    modifier = modifier,
                    totalCount = totalCount,
                    items = items,
                    protocol = protocol,
                    mine = mine,
                    selected = selected,
                    onFind = onFind,
                    onClickMemberResult = onClickMemberResult
                )
            },
            onEmpty = {
                StartEmptySearchResultCard(
                    title = "Результаты не найдены",
                    message = "По текущим фильтрам и поисковому запросу нет совпадений. Попробуйте изменить параметры поиска или очистить фильтры."
                )
            }
        )
    }
}
