package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.checkbox.FilterChipBase
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions

@Composable
internal fun ShopItemExtraOptions(modifier: Modifier = Modifier, extraOption: List<ShopExtraOptions>, onClickOption: (String) -> Unit) {
    val choices = remember(extraOption) { extraOption.filter { it.items.isNotEmpty() && it.fixedValue == null } }
    if (choices.isEmpty()) return
    Column(modifier.padding(vertical = SauceSpacing.medium), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        choices.forEach { option ->
            Text(option.title, style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                option.items.forEach { (id, value, selected) ->
                    FilterChipBase(selected = selected, label = value, onClick = { if (!selected) onClickOption(id) })
                }
            }
        }
    }
}

// A single alternative still needs a button if it leads to a different product.
internal val ShopExtraOptions.fixedValue: String?
    get() = items.singleOrNull()?.takeIf { it.isProductsValue }?.optionValue
