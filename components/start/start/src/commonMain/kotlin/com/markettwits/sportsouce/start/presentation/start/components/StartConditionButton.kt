package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.icons.SauceIcons

@Composable
internal fun StartConditionButton(modifier: Modifier = Modifier, fileName: String = "Положение", onClick: () -> Unit) {
    SauceActionRow(fileName, onClick, modifier, icon = SauceIcons.FileDescription)
}
