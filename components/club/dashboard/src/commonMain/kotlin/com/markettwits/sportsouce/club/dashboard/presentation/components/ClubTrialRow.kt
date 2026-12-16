package com.markettwits.sportsouce.club.dashboard.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun ClubTrialRow(onClick: () -> Unit) {
    SauceActionRow(
        title = "Первая тренировка бесплатно",
        subtitle = "Выбрать тренировку",
        icon = Icons.Outlined.EventAvailable,
        iconTint = SauceTheme.colors.action,
        onClick = onClick,
        contentPadding = PaddingValues(SauceSpacing.medium),
    )
}
