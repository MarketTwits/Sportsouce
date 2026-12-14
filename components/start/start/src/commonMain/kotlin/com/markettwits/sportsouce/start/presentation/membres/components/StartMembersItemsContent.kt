package com.markettwits.sportsouce.start.presentation.membres.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import com.markettwits.core.errors.api.composable.SauceErrorScreen
import com.markettwits.core.errors.api.composable.rememberSauceError
import com.markettwits.core.paging.fold
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.sportsouce.start.presentation.common.components.StartEmptySearchResultCard
import com.markettwits.sportsouce.start.presentation.membres.models.StartMembersUi

@Composable
fun StartMembersItemsContent(
    modifier: Modifier = Modifier,
    totalCount: Int,
    items: LazyPagingItems<StartMembersUi>,
    hasSearchCriteria: Boolean,
) {
    AdaptivePane {
        items.fold(onLoading = {
            StartMembersShimmer(modifier = modifier, showCount = totalCount > 0)
        }, onException = {
            it.rememberSauceError().SauceErrorScreen(
                modifier = modifier.fillMaxSize(),
                onClickRetry = items::retry
            )
        }, onSuccess = {
            StartMembersPagedList(
                modifier = modifier,
                totalCount = totalCount,
                items = items,
                itemContent = { member ->
                    StartMemberCard(member)
                }
            )
        }, onEmpty = {
            StartEmptySearchResultCard(
                title = if (hasSearchCriteria) "Участники не найдены" else "Участников пока нет",
                message = if (hasSearchCriteria) "Измените запрос или сбросьте фильтры."
                else "Подтверждённые регистрации появятся здесь.",
            )
        })
    }
}
