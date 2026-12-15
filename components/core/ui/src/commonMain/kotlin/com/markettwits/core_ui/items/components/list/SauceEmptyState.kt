package com.markettwits.core_ui.items.components.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

/** The parent list owns scrolling and insets. Use compact for messages inside a section. */
@Composable
fun SauceEmptyState(
    title: String,
    illustration: SauceEmptyIllustration,
    modifier: Modifier = Modifier,
    description: String? = null,
    primaryAction: SauceStateAction? = null,
    secondaryAction: SauceStateAction? = null,
    compact: Boolean = false,
) {
    val colors = SauceTheme.colors
    val space = if (compact) SauceSpacing.small else SauceSpacing.extraLarge
    Box(modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large, vertical = space),
        contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = SauceSizes.filterPanelWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyIllustration(illustration, compact)
            Spacer(Modifier.height(space))
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
                textAlign = TextAlign.Center,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(if (compact) SauceSpacing.extraSmall else SauceSpacing.small))
                Text(
                    text = description,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            if (primaryAction != null || secondaryAction != null) {
                Spacer(Modifier.height(space))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    listOfNotNull(primaryAction, secondaryAction).forEach { action ->
                        SauceButton(
                            title = action.label,
                            onClick = action.onClick,
                            variant = action.variant,
                            enabled = action.enabled,
                            fillWidth = false,
                            modifier = Modifier.widthIn(min = SauceSizes.touchTarget * 3),
                        )
                    }
                }
            }
        }
    }
}
