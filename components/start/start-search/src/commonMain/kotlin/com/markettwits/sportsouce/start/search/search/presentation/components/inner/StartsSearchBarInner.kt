package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton

@Composable
fun StartsSearchBarInner(
    modifier: Modifier = Modifier,
    query: String = "",
    isWithFilter: Boolean,
    filterCount: Int = if (isWithFilter) 1 else 0,
    onQueryChanged: (String) -> Unit,
    onBrushClicked: () -> Unit,
    onFilterClicked: () -> Unit,
    onClickBack: () -> Unit,
    onClickVoiceSearch: (() -> Unit)? = null,
) {
    SauceSearchBar(
        modifier = modifier,
        query = query,
        placeholder = "Поиск старта",
        onQueryChange = onQueryChanged,
        onBack = onClickBack,
        onClear = onBrushClicked,
        onVoiceSearch = onClickVoiceSearch,
        textStyle = MaterialTheme.typography.bodyMedium,
        actions = {
            SauceTopBarFilterButton(
                onClick = onFilterClicked,
                active = isWithFilter,
                count = filterCount,
            )
        },
    )
}
