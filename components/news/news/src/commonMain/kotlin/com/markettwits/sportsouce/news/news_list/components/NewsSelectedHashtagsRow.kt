package com.markettwits.sportsouce.news.news_list.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.filter.SauceFilterSummaryBar
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.news.common.model.NewsHashtag

@Composable
fun NewsSelectedHashtagsRow(
    selectedHashtags: List<NewsHashtag>,
    onRemoveHashtag: (NewsHashtag) -> Unit,
    onOpenFilters: () -> Unit = {},
    onClearAll: () -> Unit = { selectedHashtags.forEach(onRemoveHashtag) },
) {
    if (selectedHashtags.isEmpty()) return

    SauceFilterSummaryBar(
        summary = selectedHashtags.joinToString(", ") { it.name },
        activeCount = selectedHashtags.size,
        onOpenFilters = onOpenFilters,
        onReset = onClearAll,
        modifier = Modifier.padding(
            horizontal = SauceSpacing.medium,
            vertical = SauceSpacing.small,
        ),
    )
}
