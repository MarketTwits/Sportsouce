package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.dialog.SauceDialogContent
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.icons.SauceIcons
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
    var deletionInfo by rememberSaveable { mutableStateOf(false) }
    val policy = environment.websiteUrl("confidentiality")
    if (deletionInfo) SauceDialog({ deletionInfo = false }) {
        SauceDialogContent("Как удалить аккаунт", actions = {
            SauceButton("Открыть политику", { uriHandler.openUri(policy) })
            SauceButton("Закрыть", { deletionInfo = false }, variant = SauceButtonVariant.Outlined)
        }) {
            SelectionContainer {
                Text(
                    "Чтобы запросить удаление аккаунта и персональных данных, напишите в поддержку. " +
                        "Укажите, какой аккаунт нужно удалить. Не отправляйте пароль и коды входа.\n\n" +
                        "Адрес по пункту 6.1 политики конфиденциальности\nsportsoyuznsk@gmail.com\n\n" +
                        "Тема письма\n«Удаление персональных данных»\n\n" +
                        "Запрос отправляется из вашей почты. Выход из приложения сохраняет аккаунт.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
    SauceListGroup(modifier, title = "Информация", contentPadding = ProfileListPadding, dividerStartIndent = SauceSpacing.small) {
        profileLinks.forEach { (title, path) ->
            item {
                SauceActionRow(
                    title, onClick = { uriHandler.openUri(environment.websiteUrl(path)) },
                    titleStyle = MaterialTheme.typography.bodyMedium, trailingIcon = SauceIcons.ExternalLink,
                )
            }
        }
        item {
            SauceActionRow(
                "Как удалить аккаунт", onClick = { deletionInfo = true },
                titleStyle = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
