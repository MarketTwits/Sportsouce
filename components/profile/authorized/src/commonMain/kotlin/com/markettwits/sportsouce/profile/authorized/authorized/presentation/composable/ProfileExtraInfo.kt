package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.theme.SauceSpacing

private val profileLinks = listOf(
    "Контакты" to "contacts",
    "Оплата" to "payment",
    "Возврат" to "return",
    "Страхование" to "insurance",
    "Политика конфиденциальности" to "confidentiality",
)

@Composable
fun ProfileExtraInfoContent(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val environment = SportsauceRuntime.environment
    SauceListGroup(modifier, title = "Информация", contentPadding = ProfileListPadding, dividerStartIndent = SauceSpacing.small) {
        profileLinks.forEach { (title, path) ->
            item {
                SauceActionRow(
                    title, onClick = { uriHandler.openUri(environment.websiteUrl(path)) },
                    titleStyle = MaterialTheme.typography.bodyMedium, trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                )
            }
        }
    }
}
