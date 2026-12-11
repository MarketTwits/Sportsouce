package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup

@Composable
internal fun ProfileActionCadrs(
    modifier: Modifier = Modifier,
    onClickClub: () -> Unit,
    onClickHelp: () -> Unit,
    onClickSettings: () -> Unit,
) {
    SauceListGroup(modifier = modifier) {
        item { SauceActionRow("Клуб", onClickClub, icon = Icons.Default.Groups) }
        item { SauceActionRow("Настройки", onClickSettings, icon = Icons.Default.Settings) }
        item { SauceActionRow("Помощь", onClickHelp, icon = Icons.AutoMirrored.Filled.Message) }
    }
}
