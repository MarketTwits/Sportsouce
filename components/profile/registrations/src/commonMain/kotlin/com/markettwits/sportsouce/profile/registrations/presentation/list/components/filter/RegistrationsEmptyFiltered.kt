package com.markettwits.sportsouce.profile.registrations.presentation.list.components.filter

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
internal fun RegistrationsEmptyFiltered(
    modifier: Modifier = Modifier,
    onResetFilters: (() -> Unit)? = null,
) {
    SauceListStateCard(
        title = "Нет результатов",
        description = "Попробуйте изменить или сбросить фильтры",
        icon = Icons.Default.FilterList,
        primaryAction = onResetFilters?.let {
            SauceStateAction(
                label = "Сбросить фильтры",
                onClick = it,
            )
        },
        modifier = modifier,
    )
}