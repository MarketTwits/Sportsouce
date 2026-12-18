package com.markettwits.sportsouce.shop.filter.presentation.components.filter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.byValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.textField.OutlinedTextFieldBase
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.sportsouce.shop.filter.domain.models.ShopFilterPrice

@Composable
fun ShopFilterPriceSlider(modifier: Modifier = Modifier, shopFilterPrice: ShopFilterPrice,
    onMinPriceChange: (String) -> Unit, onMaxPriceChange: (String) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Цена", style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 280.dp * LocalDensity.current.fontScale) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PriceTextBox(value = shopFilterPrice.minPrice, isFrom = true, onValueChange = onMinPriceChange)
                PriceTextBox(value = shopFilterPrice.maxPrice, isFrom = false, onValueChange = onMaxPriceChange)
            } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PriceTextBox(Modifier.weight(1f), shopFilterPrice.minPrice, true, onMinPriceChange)
                PriceTextBox(Modifier.weight(1f), shopFilterPrice.maxPrice, false, onMaxPriceChange)
            }
        }
    }
}

@Composable
private fun PriceTextBox(modifier: Modifier = Modifier, value: ShopFilterPrice.Value, isFrom: Boolean, onValueChange: (String) -> Unit) {
    val text = if (value is ShopFilterPrice.Value.Price) value.cost.toString() else ""
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    if (focused) {
        val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
        LaunchedEffect(imeBottom) {
            // Wait for the scroll viewport above the pinned footer to resize.
            withFrameNanos { }
            requester.bringIntoView()
        }
    }
    OutlinedTextFieldBase(
        modifier = modifier.bringIntoViewRequester(requester)
            .onFocusChanged { focused = it.hasFocus }
            .padding(bottom = SauceSpacing.extraSmall),
        label = if (isFrom) "От, ₽" else "До, ₽",
        value = text,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        inputTransformation = priceInput,
        onValueChange = onValueChange,
    )
}

private val priceInput = InputTransformation.byValue { current, proposed ->
    val text = proposed.toString().trim()
    when {
        text.isEmpty() -> ""
        text.all(Char::isDigit) -> text.toIntOrNull()?.takeIf { it < Int.MAX_VALUE }?.toString() ?: current
        else -> current
    }
}
