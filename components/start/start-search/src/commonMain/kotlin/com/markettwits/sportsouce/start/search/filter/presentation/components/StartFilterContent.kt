package com.markettwits.sportsouce.start.search.filter.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.filter.SauceFilterSheetLayout
import com.markettwits.core_ui.items.components.list.SauceListStateCard
import com.markettwits.core_ui.items.components.list.SauceStateAction
import com.markettwits.core_ui.items.components.progress.SauceSkeleton
import com.markettwits.core_ui.items.components.progress.SauceSkeletonGroup
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore.Intent
import com.markettwits.sportsouce.start.search.filter.presentation.store.StartFilterStore.State

@Composable
internal fun StartFilterContent(
    state: State,
    onEvent: (Intent) -> Unit,
    description: String? = null,
    allowEmpty: Boolean = true,
) {
    val filter = state.filter
    when {
        state.isLoading && !state.loadFailed && filter.items.none { it.list.isNotEmpty() } -> {
            SauceSkeletonGroup(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                contentDescription = "Загрузка фильтров",
                reserveSpace = true,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) {
                        SauceSkeleton(
                            modifier = Modifier.fillMaxWidth().height(SauceSizes.fieldMinHeight),
                            shape = SauceShapes.field,
                        )
                    }
                }
            }
        }

        state.loadFailed -> {
            SauceListStateCard(
                title = "Не удалось загрузить фильтры",
                description = "Проверьте соединение и повторите попытку.",
                icon = Icons.Outlined.Tune,
                iconTint = SauceTheme.colors.textMuted,
                iconContainerColor = SauceTheme.colors.surfaceSubtle,
                primaryAction = SauceStateAction(
                    label = "Повторить",
                    onClick = { onEvent(Intent.Launch) },
                    variant = SauceButtonVariant.Outlined,
                ),
                compact = true,
                modifier = Modifier.padding(16.dp),
            )
        }

        filter.items.isNotEmpty() -> {
            SauceFilterSheetLayout(
                onReset = { onEvent(Intent.Reset) },
                onApply = { onEvent(Intent.Apply) },
                resetEnabled = !filter.filterIsEmpty(),
                applyEnabled = !state.isLoading && !filter.hasInvalidPeriod && (allowEmpty || !filter.filterIsEmpty()),
            ) {
                description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
                }
                StartFilterList(filter, onEvent)
            }
        }
    }
}
