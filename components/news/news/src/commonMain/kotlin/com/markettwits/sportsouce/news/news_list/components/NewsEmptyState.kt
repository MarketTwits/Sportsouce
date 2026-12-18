package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll

@Composable
fun NewsEmptyState(
    modifier: Modifier = Modifier,
    onResetFilters: (() -> Unit)? = null,
) {
    SauceEmptyState(
        modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
        title = if (onResetFilters == null) "Новостей пока нет" else "Ничего не найдено",
        description = if (onResetFilters == null) "Здесь появятся новости о стартах и соревнованиях."
        else "Выберите другую категорию или уберите часть хештегов.",
        illustration = SauceEmptyIllustration.News,
        primaryAction = onResetFilters?.let {
            SauceStateAction(
                label = "Сбросить фильтры",
                onClick = it,
            )
        },
    )
}
