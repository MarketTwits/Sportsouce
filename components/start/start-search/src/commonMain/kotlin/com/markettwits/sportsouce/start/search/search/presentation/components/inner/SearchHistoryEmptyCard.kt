package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction

@Composable
fun SearchHistoryEmptyCard(
    modifier: Modifier = Modifier,
    onOpenFilters: (() -> Unit)? = null,
) {
    SauceListStateCard(
        title = "История поиска пуста",
        description = "Начните вводить название старта или выберите фильтры.",
        icon = Icons.Outlined.Search,
        primaryAction = onOpenFilters?.let {
            SauceStateAction(
                label = "Открыть фильтры",
                onClick = it,
                variant = SauceButtonVariant.Soft,
            )
        },
        modifier = modifier.padding(horizontal = 16.dp, vertical = 24.dp),
    )
}
