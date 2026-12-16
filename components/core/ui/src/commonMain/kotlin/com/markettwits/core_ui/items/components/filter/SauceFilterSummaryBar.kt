package com.markettwits.core_ui.items.components.filter

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.checkbox.SauceAppliedFilterChip
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

/** Compact pinned summary of active filters placed directly below the search bar. */
@Composable
fun SauceFilterSummaryBar(
    summary: String,
    onOpenFilters: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    activeCount: Int = 0,
    resetLabel: String = "Сбросить",
    trailingAction: (@Composable (compact: Boolean) -> Unit)? = null,
) {
    val colors = SauceTheme.colors
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large),
    ) {
        val stacked = trailingAction == null && maxWidth < 260.dp * density.fontScale
        val compactSort = maxWidth < 384.dp * density.fontScale
        val compactReset = trailingAction != null && maxWidth < 300.dp * density.fontScale
        val chip: @Composable () -> Unit = {
            SauceAppliedFilterChip(
                label = summary,
                onClick = onOpenFilters,
                modifier = Modifier.semantics {
                    contentDescription = if (summary.isBlank()) "Открыть фильтры" else "Открыть фильтры: $summary"
                },
                maxLines = if (stacked) 2 else 1,
                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingContent = if (activeCount > 1) {
                    {
                        Surface(
                            shape = SauceShapes.button,
                            color = colors.onActionSoft.copy(alpha = .11f),
                            contentColor = colors.onActionSoft,
                        ) {
                            SauceAnimatedCount(
                                count = activeCount,
                                modifier = Modifier.padding(horizontal = SauceSpacing.extraSmall),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                } else null,
            )
        }
        val reset: @Composable () -> Unit = {
            if (compactReset) {
                SauceIconButton(onClick = onReset, label = resetLabel) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = colors.action)
                }
            } else {
                SauceButton(
                    title = resetLabel,
                    onClick = onReset,
                    variant = SauceButtonVariant.Text,
                    fillWidth = false,
                )
            }
        }

        if (stacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
            ) {
                chip()
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { reset() }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { chip() }
                trailingAction?.invoke(compactSort)
                reset()
            }
        }
    }
}
