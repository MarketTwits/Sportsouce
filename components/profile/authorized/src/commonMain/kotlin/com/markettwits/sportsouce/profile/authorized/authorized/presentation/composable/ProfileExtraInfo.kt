package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant

@Composable
fun ProfileExtraInfoContent(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val environment = SportsauceRuntime.environment
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Контакты" to "contacts", "Оплата" to "payment", "Политика конфиденциальности" to "confidentiality")
            .forEach { (title, path) ->
                SauceButton(title, { uriHandler.openUri(environment.websiteUrl(path)) }, variant = SauceButtonVariant.Text, fillWidth = false)
            }
    }
}
