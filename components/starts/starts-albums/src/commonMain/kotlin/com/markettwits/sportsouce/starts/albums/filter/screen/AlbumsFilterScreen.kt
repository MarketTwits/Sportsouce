package com.markettwits.sportsouce.starts.albums.filter.screen

import androidx.compose.runtime.*
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.filter.SauceFilterSheetLayout
import com.markettwits.core_ui.items.components.textField.DropDownSpinner
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.sportsouce.starts.albums.filter.component.AlbumsFilterComponent
import com.markettwits.sportsouce.starts.albums.filter.store.AlbumsFilterStore
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Composable
internal fun AlbumsFilterScreen(component: AlbumsFilterComponent) {
    val state by component.state.collectAsState()
    DefaultModalBottomSheet(
        title = "Фильтры",
        edgeToEdgeContent = false,
        onDismissRequest = { component.obtainEvent(AlbumsFilterStore.Intent.Dismiss) },
    ) {
        AlbumsFilterContent(state.year, component::obtainEvent)
    }
}

@OptIn(ExperimentalTime::class)
@Composable
internal fun AlbumsFilterContent(year: Int?, event: (AlbumsFilterStore.Intent) -> Unit) {
    val currentYear = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
    val years = remember(currentYear) { listOf("Все годы") + (currentYear downTo 2018).map(Int::toString) }
    SauceFilterSheetLayout(
        onReset = { event(AlbumsFilterStore.Intent.Reset) },
        onApply = { event(AlbumsFilterStore.Intent.Apply) },
        resetEnabled = year != null,
        applyEnabled = true,
    ) {
        DropDownSpinner(
            selectedItem = year?.toString() ?: "Все годы",
            itemList = years,
            onItemSelected = { _, value -> event(AlbumsFilterStore.Intent.SelectYear(value.toIntOrNull())) },
            textFiled = {
                OutlinedTextFieldBase(
                    label = "Год старта",
                    value = year?.toString() ?: "Все годы",
                    readOnly = true,
                    onValueChange = {},
                )
            },
        )
    }
}
