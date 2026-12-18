package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.sportsouce.start.presentation.common.components.StartEmptySearchResultCard
import com.markettwits.sportsouce.start.presentation.common.components.StartSearchListContent
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

@Composable
fun StartMembersItemsContent(
    modifier: Modifier = Modifier,
    totalCount: Int,
    items: LazyPagingItems<StartMembersUi>,
    hasSearchCriteria: Boolean,
) {
    StartSearchListContent(
        modifier = modifier,
        items = items,
        totalCount = totalCount,
        retry = items::retry,
        loading = { StartMembersShimmer(modifier = modifier, showCount = totalCount > 0) },
        empty = {
            StartEmptySearchResultCard(
                title = if (hasSearchCriteria) "Участники не найдены" else "Участников пока нет",
                message = if (hasSearchCriteria) "Измените запрос или сбросьте фильтры."
                else "Подтверждённые регистрации появятся здесь.",
            )
        },
    ) { listModifier, state, countState ->
        StartMembersPagedList(
            modifier = listModifier,
            state = state,
            totalCount = totalCount,
            countState = countState,
            items = items,
            itemContent = { member -> StartMemberCard(member) },
        )
    }
}
