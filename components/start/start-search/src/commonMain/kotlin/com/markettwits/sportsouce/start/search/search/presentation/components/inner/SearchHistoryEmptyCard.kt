package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll

@Composable
fun SearchHistoryEmptyCard(
    modifier: Modifier = Modifier,
    onOpenFilters: (() -> Unit)? = null,
) {
    SauceEmptyState(
        title = "История поиска пуста",
        description = "Начните вводить название старта или выберите фильтры.",
        illustration = SauceEmptyIllustration.Search,
        primaryAction = onOpenFilters?.let {
            SauceStateAction(
                label = "Открыть фильтры",
                onClick = it,
                variant = SauceButtonVariant.Soft,
            )
        },
        modifier = modifier.fillMaxSize().sauceVerticalScroll(rememberScrollState()),
    )
}
