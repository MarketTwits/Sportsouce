package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Groups
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.theme.SauceSpacing

internal val ProfileListPadding = PaddingValues(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall)

@Composable
internal fun ProfileSupportLinks(
    modifier: Modifier = Modifier,
    onClickClub: () -> Unit,
    onClickHelp: () -> Unit,
) {
    SauceListGroup(modifier = modifier, contentPadding = ProfileListPadding) {
        item { SauceActionRow("Клуб", onClickClub, icon = Icons.Default.Groups) }
        item { SauceActionRow("Помощь", onClickHelp, icon = Icons.AutoMirrored.Filled.Message) }
    }
}
