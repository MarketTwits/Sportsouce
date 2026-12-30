package com.markettwits.sportsouce.shop.item.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.markettwits.core_ui.items.components.buttons.BackFloatingActionButton
import com.markettwits.core_ui.items.components.buttons.ShareFloatingActionButton
import com.markettwits.core_ui.items.components.buttons.SauceFloatingActionGlass

@Composable
internal fun ShopItemActionRow(
    modifier: Modifier = Modifier,
    glass: SauceFloatingActionGlass?,
    onClickGoBack: () -> Unit,
    onClickShare: (() -> Unit)?,
) {
    Row(
        // Make the toolbar a hit-test boundary, including the space between its buttons.
        // Without it, a tap can select an obscured size in the scrolling list below.
        modifier = modifier.pointerInput(Unit) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackFloatingActionButton(glass = glass, back = onClickGoBack)
        if (onClickShare != null) ShareFloatingActionButton(glass = glass, onClick = onClickShare)
    }
}
