package com.markettwits.sportsouce.starts.favorites.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun FavoritesEmptyCard(
    modifier: Modifier = Modifier,
    onRefresh: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(SauceSpacing.large),
        contentAlignment = Alignment.Center,
    ) {
        SauceListStateCard(
            title = "Избранных стартов пока нет",
            description = "Добавьте старты в избранное, чтобы быстро находить интересные вам мероприятия и следить за обновлениями.\nНажмите на иконку ♥ на карточке старта, чтобы добавить его в избранное.",
            icon = Icons.Default.FavoriteBorder,
            iconTint = SauceTheme.colors.danger.content,
            iconContainerColor = SauceTheme.colors.danger.container,
            primaryAction = onRefresh?.let {
                SauceStateAction(
                    label = "Обновить",
                    onClick = it,
                )
            },
        )
    }
}
