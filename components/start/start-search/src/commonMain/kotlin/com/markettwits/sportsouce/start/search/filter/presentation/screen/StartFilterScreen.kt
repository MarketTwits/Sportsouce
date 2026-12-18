package com.markettwits.sportsouce.start.search.filter.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.filter.SauceFilterSidePanel
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterComponent
import com.markettwits.sportsouce.start.search.filter.presentation.components.StartFilterContent
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore


@Composable
fun StartFilterScreen(
    component: StartFilterComponent,
    title: String = "Фильтры",
    description: String? = null,
    allowEmpty: Boolean = true,
) {

    val state by component.value.collectAsState()
    val dismiss = { component.obtainEvent(StartFilterStore.Intent.GoBack) }

    DefaultModalBottomSheet(
        modifier = Modifier.sauceKeyboardShortcuts(onEscape = dismiss),
        title = title,
        onDismissRequest = dismiss,
    ) {
        StartFilterContent(state, component::obtainEvent, description, allowEmpty)
    }
}


@Composable
fun StartFilterSidePanel(
    component: StartFilterComponent,
    modifier: Modifier = Modifier,
    title: String = "Фильтры",
    description: String? = null,
    allowEmpty: Boolean = true,
) {
    val state by component.value.collectAsState()
    SauceFilterSidePanel(
        onDismissRequest = { component.obtainEvent(StartFilterStore.Intent.GoBack) },
        modifier = modifier,
        title = title,
    ) {
        StartFilterContent(state, component::obtainEvent, description, allowEmpty)
    }
}
