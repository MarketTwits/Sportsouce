package com.markettwits.sportsouce.profile.registrations.presentation.list.components.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.components.filter.SauceFilterSheet
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.registrations.presentation.list.component.RegistrationsComponent
import com.markettwits.sportsouce.profile.registrations.presentation.management.RegistrationOwner

@Composable
internal fun RegistrationsFilterDialog(
    component: RegistrationsComponent,
    paymentFilters: List<FilterItem>,
    selectedOwner: RegistrationOwner?,
    onSelectOwner: (RegistrationOwner) -> Unit,
    onReset: () -> Unit,
) {
    val showDialog by component.showFilterDialog.subscribeAsState()
    if (!showDialog) return

    SauceFilterSheet(
        onDismissRequest = component::closeFilter,
        title = "Фильтры",
        onReset = onReset,
        onApply = component::closeFilter,
        resetEnabled = paymentFilters.any { it.checked } ||
            (selectedOwner != null && selectedOwner != RegistrationOwner.All),
        applyLabel = "Готово",
    ) {
        if (selectedOwner != null) {
            FilterSection(title = "Участники", icon = Icons.Outlined.People) {
                RegistrationOwner.entries.forEach { owner ->
                    FilterChipBase(
                        selected = selectedOwner == owner,
                        label = owner.label,
                        onClick = { onSelectOwner(owner) },
                    )
                }
            }
        }
        if (paymentFilters.isNotEmpty()) {
            FilterSection(title = "Статус оплаты", icon = Icons.Outlined.Payment) {
                paymentFilters.forEach { filter ->
                    FilterChipBase(
                        selected = filter.checked,
                        label = filter.value,
                        onClick = { component.toggleFilter(filter) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSection(title: String, icon: ImageVector, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(SauceSizes.icon),
                tint = SauceTheme.colors.textSecondary,
            )
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            chips()
        }
    }
}
