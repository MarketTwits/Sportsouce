package com.markettwits.core_ui.items.components.buttons

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.icons.SauceIcons

@Composable
fun ShareFloatingActionButton(
    modifier: Modifier = Modifier,
    glass: SauceFloatingActionGlass? = null,
    onClick: () -> Unit,
) {
    SauceFloatingActionButton(
        modifier = modifier
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            .padding(10.dp),
        glass = glass,
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = SauceIcons.Share,
            contentDescription = "Поделиться"
        )
    }
}
