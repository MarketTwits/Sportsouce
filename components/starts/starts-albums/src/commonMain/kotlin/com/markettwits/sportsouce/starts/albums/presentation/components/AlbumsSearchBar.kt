package com.markettwits.sportsouce.starts.albums.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager
import com.markettwits.core_ui.items.components.topbar.SauceSearchBar
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton

@Composable
internal fun AlbumsSearchBar(
    query: String,
    withFilter: Boolean,
    onQueryChanged: (String) -> Unit,
    onFilters: () -> Unit,
    onBack: () -> Unit,
    filterCount: Int = if (withFilter) 1 else 0,
) {
    val focus = LocalFocusManager.current
    SauceSearchBar(
        query = query,
        placeholder = "Поиск фотоальбомов",
        onQueryChange = onQueryChanged,
        onBack = onBack,
        onClear = { onQueryChanged("") },
        onSearch = { focus.clearFocus() },
        actions = {
            SauceTopBarFilterButton(
                active = withFilter,
                count = filterCount,
                onClick = {
                    focus.clearFocus()
                    onFilters()
                },
            )
        },
    )
}
