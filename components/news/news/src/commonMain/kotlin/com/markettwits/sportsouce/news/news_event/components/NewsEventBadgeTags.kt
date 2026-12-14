package com.markettwits.sportsouce.news.news_event.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.news.common.model.NewsItem

@Composable
internal fun NewsEventBadgeTags(news: NewsItem) {
    val colors = SauceTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            news.categoryName?.takeIf { it.isNotBlank() } ?: "Новости",
            modifier = Modifier.background(colors.actionSoft, SauceShapes.badge)
                .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onActionSoft,
        )
        if (news.createData.isNotBlank()) {
            Text(news.createData, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
    val tags = news.hashtags.map { it.name.trim().removePrefix("#") }.filter { it.isNotBlank() }
    if (tags.isNotEmpty()) {
        Text(tags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary)
    }
}
