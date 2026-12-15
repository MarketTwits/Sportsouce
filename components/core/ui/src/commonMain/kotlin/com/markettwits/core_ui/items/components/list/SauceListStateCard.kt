package com.markettwits.core_ui.items.components.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Immutable
data class SauceStateAction(
    val label: String,
    val onClick: () -> Unit,
    val variant: SauceButtonVariant = SauceButtonVariant.Soft,
    val enabled: Boolean = true,
)

/** Shared empty/message/error state card with optional primary and secondary actions. */
@Composable
fun SauceListStateCard(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = SauceTheme.colors.action,
    iconContainerColor: Color = SauceTheme.colors.actionSoft,
    primaryAction: SauceStateAction? = null,
    secondaryAction: SauceStateAction? = null,
    compact: Boolean = false,
    stackActions: Boolean = false,
) {
    val colors = SauceTheme.colors
    val largeText = LocalDensity.current.fontScale > 1.3f
    val contentPadding = if (compact) 20.dp else 24.dp
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        OnBackgroundCard(Modifier.widthIn(max = 520.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier.size(48.dp).background(iconContainerColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = iconTint,
                        )
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (primaryAction != null || secondaryAction != null) {
                    if (stackActions || largeText) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            primaryAction?.let { action ->
                                SauceButton(
                                    title = action.label,
                                    onClick = action.onClick,
                                    variant = action.variant,
                                    enabled = action.enabled,
                                    fillWidth = false,
                                )
                            }
                            secondaryAction?.let { action ->
                                SauceButton(
                                    title = action.label,
                                    onClick = action.onClick,
                                    variant = action.variant,
                                    enabled = action.enabled,
                                    fillWidth = false,
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                        ) {
                            primaryAction?.let { action ->
                                SauceButton(
                                    title = action.label,
                                    onClick = action.onClick,
                                    variant = action.variant,
                                    enabled = action.enabled,
                                    fillWidth = false,
                                )
                            }
                            secondaryAction?.let { action ->
                                SauceButton(
                                    title = action.label,
                                    onClick = action.onClick,
                                    variant = action.variant,
                                    enabled = action.enabled,
                                    fillWidth = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
