package com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun CreateProfileContent(enabled: Boolean, onClick: () -> Unit) {
    val colors = SauceTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = SauceSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
        Text("или", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        HorizontalDivider(Modifier.weight(1f), color = colors.border)
    }
    SauceButton("Создать профиль", onClick, enabled = enabled, variant = SauceButtonVariant.Outlined)
}
