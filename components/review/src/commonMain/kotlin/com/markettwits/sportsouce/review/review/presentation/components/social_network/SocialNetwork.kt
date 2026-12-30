package com.markettwits.sportsouce.review.review.presentation.components.social_network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.image.social_networks.IconTelegram
import com.markettwits.core_ui.items.image.social_networks.IconVk
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.ReviewMenuButton
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.reviewMenuShape
import com.markettwits.sportsouce.review.review.presentation.components.review_menu.reviewMenuButtonWidth

@Composable
fun SocialNetwork(
    modifier: Modifier = Modifier,
    onClickTelegram: () -> Unit,
    onClickVk: () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = SauceSpacing.medium)) {
        val vk = "ВКонтакте"
        val telegram = "Telegram"
        val gap = 8.dp
        val stack = (maxWidth - gap) / 2 < maxOf(reviewMenuButtonWidth(vk), reviewMenuButtonWidth(telegram))
        val buttons: @Composable (Modifier) -> Unit = { buttonModifier ->
            ReviewMenuButton(
                modifier = buttonModifier,
                title = vk,
                icon = IconVk,
                accentColor = SauceTheme.colors.vkBrand,
                backgroundColor = SauceTheme.colors.vkBrand.copy(alpha = 0.08f).compositeOver(SauceTheme.colors.surface),
                shape = if (stack) SauceShapes.field else reviewMenuShape(0, 2),
                onClick = onClickVk,
            )
            ReviewMenuButton(
                modifier = buttonModifier,
                title = telegram,
                icon = IconTelegram,
                accentColor = SauceTheme.colors.telegramBrand,
                backgroundColor = SauceTheme.colors.telegramBrand.copy(alpha = 0.08f).compositeOver(SauceTheme.colors.surface),
                shape = if (stack) SauceShapes.field else reviewMenuShape(1, 2),
                onClick = onClickTelegram,
            )
        }
        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) { buttons(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) { buttons(Modifier.weight(1f)) }
        }
    }
}
