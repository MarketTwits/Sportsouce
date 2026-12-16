package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.navigation.SauceLazyColumn
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SearchHistoryColumn(
    modifier: Modifier = Modifier,
    items: List<String>,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val queries = remember(items) { items.distinct() }
    SauceLazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = SauceSpacing.small, vertical = SauceSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        if (queries.isNotEmpty()) item {
            Text(
                modifier = Modifier.padding(horizontal = SauceSpacing.small).semantics { heading() },
                text = "Недавние запросы",
                color = SauceTheme.colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        items(queries, key = { it }) { query ->
            SearchHistoryItem(
                modifier = Modifier.animateItem(
                    fadeInSpec = SauceMotion.feedback(),
                    placementSpec = SauceMotion.resize(),
                    fadeOutSpec = SauceMotion.exit(),
                ),
                value = query,
                onClick = onClick,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun SearchHistoryItem(
    modifier: Modifier,
    value: String,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = SauceTheme.colors
    val iconSize = SauceSizes.icon - SauceSpacing.extraSmall
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SauceClickTarget(
            modifier = Modifier.weight(1f),
            onClick = { onClick(value) },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(SauceSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(SauceSpacing.section).background(colors.actionSoft, SauceShapes.button),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.History, null, Modifier.size(iconSize), tint = colors.onActionSoft)
                }
                Text(
                    text = value,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SauceIconButton(
            onClick = { onDelete(value) },
            label = "Удалить запрос «$value»",
        ) {
            Icon(Icons.Outlined.Close, null, Modifier.size(iconSize), tint = colors.textMuted)
        }
    }
}
