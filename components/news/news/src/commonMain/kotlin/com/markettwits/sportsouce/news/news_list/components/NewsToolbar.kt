package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton
import com.markettwits.core_ui.items.components.topbar.TopBarBase

@Composable
fun NewsToolbar(
    selectedHashtagsCount: Int,
    onBack: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    TopBarBase(
        title = "Новости",
        titleMaxLines = 1,
        endAction = {
            SauceTopBarFilterButton(onClick = onOpenFilters, count = selectedHashtagsCount, label = "Фильтр хештегов")
        },
        goBack = onBack,
    )
}
