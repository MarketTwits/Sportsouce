package com.markettwits.sportsouce.profile.registrations.presentation.list.components.toolbar

import androidx.compose.runtime.Composable
import com.markettwits.core_ui.items.components.topbar.SauceTopBarFilterButton
import com.markettwits.core_ui.items.components.topbar.TopBarBase
import com.markettwits.sportsouce.profile.registrations.presentation.list.component.RegistrationsComponent
import com.markettwits.sportsouce.profile.registrations.presentation.list.store.RegistrationsStore

@Composable
internal fun RegistrationsToolbar(
    component: RegistrationsComponent,
    activeFilters: Int,
    showFilters: Boolean,
) {
    TopBarBase(title = "Мои регистрации", titleMaxLines = 1, endAction = if (showFilters) {
        { SauceTopBarFilterButton(onClick = component::openFilter, count = activeFilters) }
    } else null) {
        component.obtainEvent(RegistrationsStore.Intent.Pop)
    }
}
