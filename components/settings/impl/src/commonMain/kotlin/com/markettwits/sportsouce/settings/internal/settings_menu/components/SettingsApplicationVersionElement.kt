package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.image.DefaultImages
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SettingsApplicationVersionElement(
    modifier: Modifier = Modifier,
    versionName: String,
    versionBuildNumber: String,
) {
    val colors = SauceTheme.colors
    val image =
        if (LocalDarkOrLightTheme.current) DefaultImages.SportSauceDarkLogo() else DefaultImages.SportSauceLightLogo()

    OnBackgroundCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .padding(horizontal = SauceSpacing.medium, vertical = SauceSpacing.small)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            Image(
                modifier = Modifier.size(64.dp),
                painter = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )
            Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                Text(
                    text = "Спорт Союз",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Версия $versionName Сборка $versionBuildNumber",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}