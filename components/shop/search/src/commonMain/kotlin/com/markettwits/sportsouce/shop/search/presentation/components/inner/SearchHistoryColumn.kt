package com.markettwits.sportsouce.shop.search.presentation.components.inner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun ColumnScope.SearchHistoryColumn(
    items: List<String>,
    onClick: (String) -> Unit,
) {
    if (items.isNotEmpty()) {
        Text(
            modifier = Modifier
                .align(Alignment.Start)
                .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small),
            text = "НЕДАВНИЕ",
            color = SauceTheme.colors.textMuted,
            style = MaterialTheme.typography.bodyMedium,
            overflow = TextOverflow.Visible,
        )
    }
    items.forEach { item ->
        SearchHistoryItem(
            modifier = Modifier.align(Alignment.Start),
            value = item,
            onClick = onClick,
        )
    }
}

@Composable
private fun SearchHistoryItem(
    modifier: Modifier = Modifier,
    value: String,
    onClick: (String) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SauceShapes.card)
            .sauceFocusOutline(interactionSource, shape = SauceShapes.card, color = SauceTheme.colors.action)
            .clickable(
                interactionSource = interactionSource,
                role = Role.Button,
                onClick = { onClick(value) },
            )
            .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.AccessTime,
            contentDescription = null,
            tint = SauceTheme.colors.textSecondary,
        )
        Spacer(modifier = Modifier.width(SauceSpacing.medium))
        Text(
            text = value,
            color = SauceTheme.colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
