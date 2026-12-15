package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll

@Composable
internal fun FavoritesEmptyCard(
    modifier: Modifier = Modifier,
    onRefresh: (() -> Unit)? = null,
) {
    SauceEmptyState(
        modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
        title = "Избранных стартов пока нет",
        description = "Нажмите на сердечко в карточке старта, чтобы сохранить его здесь.",
        illustration = SauceEmptyIllustration.Favorites,
        primaryAction = onRefresh?.let {
            SauceStateAction(
                label = "Обновить",
                onClick = it,
            )
        },
    )
}
