package com.markettwits.sportsouce.starts.starts.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.checkbox.SauceAppliedFilterChip
import com.markettwits.core_ui.items.components.list.SauceEmptyIllustration
import com.markettwits.core_ui.items.components.list.SauceEmptyState
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.search.filter.presentation.component.StartFilterUi
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.compactFilterSummary
import com.markettwits.sportsouce.start.search.search.presentation.components.inner.summaryValues

@Composable
internal fun PersonalFilterSummary(filter: StartFilterUi, onConfigure: () -> Unit) {
    val values = remember(filter) { filter.summaryValues() }
    BoxWithConstraints(Modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.extraSmall)) {
        val textWidth = maxWidth - SauceSizes.icon - SauceSpacing.medium * 2 - SauceSpacing.small
        SauceAppliedFilterChip(
            label = compactFilterSummary(values, textWidth).ifBlank { "Настройки вкладки" },
            onClick = onConfigure,
            leadingIcon = { Icon(Icons.Outlined.Tune, "Изменить фильтры", Modifier.size(SauceSizes.icon)) },
        )
    }
}

@Composable
internal fun PersonalStartsEmpty(
    configured: Boolean,
    onConfigure: () -> Unit,
    modifier: Modifier,
) {
    SauceEmptyState(
        modifier = modifier,
        illustration = if (configured) SauceEmptyIllustration.Search else SauceEmptyIllustration.Trail,
        title = if (configured) "Подходящих стартов пока нет" else "Старты для вас",
        description = if (configured) "Попробуйте изменить даты или убрать один из фильтров."
        else "Выберите город, вид спорта или даты. Здесь появятся старты по вашим фильтрам.",
        primaryAction = SauceStateAction(
            label = if (configured) "Изменить фильтры" else "Настроить",
            onClick = onConfigure,
            variant = SauceButtonVariant.Primary,
        ),
    )
}
