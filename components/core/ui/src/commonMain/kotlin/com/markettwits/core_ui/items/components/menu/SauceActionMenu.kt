package com.markettwits.core_ui.items.components.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme

@Immutable
data class SauceActionMenuItem(
    val title: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
)

/** Unified contextual action menu with leading icons, focus outline, and semantic destructive divider. */
@Composable
fun SauceActionMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<SauceActionMenuItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = SauceTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.key == Key.Escape && event.type == KeyEventType.KeyUp) {
                onDismissRequest()
                true
            } else {
                false
            }
        },
        shape = SauceShapes.field,
        containerColor = colors.surfaceRaised,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, colors.border),
    ) {
        items.forEachIndexed { index, item ->
            val previousNonDestructive = index > 0 && !items[index - 1].destructive
            if (item.destructive && previousNonDestructive) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = colors.border,
                )
            }
            val interactions = remember(index, item.title) { MutableInteractionSource() }
            val textColor = when {
                !item.enabled -> colors.disabledContent
                item.destructive -> colors.danger.content
                else -> colors.textPrimary
            }
            val iconColor = when {
                !item.enabled -> colors.disabledContent
                item.destructive -> colors.danger.content
                else -> colors.textSecondary
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                    )
                },
                onClick = {
                    onDismissRequest()
                    item.onClick()
                },
                modifier = Modifier
                    .heightIn(min = SauceSizes.touchTarget)
                    .sauceFocusOutline(
                        interactionSource = interactions,
                        shape = SauceShapes.badge,
                        color = if (item.destructive) colors.danger.content else colors.action,
                        enabled = item.enabled,
                    ),
                leadingIcon = item.icon?.let { icon ->
                    {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = iconColor,
                        )
                    }
                },
                enabled = item.enabled,
                colors = MenuDefaults.itemColors(
                    textColor = textColor,
                    leadingIconColor = iconColor,
                    disabledTextColor = colors.disabledContent,
                    disabledLeadingIconColor = colors.disabledContent,
                ),
                interactionSource = interactions,
            )
        }
    }
}
