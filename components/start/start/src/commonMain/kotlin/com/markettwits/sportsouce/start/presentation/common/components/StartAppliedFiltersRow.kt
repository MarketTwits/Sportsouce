package com.markettwits.sportsouce.start.presentation.common.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceSpacing

internal class AppliedStartFilter(val key: String, val label: String, val remove: () -> Unit)

@Composable
internal fun StartAppliedFiltersRow(filters: List<AppliedStartFilter>, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth().animateContentSize(SauceMotion.resize()),
        contentPadding = PaddingValues(horizontal = SauceSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        items(filters.distinctBy { it.key }, key = { it.key }) { filter ->
            FilterChipBase(
                modifier = Modifier.animateItem(
                    fadeInSpec = SauceMotion.feedback(),
                    placementSpec = SauceMotion.resize(),
                    fadeOutSpec = SauceMotion.exit(),
                ).widthIn(max = 260.dp),
                selected = true,
                onClick = filter.remove,
                label = filter.label,
                maxLines = 1,
            )
        }
    }
}
