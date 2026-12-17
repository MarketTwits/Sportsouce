package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.image.DefaultImages
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun AuthWelcomeContent() {
    Image(
        painter = if (LocalDarkOrLightTheme.current) DefaultImages.SportSauceDarkLogo()
            else DefaultImages.SportSauceLightLogo(),
        contentDescription = null,
        modifier = Modifier.padding(bottom = SauceSpacing.extraSmall)
            .size(SauceSizes.authLogoWidth, SauceSizes.authLogoHeight),
        contentScale = ContentScale.Crop,
    )
    Text(
        text = "Добро пожаловать\nв Спорт Союз!",
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        color = SauceTheme.colors.textPrimary,
    )
}
