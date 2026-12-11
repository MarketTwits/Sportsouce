package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
fun NewsEmptyState(
    modifier: Modifier = Modifier,
    onResetFilters: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        SauceListStateCard(
            title = "Ничего не найдено",
            description = "Попробуйте выбрать другую категорию или убрать часть хештегов, чтобы увидеть больше новостей.",
            icon = Icons.Default.Newspaper,
            primaryAction = onResetFilters?.let {
                SauceStateAction(
                    label = "Сбросить фильтры",
                    onClick = it,
                )
            },
        )
    }
}
