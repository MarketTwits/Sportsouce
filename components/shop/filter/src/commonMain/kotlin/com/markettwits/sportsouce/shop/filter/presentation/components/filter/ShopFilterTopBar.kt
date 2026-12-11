package com.markettwits.sportsouce.shop.filter.presentation.components.filter

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun ShopFilterTopBar(modifier: Modifier = Modifier, onClickBack: () -> Unit) {
    Row(modifier.fillMaxWidth().padding(start = SauceSpacing.large, end = SauceSpacing.small, top = SauceSpacing.small, bottom = SauceSpacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        Text("Фильтры", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = SauceTheme.colors.textPrimary)
        SauceIconButton(onClick = onClickBack, label = "Закрыть фильтры") {
            Icon(Icons.Default.Close, null, tint = SauceTheme.colors.textSecondary)
        }
    }
}
