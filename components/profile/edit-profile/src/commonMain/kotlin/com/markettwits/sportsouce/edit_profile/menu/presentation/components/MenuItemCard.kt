package com.markettwits.sportsouce.edit_profile.menu.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent.OutPut

@Composable
fun EditProfileMenuItemCard(item: MenuItem, onClick: (OutPut) -> Unit) {
    when (item) {
        is MenuItem.Base -> SauceActionRow(
            title = item.title,
            onClick = { onClick(item.output) },
            icon = item.icon ?: if (item.isDangerZone) Icons.AutoMirrored.Outlined.Logout else null,
            destructive = item.isDangerZone,
        )
        is MenuItem.Header -> Text(
            text = item.title,
            modifier = Modifier
                .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.medium)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = SauceTheme.colors.textPrimary,
        )
    }
}
