package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.markettwits.core_ui.items.components.selection.SauceSegmentedTabs
import com.markettwits.core_ui.items.text.HtmlText
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.shop.domain.model.ShopItem
import com.markettwits.sportsouce.shop.item.domain.models.ShopExtraOptions

@Composable
internal fun ShopItemDescriptionOrOptions(
    description: String,
    options: List<ShopItem.Option>,
    variants: List<ShopExtraOptions>,
    modifier: Modifier = Modifier,
) {
    val hasDescription = remember(description) {
        description.contains(imageTag) || description.replace(emptyMarkup, "").isNotBlank()
    }
    val properties = remember(options, variants) {
        val fixed = variants.mapNotNull { variant ->
            variant.fixedValue?.takeIf { it.isNotBlank() }?.let { variant.title to it }
        }
        // The API can repeat a fixed variant as a property, e.g. «Вкус/Цвет» and «Цвет».
        val other = options.mapNotNull { option ->
            val duplicate = fixed.any { (title, value) ->
                value == option.optionValue && option.optionTitle in title.split('/')
            }
            if (duplicate || option.optionValue.isBlank()) null else option.optionTitle to option.optionValue
        }
        (fixed + other).distinct()
    }
    if (!hasDescription && properties.isEmpty()) return

    val showTabs = hasDescription && properties.isNotEmpty()
    var selected by remember(showTabs) { mutableIntStateOf(0) }
    Column(modifier.padding(vertical = SauceSpacing.large), verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
        if (showTabs) {
            SauceSegmentedTabs(listOf("Описание", "Характеристики"), selected, { selected = it })
        } else {
            Text(
                if (hasDescription) "Описание" else "Характеристики",
                style = MaterialTheme.typography.titleMedium,
                color = SauceTheme.colors.textPrimary,
            )
        }
        if (hasDescription && selected == 0) {
            HtmlText(text = description, color = SauceTheme.colors.textPrimary)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                properties.forEach { (title, value) ->
                    if (LocalDensity.current.fontScale >= 1.3f) {
                        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                            Text(title, style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
                            Text(value, style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textPrimary)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                color = SauceTheme.colors.textSecondary)
                            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                color = SauceTheme.colors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

private val imageTag = Regex("""<img\b""", RegexOption.IGNORE_CASE)
private val emptyMarkup = Regex("""</?[a-z][^>]*>|&(?:nbsp|#160|#xa0);""", RegexOption.IGNORE_CASE)
