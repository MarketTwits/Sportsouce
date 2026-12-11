package com.markettwits.sportsouce.start.search.search.presentation.components.inner

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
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
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SearchHistoryColumn(
    modifier: Modifier = Modifier,
    items: List<String>,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column(
        modifier
    ) {
        if (items.isNotEmpty()) {
            Text(
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(SauceSpacing.medium),
                text = "НЕДАВНИЕ",
                color = SauceTheme.colors.textMuted,
                style = MaterialTheme.typography.labelLarge,
                overflow = TextOverflow.Visible
            )
        }
        items.forEach { item ->
            SearchHistoryItem(
                modifier = Modifier.align(Alignment.Start),
                value = item,
                onClick = { onClick(it) },
                onDelete = { onDelete(it) }
            )
        }
    }
}

@Composable
private fun SearchHistoryItem(
    modifier: Modifier = Modifier,
    value: String,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val shape = SauceShapes.field
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SauceSpacing.large)
            .padding(vertical = SauceSpacing.extraSmall)
            .clip(shape)
            .sauceFocusOutline(interactions, shape, SauceTheme.colors.action)
            .clickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
            ) { onClick(value) },
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.AccessTime,
            contentDescription = null,
            tint = SauceTheme.colors.textSecondary
        )
        Text(
            text = value,
            color = SauceTheme.colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        SauceIconButton(
            onClick = { onDelete(value) },
            label = "Удалить запрос «$value»",
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = SauceTheme.colors.textMuted
            )
        }
    }
}