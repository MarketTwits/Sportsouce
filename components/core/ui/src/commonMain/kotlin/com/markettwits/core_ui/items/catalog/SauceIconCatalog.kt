package com.markettwits.core_ui.items.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.navigation.SauceLazyVerticalGrid
import com.markettwits.core_ui.items.components.selection.SauceScrollableTabs
import com.markettwits.core_ui.items.components.textField.SauceTextField
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.icons.sauceIconCatalog
import com.markettwits.core_ui.items.theme.*

private val sizes = listOf(14.dp, 16.dp, SauceSizes.iconSmall, SauceSizes.icon, 32.dp, 48.dp)
private val sizeLabels = sizes.map { "${it.value.toInt()} dp" }

@Composable
fun SauceIconCatalog(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var sizeIndex by remember { mutableIntStateOf(sizes.indexOf(SauceSizes.icon)) }
    val filter = query.filterNot(Char::isWhitespace).lowercase().removePrefix("sauceicons.")
    val matches = remember(filter) {
        sauceIconCatalog.keys.filter { it.contains(filter, ignoreCase = true) }
    }
    val colors = SauceTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Иконки", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(
                "${matches.size} / ${sauceIconCatalog.size}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
        }
        SauceTextField(
            label = "Поиск по названию",
            value = query,
            onValueChange = { query = it },
            placeholder = "Favorite",
            leadingIcon = { Icon(SauceIcons.Search, null) },
            trailingIcon = if (query.isEmpty()) null else {
                {
                    SauceIconButton(onClick = { query = "" }, label = "Очистить поиск") {
                        Icon(SauceIcons.Close, null, tint = colors.textSecondary)
                    }
                }
            },
        )
        SauceScrollableTabs(
            labels = sizeLabels,
            selectedIndex = sizeIndex,
            onSelected = { sizeIndex = it },
            compact = true,
            equalWidth = true,
        )
        if (matches.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Иконки не найдены", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        } else key(filter) {
            SauceLazyVerticalGrid(
                columns = GridCells.Adaptive(116.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                items(matches, key = { it }) { name ->
                    Column(
                        Modifier.background(colors.surface, SauceShapes.field).padding(SauceSpacing.small),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
                    ) {
                        Box(Modifier.size(sizes.last()), contentAlignment = Alignment.Center) {
                            Icon(sauceIconCatalog.getValue(name)(), null, Modifier.size(sizes[sizeIndex]), tint = colors.textPrimary)
                        }
                        Text(name, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary,
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
