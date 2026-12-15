package com.markettwits.sportsouce.profile.registrations.presentation.list.components.filter

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
internal fun RegistrationsEmptyFiltered(
    modifier: Modifier = Modifier,
    onResetFilters: (() -> Unit)? = null,
) {
    SauceEmptyState(
        title = "Нет результатов",
        description = "Попробуйте изменить или сбросить фильтры",
        illustration = SauceEmptyIllustration.Search,
        primaryAction = onResetFilters?.let {
            SauceStateAction(
                label = "Сбросить фильтры",
                onClick = it,
            )
        },
        modifier = modifier,
    )
}
