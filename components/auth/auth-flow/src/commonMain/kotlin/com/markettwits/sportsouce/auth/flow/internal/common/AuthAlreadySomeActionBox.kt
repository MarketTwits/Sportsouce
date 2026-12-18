package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.sauceClickable
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun AuthAlreadySomeActionBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    actionText: String,
    descriptionText: String,
    enabled: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val colors = SauceTheme.colors
    FlowRow(
        modifier = modifier.widthIn(max = SauceSizes.authFormMaxWidth).fillMaxWidth()
            .clip(SauceShapes.sheet)
            .background(colors.actionSoft)
            .windowInsetsPadding(windowInsets)
            .padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.extraSmall),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = descriptionText,
            modifier = Modifier.padding(end = SauceSpacing.small),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Box(
            modifier = Modifier.then(if (enabled) Modifier.sauceClickable(onClick = onClick) else Modifier)
                .defaultMinSize(minWidth = SauceSizes.touchTarget, minHeight = SauceSizes.touchTarget),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) colors.textPrimary else colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
