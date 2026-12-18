package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun ShopItemTitle(modifier: Modifier = Modifier, title: String) {
    Text(
        modifier = modifier.padding(top = SauceSpacing.medium, bottom = SauceSpacing.small),
        text = title,
        color = SauceTheme.colors.textPrimary,
        textAlign = TextAlign.Start,
        style = MaterialTheme.typography.titleMedium,
    )
}
